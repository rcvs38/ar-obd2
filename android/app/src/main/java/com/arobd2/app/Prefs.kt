package com.arobd2.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Prefs.kt — Kalıcı ayarlar (SharedPreferences) + 22 markalı araç veritabanı.
 *
 * Tüm alanlar Compose `mutableStateOf` olduğu için değer değiştiğinde
 * ekranlar otomatik yeniden çizilir (reaktif dil, şifre, araç seçimi).
 */
object Prefs {
    private const val FILE = "ar_obd2_prefs"
    private var sp: SharedPreferences? = null

    var lang by mutableStateOf("tr")
    var adminPassword by mutableStateOf("1001")
    var updateNotify by mutableStateOf(true)
    var autoCheckUpdate by mutableStateOf(true)
    var connType by mutableStateOf("USB")          // USB | BT | WIFI | DEMO
    var bufferDelayMs by mutableStateOf(40)
    var protocol by mutableStateOf("AUTO")          // AUTO | ISO15765 | ISO14230 | ISO9141
    var allowOilReset by mutableStateOf(true)
    var allowBatteryReg by mutableStateOf(true)
    var allowDpfRegen by mutableStateOf(false)
    var soundAlerts by mutableStateOf(true)
    var selectedVehicleId by mutableStateOf("mazda_cx5_22d")
    var autoCaptureEnabled by mutableStateOf(true)
    var themeName by mutableStateOf("CARBON_AMBER")

    fun load(context: Context) {
        if (sp != null) return
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        sp = p
        lang = p.getString("lang", "tr") ?: "tr"
        adminPassword = p.getString("admin_password", "1001") ?: "1001"
        updateNotify = p.getBoolean("update_notify", true)
        autoCheckUpdate = p.getBoolean("auto_check_update", true)
        connType = p.getString("conn_type", "USB") ?: "USB"
        bufferDelayMs = p.getInt("buffer_delay_ms", 40)
        protocol = p.getString("protocol", "AUTO") ?: "AUTO"
        allowOilReset = p.getBoolean("uds_oil", true)
        allowBatteryReg = p.getBoolean("uds_batt", true)
        allowDpfRegen = p.getBoolean("uds_dpf", false)
        soundAlerts = p.getBoolean("sound_alerts", true)
        selectedVehicleId = p.getString("vehicle_id", "mazda_cx5_22d") ?: "mazda_cx5_22d"
        autoCaptureEnabled = p.getBoolean("auto_capture_enabled", true)
        themeName = p.getString("theme_name", "CARBON_AMBER") ?: "CARBON_AMBER"
    }

    fun saveTheme(name: String) {
        themeName = name
        sp?.edit()?.putString("theme_name", name)?.apply()
    }

    fun persistLang(code: String) {
        lang = code
        sp?.edit()?.putString("lang", code)?.apply()
    }

    fun setPassword(newPass: String) {
        adminPassword = newPass
        sp?.edit()?.putString("admin_password", newPass)?.apply()
    }

    fun setVehicle(id: String) {
        selectedVehicleId = id
        sp?.edit()?.putString("vehicle_id", id)?.apply()
    }

    fun saveConnType(v: String) { connType = v; sp?.edit()?.putString("conn_type", v)?.apply() }
    fun setBufferDelay(v: Int) { bufferDelayMs = v; sp?.edit()?.putInt("buffer_delay_ms", v)?.apply() }
    fun saveProtocol(v: String) { protocol = v; sp?.edit()?.putString("protocol", v)?.apply() }
    fun saveUpdateNotify(v: Boolean) { updateNotify = v; sp?.edit()?.putBoolean("update_notify", v)?.apply() }
    fun setAutoCheck(v: Boolean) { autoCheckUpdate = v; sp?.edit()?.putBoolean("auto_check_update", v)?.apply() }
    fun setOil(v: Boolean) { allowOilReset = v; sp?.edit()?.putBoolean("uds_oil", v)?.apply() }
    fun setBatt(v: Boolean) { allowBatteryReg = v; sp?.edit()?.putBoolean("uds_batt", v)?.apply() }
    fun setDpf(v: Boolean) { allowDpfRegen = v; sp?.edit()?.putBoolean("uds_dpf", v)?.apply() }
    fun setSound(v: Boolean) { soundAlerts = v; sp?.edit()?.putBoolean("sound_alerts", v)?.apply() }
    // fun setAutoCapture(v: Boolean) { autoCaptureEnabled = v; sp?.edit()?.putBoolean("auto_capture_enabled", v)?.apply() } // v2.2.5

    val selectedVehicle: VehicleDef
        get() = Vehicles.byId(selectedVehicleId) ?: Vehicles.all.firstOrNull() ?: VehicleDef.fallback()

    // ---- Servis defteri (JSON dizi olarak SharedPreferences) ----
    fun serviceBook(): MutableList<ServiceEntry> {
        val raw = sp?.getString("service_book", "") ?: ""
        val out = mutableListOf<ServiceEntry>()
        if (raw.isBlank()) return out
        runCatching {
            val arr = org.json.JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(ServiceEntry(o.optString("date"), o.optString("km"),
                    o.optString("title"), o.optString("note")))
            }
        }
        return out
    }

    fun saveServiceBook(entries: List<ServiceEntry>) {
        val arr = org.json.JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("date", e.date); put("km", e.km); put("title", e.title); put("note", e.note)
            })
        }
        sp?.edit()?.putString("service_book", arr.toString())?.apply()
    }

    fun today(): String = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Date())
}

data class ServiceEntry(val date: String, val km: String, val title: String, val note: String)

