package com.arobd2.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * AppDatabase.kt — assets/mazda_cx5_22d_master_database.json'u yükler
 * ve PID / DTC / Sigorta / UDS rutinlerine erişim sağlar.
 */
data class PidDef(
    val id: String,
    val tr: String,
    val de: String,
    val header: String,
    val mode: String,
    val pid: String,
    val altPid: String?,
    val formula: String,
    val unit: String,
    val min: Double?,
    val max: Double?,
)

data class DtcDef(val code: String, val tr: String, val de: String, val fuseHint: String)

/** Genişletilmiş DTC bilgisi (olası sebepler dahil) — ar_obd2_vehicles_master.json */
data class ExtendedDtc(
    val tr: String,
    val de: String,
    val causesTr: List<String>,
    val causesDe: List<String>,
) {
    val causes: List<String> get() = if (Lang.isDE) causesDe else causesTr
    val desc: String get() = if (Lang.isDE) de else tr
}

data class FuseDef(val no: String, val name: String, val amp: String, val tr: String, val de: String)

data class UdsRoutine(val id: String, val tr: String, val de: String, val header: String,
                      val session: String, val command: String, val danger: Boolean)

object AppDatabase {
    lateinit var vehicle: JSONObject
    lateinit var pids: List<PidDef>
    val dtcMap = LinkedHashMap<String, DtcDef>()
    val dtcExtended = HashMap<String, ExtendedDtc>()
    var batteryFuses: List<FuseDef> = emptyList()
    var engineFuses: List<FuseDef> = emptyList()
    var cabinFuses: List<FuseDef> = emptyList()
    val fuseDtcMap = HashMap<String, List<Pair<String, String>>>()       // dtc -> [(box, no)]
    val ecuFuseMap = HashMap<String, List<String>>()                     // tcm_offline / abs_offline / elm_no_power
    val symptomMap = HashMap<String, Pair<L8, List<Triple<String, String, String>>>>()
    var udsRoutines: List<UdsRoutine> = emptyList()
    val ecuAddresses = listOf(
        Triple("PCM", "7E0", "7E8"), Triple("TCM", "7E1", "7E9"),
        Triple("ABS", "760", "768"), Triple("IC", "720", "728"), Triple("BCM", "726", "72E"),
    )