/** Araç veritabanı modeli. */
data class VehicleDef(
    val id: String,
    val brand: String,
    val model: String,
    val year: String,
    val hsnTsn: String,
    val engine: String,
    val fuel: String,
    val tankL: Double,
    val powerKw: Int,
    val powerHp: Int,
    val protocol: String,
    val battery: String,
    val engineFuses: Int,
    val cabinFuses: Int,
    val batteryFuses: String,
    val notesTr: String,
    val notesDe: String,
    val generation: String = "",
    val chassis: String = "",
    val body: String = "",
    val yearStart: Int = 0,
    val yearEnd: Int = 0,
    val protocols: List<String> = emptyList(),
) {
    val display: String get() = "$brand $model ($year | $hsnTsn) $engine"
    val notes: L8 get() = L8(notesTr, notesDe)
    val generationLabel: String get() = generation.ifBlank { model }
    val yearLabel: String get() = year.ifBlank { if (yearStart > 0) "$yearStart-$yearEnd" else "" }

    companion object {
        fun fallback() = VehicleDef(
            "mazda_cx5_22d", "Mazda", "CX-5 (KE Facelift)", "11.2015", "7118/AFE",
            "2.2 SKYACTIV-D 175 AWD", "Dizel", 58.0, 129, 175,
            "ISO 15765-4 CAN", "12V 85-95Ah EFB", 54, 21, "F1-F5", "", "")
    }
}

object Vehicles {
    var all: List<VehicleDef> = emptyList()
    var brands: List<String> = emptyList()
    private val byBrandMap = LinkedHashMap<String, MutableList<VehicleDef>>()

    fun load(context: Context) {
        if (all.isNotEmpty()) return
        runCatching {
            val text = context.assets.open("ar_obd2_vehicles_master.json")
                .bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            val arr = root.getJSONArray("vehicles")
            val list = ArrayList<VehicleDef>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val fl = o.optJSONObject("fuse_layout")
                val protoArr = o.optJSONArray("protocols")
                val protocols = if (protoArr != null) {
                    List(protoArr.length()) { k -> protoArr.getString(k) }
                } else emptyList()
                val v = VehicleDef(
                    id = o.getString("id"),
                    brand = o.getString("brand"),
                    model = o.getString("model"),
                    year = o.optString("year"),
                    hsnTsn = o.optString("hsn_tsn"),
                    engine = o.optString("engine"),
                    fuel = o.optString("fuel"),
                    tankL = o.optDouble("tank_l", 0.0),
                    powerKw = o.optInt("power_kw"),
                    powerHp = o.optInt("power_hp"),
                    protocol = o.optString("protocol"),
                    battery = o.optString("battery"),
                    engineFuses = fl?.optInt("engine") ?: 0,
                    cabinFuses = fl?.optInt("cabin") ?: 0,
                    batteryFuses = fl?.optString("battery") ?: "-",
                    notesTr = o.optString("notes_tr"),
                    notesDe = o.optString("notes_de"),
                    generation = o.optString("generation"),
                    chassis = o.optString("chassis"),
                    body = o.optString("body"),
                    yearStart = o.optInt("year_start", 0),
                    yearEnd = o.optInt("year_end", 0),
                    protocols = protocols,
                )
                list.add(v)
                byBrandMap.getOrPut(v.brand) { mutableListOf() }.add(v)
            }
            all = list
            // JSON'daki marka sırasını koru
            val order = ArrayList<String>()
            val ba = root.optJSONArray("brands")
            if (ba != null) for (i in 0 until ba.length()) order.add(ba.getString(i))
            order.addAll(byBrandMap.keys.filter { it !in order })
            brands = order.filter { byBrandMap.containsKey(it) }.ifEmpty { byBrandMap.keys.toList() }
        }
        if (all.isEmpty()) {
            all = listOf(VehicleDef.fallback())
            brands = listOf("Mazda")
            byBrandMap["Mazda"] = mutableListOf(all.first())
        }
    }

    fun byId(id: String): VehicleDef? = all.firstOrNull { it.id == id }

    fun byBrand(brand: String): List<VehicleDef> =
        byBrandMap[brand] ?: all.filter { it.brand == brand }

    /**
     * VIN (Mode 09 PID 02 / 22 F1 90) içindeki WMI kodundan marka tahmini.
     * Gerçek uygulamada okunan VIN buraya verilir.
     */
    fun brandFromVin(vin: String): String? {
        if (vin.length < 3) return null
        val wmi = vin.substring(0, 3).uppercase(Locale.ROOT)
        return when {
            wmi.startsWith("JM") || wmi.startsWith("JMZ") -> "Mazda"
            wmi == "WVW" || wmi == "WV1" || wmi == "WV2" -> "Volkswagen"
            wmi == "WAU" || wmi == "WA1" -> "Audi"
            wmi == "TMB" -> "Skoda"
            wmi == "VSS" -> "Seat"
            wmi.startsWith("WBA") || wmi.startsWith("WBS") -> "BMW"
            wmi.startsWith("WMW") -> "MINI"
            wmi.startsWith("WDB") || wmi.startsWith("WDD") -> "Mercedes-Benz"
            wmi.startsWith("WF0") -> "Ford"
            wmi == "W0L" -> "Opel"
            wmi.startsWith("VF1") -> "Renault"
            wmi.startsWith("UU1") -> "Dacia"
            wmi.startsWith("VF3") -> "Peugeot"
            wmi.startsWith("VF7") -> "Citroën"
            wmi.startsWith("JTD") -> "Toyota"
            wmi.startsWith("JTH") -> "Lexus"
            wmi.startsWith("KMH") -> "Hyundai"
            wmi.startsWith("KNA") -> "Kia"
            wmi.startsWith("ZFA") -> "Fiat"
            wmi.startsWith("YV1") -> "Volvo"
            wmi.startsWith("SJN") -> "Nissan"
            wmi.startsWith("JHM") -> "Honda"
            else -> null
        }
    }
}