    fun load(context: Context) {
        if (::vehicle.isInitialized) return
        val text = context.assets.open("mazda_cx5_22d_master_database.json")
            .bufferedReader().use { it.readText() }
        val root = JSONObject(text)
        vehicle = root.getJSONObject("vehicle")

        val loaded = root.getJSONArray("pids").let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                PidDef(
                    id = o.getString("id"),
                    tr = o.getString("tr"),
                    de = o.getString("de"),
                    header = o.getString("header"),
                    mode = o.getString("mode"),
                    pid = o.getString("pid"),
                    altPid = o.optString("alt_pid").takeIf { it.isNotBlank() && it != "null" },
                    formula = o.getString("formula").replace("*256", "*256"),
                    unit = o.getString("unit"),
                    min = if (!o.isNull("min")) o.getDouble("min") else null,
                    max = if (!o.isNull("max")) o.getDouble("max") else null,
                )
            }
        }
        // v2.8.0 — Görev listesindeki standart OBD-II PID'leri (veritabanında yoksa ekle)
        val extra = listOf(
            PidDef("MAP", "Emme/Turbo Basıncı", "Saugrohr-/Ladedruck", "7E0", "01", "0B", null, "A", "kPa", 0.0, 255.0),
            PidDef("THROTTLE", "Gaz Kelebeği", "Drosselklappe", "7E0", "01", "11", null, "(A*100)/255", "%", 0.0, 100.0),
            PidDef("ACCEL_PEDAL", "Gaz Pedalı", "Gaspedal", "7E0", "01", "49", null, "(A*100)/255", "%", 0.0, 100.0),
            PidDef("COMMANDED_EGR", "Komut Edilen EGR", "Soll-AGR", "7E0", "01", "2C", null, "(A*100)/255", "%", 0.0, 100.0),
            PidDef("AMBIENT_TEMP", "Dış Hava Sıcaklığı", "Umgebungstemperatur", "7E0", "01", "46", null, "A-40", "°C", -40.0, 80.0),
            PidDef("TIMING_ADVANCE", "Ateşleme Avansı", "Zündzeitpunkt", "7E0", "01", "0E", null, "(A/2)-64", "°", -64.0, 64.0),
            PidDef("RUN_TIME", "Motor Çalışma Süresi", "Motorlaufzeit", "7E0", "01", "1F", null, "(A*256)+B", "s", 0.0, 65535.0),
        )
        pids = loaded + extra.filter { e -> loaded.none { it.id == e.id } }
        // DTC
        val dtc = root.getJSONObject("dtc_codes")
        dtc.keys().forEach { code ->
            val o = dtc.getJSONObject(code)
            dtcMap[code] = DtcDef(code, o.getString("tr"), o.getString("de"), o.optString("fuse_hint", "-"))
        }
        // Sigortalar
        val fuses = root.getJSONObject("fuses")
        batteryFuses = parseFuses(fuses.getJSONArray("battery_terminal_block"))
        engineFuses = parseFuses(fuses.getJSONArray("engine_compartment"))
        cabinFuses = parseFuses(fuses.getJSONArray("passenger_compartment"))
        // DTC->sigorta eşlemesi
        val fdm = root.optJSONObject("fuse_dtc_map")
        fdm?.keys()?.forEach { code ->
            val arr = fdm.getJSONArray(code)
            val list = ArrayList<Pair<String, String>>()
            for (i in 0 until arr.length() step 2) {
                if (i + 1 < arr.length()) list.add(arr.getString(i) to arr.getString(i + 1))
            }
            fuseDtcMap[code] = list
        }
        // ECU->sigorta
        val efm = root.optJSONObject("ecu_fuse_map")
        efm?.keys()?.forEach { k ->
            val arr = efm.getJSONArray(k)
            ecuFuseMap[k] = List(arr.length()) { arr.getString(it) }
        }
        // Belirti bulucu
        val sym = root.optJSONObject("symptom_fuse_map")
        sym?.keys()?.forEach { k ->
            val o = sym.getJSONObject(k)
            val name = L8(o.getString("tr"), o.getString("de"))
            val fa = o.getJSONArray("fuses")
            val list = ArrayList<Triple<String, String, String>>()
            for (i in 0 until fa.length()) {
                val f = fa.getJSONArray(i)
                list.add(Triple(f.getString(0), f.getString(1), f.getString(2)))
            }
            symptomMap[k] = name to list
        }
        // UDS
        udsRoutines = root.getJSONArray("uds_routines").let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                UdsRoutine(o.getString("id"), o.getString("tr"), o.getString("de"),
                    o.getString("header"), o.getString("session"), o.getString("command"), o.optInt("danger") == 1)
            }
        }
        // Genişletilmiş DTC kütüphanesi (olası sebepler)
        runCatching {
            val vt = context.assets.open("ar_obd2_vehicles_master.json")
                .bufferedReader().use { it.readText() }
            val ext = JSONObject(vt).optJSONObject("dtc_extended") ?: return@runCatching
            ext.keys().forEach { code ->
                val o = ext.getJSONObject(code)
                fun arr(name: String): List<String> {
                    val a = o.optJSONArray(name) ?: return emptyList()
                    return List(a.length()) { a.getString(it) }
                }
                dtcExtended[code] = ExtendedDtc(
                    tr = o.optString("tr"), de = o.optString("de"),
                    causesTr = arr("causes_tr"), causesDe = arr("causes_de"))
            }
        }
    }

    private fun parseFuses(arr: JSONArray): List<FuseDef> =
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            FuseDef(o.getString("no"), o.getString("name"), o.getString("amp"),
                o.getString("tr"), o.getString("de"))
        }

    fun fuseBoxName(box: String): L8 = when (box) {
        "engine_compartment" -> L8("🛠️ Motor Bölmesi Sigorta Kutusu (sol, akü yanı)",
            "🛠️ Motorraum-Sicherungskasten (links, neben Batterie)")
        "passenger_compartment" -> L8("🚪 İç Kabin Sigorta Kutusu (sürücü sol ayak paneli)",
            "🚪 Innenraum-Sicherungskasten (Fahrer-Fußraum)")
        else -> L8("🔋 Akü Artı (+) Kutup Başı Ana Sigorta Bloğu",
            "🔋 Batterie-Plus-Hauptsicherungsblock")
    }

    fun fuseList(box: String): List<FuseDef> = when (box) {
        "engine_compartment" -> engineFuses
        "passenger_compartment" -> cabinFuses
        else -> batteryFuses
    }
}
