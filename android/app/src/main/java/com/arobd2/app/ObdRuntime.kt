package com.arobd2.app

import android.content.Context
import com.arobd2.app.data.obdb.ObdbCommand
import com.arobd2.app.data.obdb.ObdbRawResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * ObdRuntime.kt — v2.8.0 gerçek donanım çalışma zamanı.
 *
 * Tek bir Elm327ConnectionManager örneğini tüm ekranlarla paylaşır.
 * Demo üretici YOKTUR: bağlantı yoksa veya sensör desteklenmiyorsa
 * değerler NaN kalır ve ekranlar "Veri Yok / N/A" gösterir.
 */
object LiveRuntime {
    var rpm by mutableStateOf(Double.NaN)
    var speed by mutableStateOf(Double.NaN)
    var coolTemp by mutableStateOf(Double.NaN)
    var engineLoad by mutableStateOf(Double.NaN)
    var map by mutableStateOf(Double.NaN)
    var throttle by mutableStateOf(Double.NaN)
    var intakeTemp by mutableStateOf(Double.NaN)
    var fuelLevel by mutableStateOf(Double.NaN)
    var maf by mutableStateOf(Double.NaN)
    var voltage by mutableStateOf(Double.NaN)
    var absOnline by mutableStateOf<Boolean?>(null)
    var mil by mutableStateOf<Boolean?>(null)
    var activeDtc by mutableStateOf<Int?>(null)

    /** Tüm PID'lerin son gerçek değerleri (NaN = veri yok). */
    val readings = mutableStateMapOf<String, Double>()

    val engineOn: Boolean get() = rpm.isFinite() && rpm > 0.0

    fun rpmText(): String = if (rpm.isFinite()) rpm.toInt().toString() else "N/A"
    fun speedText(): String = if (speed.isFinite()) speed.toInt().toString() else "N/A"
    fun coolText(): String = if (coolTemp.isFinite()) "%.0f°C".format(coolTemp) else "N/A"
    fun voltText(): String = if (voltage.isFinite()) "%.2f V".format(voltage) else "N/A"
    fun valueText(id: String, unit: String = ""): String {
        val v = readings[id] ?: return "N/A"
        if (!v.isFinite()) return "N/A"
        return (if (kotlin.math.abs(v - v.toLong()) < 0.01) "%.0f".format(v) else "%.1f".format(v)) +
            (if (unit.isBlank()) "" else " $unit")
    }

    fun reset() {
        rpm = Double.NaN; speed = Double.NaN; coolTemp = Double.NaN
        engineLoad = Double.NaN; map = Double.NaN; throttle = Double.NaN
        intakeTemp = Double.NaN; fuelLevel = Double.NaN; maf = Double.NaN
        voltage = Double.NaN; absOnline = null; mil = null; activeDtc = null
        readings.clear()
    }
}

data class DtcScanResult(
    val active: List<String>,
    val pending: List<String>,
    val permanent: List<String>,
    val fuseMatches: Map<String, List<FuseMatch>>,
    val error: String = "",
) {
    val total: Int get() = active.size + pending.size + permanent.size
}

data class ReadinessMonitor(
    val key: String,
    val tr: String,
    val de: String,
    val supported: Boolean,
    val complete: Boolean,
)

data class ReadinessResult(
    val mil: Boolean,
    val dtcCount: Int,
    val monitors: List<ReadinessMonitor>,
    val supported: Int,
    val ready: Int,
    val raw: String,
) {
    val allReady: Boolean get() = supported > 0 && ready >= supported
}

enum class CheckStatus { PENDING, RUNNING, OK, WARN, FAIL, NA }

data class CheckStep(
    val index: Int,
    val titleTr: String,
    val titleDe: String,
    val detailTr: String,
    val detailDe: String,
    val status: CheckStatus,
) {
    val title: L8 get() = L8(titleTr, titleDe)
    val detail: L8 get() = L8(detailTr, detailDe)
}

data class ModuleInfo(
    val id: String,
    val nameTr: String,
    val nameDe: String,
    val requestHeader: String,
    val responseHeader: String,
)

object ObdRuntime {
    private var manager: Elm327ConnectionManager? = null

    var elmConnected by mutableStateOf(false); private set
    var ecuConnected by mutableStateOf(false); private set
    var connecting by mutableStateOf(false); private set
    var status by mutableStateOf(""); private set
    var adapterId by mutableStateOf(""); private set
    var protocolName by mutableStateOf(""); private set
    var vin by mutableStateOf(""); private set
    var voltage by mutableStateOf(Double.NaN); private set
    var calibrationId by mutableStateOf(""); private set
    var lastError by mutableStateOf(""); private set
    var lastMode by mutableStateOf(""); private set
    var log by mutableStateOf<List<String>>(emptyList()); private set
    var modules by mutableStateOf<Map<String, Boolean>>(emptyMap()); private set
    var lastDtc by mutableStateOf<DtcScanResult?>(null); private set

    val isConnected: Boolean get() = elmConnected

    private fun addLog(line: String) {
        log = (log + line).takeLast(120)
    }

    /** Runtime'a gelen gerçek PID değerini tüm ekranlara yayar. */
    fun applyReading(reading: PidReading) {
        val v = reading.value
        if (v.isFinite()) LiveRuntime.readings[reading.id] = v
        else LiveRuntime.readings.remove(reading.id)
        when (reading.id) {
            "RPM" -> LiveRuntime.rpm = v
            "SPEED" -> LiveRuntime.speed = v
            "COOLANT_TEMP" -> LiveRuntime.coolTemp = v
            "ENGINE_LOAD" -> LiveRuntime.engineLoad = v
            "MAP", "BOOST_PRESS" -> LiveRuntime.map = v
            "THROTTLE" -> LiveRuntime.throttle = v
            "INTAKE_TEMP" -> LiveRuntime.intakeTemp = v
            "FUEL_LEVEL" -> LiveRuntime.fuelLevel = v
            "MAF" -> LiveRuntime.maf = v
            "OBD_VOLT", "BATT_VOLT", "AT_VOLT" -> {
                LiveRuntime.voltage = v
                voltage = v
            }
        }
    }

    suspend fun connect(
        context: Context,
        mode: ConnectMode,
        btAddress: String = "",
        btIsBle: Boolean = false,
        wifiHost: String = "",
        wifiPort: Int = 35000,
        usbDeviceId: Int = -1,
        usbBaud: Int = 0,
    ): Boolean {
        disconnect()
        lastError = ""
        status = "Bağlanıyor…"
        if (mode == ConnectMode.DEMO) {
            lastError = "Demo modu kaldırıldı. Gerçek ELM327 adaptörü bağlayın."
            status = lastError
            addLog(lastError)
            return false
        }
        connecting = true
        val mgr = Elm327ConnectionManager(
            context,
            mode,
            onStatus = { elm, ecu, msg ->
                elmConnected = elm
                ecuConnected = ecu
                status = msg
                addLog(msg)
            },
            onData = { applyReading(it) },
        )
        mgr.btAddress = btAddress
        mgr.btIsBle = btIsBle
        if (wifiHost.isNotBlank()) mgr.wifiHost = wifiHost
        mgr.wifiPort = wifiPort
        mgr.usbDeviceId = usbDeviceId
        mgr.usbBaud = usbBaud
        if (btAddress.isNotBlank()) Prefs.setBluetooth(btAddress, btIsBle)
        if (wifiHost.isNotBlank()) Prefs.setWifi(wifiHost, wifiPort)
        if (usbDeviceId >= 0) Prefs.setUsb(usbDeviceId, usbBaud)
        manager = mgr
        lastMode = mode.name
        Prefs.saveConnType(
            when (mode) {
                ConnectMode.USB -> "USB"
                ConnectMode.BLUETOOTH -> "BT"
                ConnectMode.WIFI -> "WIFI"
                ConnectMode.DEMO -> "DEMO"
            }
        )
        val ok = try {
            withContext(Dispatchers.IO) { mgr.connectNow() }
        } catch (e: Exception) {
            lastError = e.message ?: e.javaClass.simpleName
            false
        }
        elmConnected = mgr.initDone
        ecuConnected = mgr.ecuOnline
        adapterId = mgr.adapterIdentity
        protocolName = mgr.protocolString
        voltage = mgr.lastVoltage
        if (voltage.isFinite()) LiveRuntime.voltage = voltage
        if (ok && mgr.initDone) {
            status = "ELM327 hazır · ${adapterId.ifBlank { "?" }} · ${protocolName.ifBlank { "?" }}"
            addLog(status)
        } else {
            lastError = mgr.lastError.ifBlank { "ELM327 yanıt vermedi" }
            status = lastError
            addLog(lastError)
        }
        connecting = false
        return ok && mgr.initDone
    }

    fun disconnect() {
        runCatching { manager?.stop() }
        manager = null
        elmConnected = false
        ecuConnected = false
        connecting = false
        status = "Bağlantı kesildi"
        LiveRuntime.reset()
        modules = emptyMap()
        lastDtc = null
    }

    suspend fun runAtTest(): List<Pair<String, String>> =
        manager?.runAtTest() ?: listOf("ATI" to "Adaptör bağlı değil / N/A")

    suspend fun queryRaw(cmd: String, timeoutMs: Long = 1600): String =
        manager?.queryRaw(cmd, timeoutMs) ?: "NO DATA"

    /** OBDb sensörleri için header'ı otomatik yöneten güvenli komut kuyruğu. */
    suspend fun runObdbCommands(commands: List<ObdbCommand>): List<ObdbRawResult> {
        val mgr = manager ?: return emptyList()
        if (!mgr.initDone) return emptyList()
        return withContext(Dispatchers.IO) { mgr.runObdbCommands(commands) }
    }

    val activeHeader: String get() = manager?.activeHeader.orEmpty()

    suspend fun readVoltageNow(): Double {
        val mgr = manager ?: return Double.NaN
        val v = mgr.readVoltage()
        if (v.isFinite()) {
            voltage = v
            LiveRuntime.voltage = v
            LiveRuntime.readings["AT_VOLT"] = v
        }
        return v
    }

    suspend fun readVinNow(): String? {
        val mgr = manager ?: return null
        val v = mgr.readVin()
        if (v != null) {
            vin = v
            Prefs.persistVehicleVin(v)
            val brand = Vehicles.brandFromVin(v)
            if (brand != null && !Prefs.selectedVehicle.brand.equals(brand, true)) {
                addLog("VIN WMI: $brand")
            }
        }
        return v
    }

    suspend fun readCalibrationNow(): String? {
        val mgr = manager ?: return null
        val c = mgr.readCalibrationId()
        if (c != null) calibrationId = c
        return c
    }

    suspend fun readPidNow(id: String, header: String = ""): PidReading {
        val mgr = manager ?: return PidReading(id, Double.NaN, "")
        return mgr.readPidById(id, header)
    }

    suspend fun scanDtcs(): DtcScanResult {
        val mgr = manager
        if (mgr == null || !elmConnected) {
            val empty = DtcScanResult(emptyList(), emptyList(), emptyList(), emptyMap(), "Adaptör bağlı değil")
            lastDtc = empty
            return empty
        }
        mgr.pollingPaused = true
        return try {
            val active = mgr.readDtcCodes("03")
            val pending = mgr.readDtcCodes("07")
            val permanent = mgr.readDtcCodes("0A")
            val brand = Prefs.selectedVehicle.brand.ifBlank { "—" }
            val matches = LinkedHashMap<String, List<FuseMatch>>()
            (active + pending + permanent).distinct().forEach { code ->
                val m = FuseDatabase.matchDtc(brand, code)
                if (m.isNotEmpty()) matches[code] = m
            }
            val res = DtcScanResult(active, pending, permanent, matches)
            lastDtc = res
            LiveRuntime.activeDtc = active.size
            res
        } catch (e: Exception) {
            val res = DtcScanResult(emptyList(), emptyList(), emptyList(), emptyMap(),
                e.message ?: e.javaClass.simpleName)
            lastDtc = res
            res
        } finally {
            mgr.pollingPaused = false
        }
    }

    suspend fun readReadiness(): ReadinessResult? {
        val mgr = manager ?: return null
        mgr.pollingPaused = true
        return try {
            val resp = mgr.queryObd("01", "01", "7E0")
            if (resp.noData || resp.data.size < 4) return null
            val a = resp.data[0]; val b = resp.data[1]
            val c = resp.data[2]; val d = resp.data[3]
            val mil = (a and 0x80) != 0
            val count = a and 0x7F
            LiveRuntime.mil = mil
            LiveRuntime.activeDtc = count
            data class MonitorDef(val key: String, val tr: String, val de: String, val bit: Int)
            val continuous = listOf(
                MonitorDef("misfire", "Ateşleme kaçağı", "Zündaussetzer", 0),
                MonitorDef("fuel_system", "Yakıt sistemi", "Kraftstoffsystem", 1),
                MonitorDef("components", "Bileşenler", "Komponenten", 2),
            )
            val diesel = Prefs.selectedVehicle.fuel.contains("Dizel", true) ||
                Prefs.selectedVehicle.fuel.contains("Diesel", true)
            val nonContinuous = if (diesel) listOf(
                MonitorDef("nmhc", "NMHC katalizörü", "NMHC-Katalysator", 0),
                MonitorDef("nox", "NOx/SCR sistemi", "NOx/SCR-System", 1),
                MonitorDef("boost", "Turbo basınç kontrolü", "Ladedruckregelung", 2),
                MonitorDef("exhaust", "Egzoz gazı sensörü", "Abgassensor", 3),
                MonitorDef("pm", "Partikül filtresi (DPF)", "Partikelfilter (DPF)", 4),
                MonitorDef("egr", "EGR/VVT sistemi", "AGR/VVT-System", 5),
            ) else listOf(
                MonitorDef("catalyst", "Katalizör", "Katalysator", 0),
                MonitorDef("heated_cat", "Isıtmalı katalizör", "Beheizter Katalysator", 1),
                MonitorDef("evap", "Buhar (EVAP) sistemi", "Verdunstung (EVAP)", 2),
                MonitorDef("air", "İkincil hava sistemi", "Sekundärluft", 3),
                MonitorDef("ac", "Klima soğutucu", "Klimamittel", 4),
                MonitorDef("o2", "O2 sensörü", "O2-Sensor", 5),
                MonitorDef("o2_heater", "O2 sensör ısıtıcısı", "O2-Sensorheizung", 6),
                MonitorDef("egr", "EGR/VVT sistemi", "AGR/VVT-System", 7),
            )
            val monitors = ArrayList<ReadinessMonitor>()
            continuous.forEach { def ->
                val supported = (b and (1 shl (def.bit + 3))) != 0
                val complete = (b and (1 shl def.bit)) == 0
                monitors.add(ReadinessMonitor(def.key, def.tr, def.de, supported, complete))
            }
            nonContinuous.forEach { def ->
                val supported = (c and (1 shl def.bit)) != 0
                val complete = (d and (1 shl def.bit)) == 0
                monitors.add(ReadinessMonitor(def.key, def.tr, def.de, supported, complete))
            }
            val supported = monitors.count { it.supported }
            val ready = monitors.count { it.supported && it.complete }
            ReadinessResult(mil, count, monitors, supported, ready, resp.raw)
        } finally {
            mgr.pollingPaused = false
        }
    }

    suspend fun scanModules(): Map<String, Boolean> {
        val mgr = manager ?: return emptyMap()
        if (!elmConnected) return emptyMap()
        mgr.pollingPaused = true
        val list = listOf(
            ModuleInfo("ECM", "Motor kontrol (ECM/PCM)", "Motorsteuergerät (ECM/PCM)", "7E0", "7E8"),
            ModuleInfo("TCM", "Şanzıman (TCM/EGS)", "Getriebe (TCM/EGS)", "7E1", "7E9"),
            ModuleInfo("ABS", "ABS/ESP/DSC", "ABS/ESP/DSC", "760", "768"),
            ModuleInfo("SRS", "Airbag/SRS", "Airbag/SRS", "7A0", "7A8"),
            ModuleInfo("BCM", "Gövde/BCM/SAM", "Karosserie/BCM/SAM", "726", "72E"),
            ModuleInfo("BATT", "Akü/şarj modülü", "Batterie/Lademodul", "7E2", "7EA"),
        )
        val out = LinkedHashMap<String, Boolean>()
        try {
            for (m in list) {
                val ok = mgr.probeModule(m.requestHeader, m.responseHeader)
                out[m.id] = ok
                if (m.id == "ABS") LiveRuntime.absOnline = ok
            }
            // 7DF genel yayın: herhangi bir ECU yanıtı var mı?
            out["OBD"] = mgr.probeModule("7DF", "7E8")
        } catch (_: Exception) {
        } finally {
            mgr.pollingPaused = false
        }
        modules = out
        return out
    }

    /**
     * "Tam Araç Check-In" — her adım gerçek ELM327 sorgusu yürütür.
     * Progress callback'i gerçek adım sonuçlarıyla çağrılır; sahte ilerleme yoktur.
     */
    suspend fun runFullCheckIn(onStep: (List<CheckStep>) -> Unit) {
        val steps = mutableListOf<CheckStep>()
        fun emit() = onStep(steps.toList())
        fun add(index: Int, tr: String, de: String, status: CheckStatus,
                dtr: String, dde: String) {
            if (steps.size >= index) steps[index - 1] =
                CheckStep(index, tr, de, dtr, dde, status)
            else steps.add(CheckStep(index, tr, de, dtr, dde, status))
            emit()
        }
        val noAdapter = "ELM327 adaptörü bağlı değil. / ELM327-Adapter nicht verbunden."
        if (manager == null || !elmConnected) {
            add(1, "ELM327 adaptör & protokol", "ELM327-Adapter & Protokoll", CheckStatus.FAIL, noAdapter, noAdapter)
            add(2, "Akü / alternatör voltajı", "Batterie / Lichtmaschine", CheckStatus.NA, noAdapter, noAdapter)
            add(3, "VIN & Kalibrasyon kimliği", "VIN & Kalibrierungs-ID", CheckStatus.NA, noAdapter, noAdapter)
            add(4, "Aktif / bekleyen / kalıcı DTC", "Aktive / pendente / permanente DTC", CheckStatus.NA, noAdapter, noAdapter)
            add(5, "TÜV / emisyon hazırlığı", "TÜV / Abgasbereitschaft", CheckStatus.NA, noAdapter, noAdapter)
            return
        }
        val mgr = manager!!
        mgr.pollingPaused = true
        add(1, "ELM327 adaptör & protokol", "ELM327-Adapter & Protokoll", CheckStatus.RUNNING,
            "ATI / ATDP sorgulanıyor…", "ATI / ATDP werden abgefragt…")
        try {
            val ati = mgr.queryRaw("ATI", 1200).trim()
            val atdp = mgr.queryRaw("ATDP", 1200).trim()
            adapterId = ati.replace(Regex("[\\r\\n]+"), " ").trim()
            protocolName = atdp.replace(Regex("[\\r\\n]+"), " ").trim()
            if (adapterId.isBlank() || adapterId.contains("NO DATA", true) ||
                adapterId.contains("ERROR", true)) {
                add(1, "ELM327 adaptör & protokol", "ELM327-Adapter & Protokoll", CheckStatus.FAIL,
                    "Adaptör yanıt vermedi: ${adapterId.ifBlank { "N/A" }}",
                    "Adapter antwortet nicht: ${adapterId.ifBlank { "N/A" }}")
            } else {
                add(1, "ELM327 adaptör & protokol", "ELM327-Adapter & Protokoll", CheckStatus.OK,
                    "$adapterId · ${protocolName.ifBlank { "Protokol N/A" }}",
                    "$adapterId · ${protocolName.ifBlank { "Protokoll N/A" }}")
            }

            add(2, "Akü / alternatör voltajı", "Batterie / Lichtmaschine", CheckStatus.RUNNING,
                "ATRV & 01 42 okunuyor…", "ATRV & 01 42 werden gelesen…")
            val atrv = mgr.readVoltage()
            val pid42 = mgr.queryObd("01", "42", "7E0")
            val v42 = if (!pid42.noData && pid42.data.size >= 2)
                ((pid42.data[0] * 256) + pid42.data[1]) / 1000.0 else Double.NaN
            val v = if (v42.isFinite()) v42 else atrv
            if (v.isFinite()) {
                voltage = v; LiveRuntime.voltage = v
                val (st, tr, de) = when {
                    v < 12.2 -> Triple(CheckStatus.FAIL, "DÜŞÜK: %.2f V (<12.2 V) — akü/şarj kontrol edin.".format(v),
                        "NIEDRIG: %.2f V (<12.2 V) — Batterie/Ladung prüfen.".format(v))
                    v < 13.5 -> Triple(CheckStatus.WARN, "%.2f V (motor kapalı olabilir; 13.5–14.7 V şarj beklenir)".format(v),
                        "%.2f V (Motor evtl. aus; 13.5–14.7 V Ladespannung erwartet)".format(v))
                    v <= 14.7 -> Triple(CheckStatus.OK, "%.2f V — şarj sistemi sağlıklı.".format(v),
                        "%.2f V — Ladesystem gesund.".format(v))
                    else -> Triple(CheckStatus.WARN, "%.2f V — aşırı şarj (>14.7 V), regülatör kontrolü.".format(v),
                        "%.2f V — Überladung (>14.7 V), Regler prüfen.".format(v))
                }
                add(2, "Akü / alternatör voltajı", "Batterie / Lichtmaschine", st, tr, de)
            } else {
                add(2, "Akü / alternatör voltajı", "Batterie / Lichtmaschine", CheckStatus.NA,
                    "Voltaj okunamadı (ATRV/0142 yanıt yok).", "Spannung nicht lesbar (keine ATRV/0142-Antwort).")
            }

            add(3, "VIN & Kalibrasyon kimliği", "VIN & Kalibrierungs-ID", CheckStatus.RUNNING,
                "Mode 09 02 / 09 04 okunuyor…", "Mode 09 02 / 09 04 werden gelesen…")
            val vinNow = readVinNow()
            val cal = readCalibrationNow()
            when {
                vinNow != null && cal != null -> add(3, "VIN & Kalibrasyon kimliği", "VIN & Kalibrierungs-ID",
                    CheckStatus.OK, "VIN: $vinNow · CAL ID: $cal", "VIN: $vinNow · CAL ID: $cal")
                vinNow != null -> add(3, "VIN & Kalibrasyon kimliği", "VIN & Kalibrierungs-ID",
                    CheckStatus.WARN, "VIN: $vinNow · Kalibrasyon ID okunamadı (N/A)",
                    "VIN: $vinNow · Kalibrierungs-ID nicht lesbar (N/A)")
                cal != null -> add(3, "VIN & Kalibrasyon kimliği", "VIN & Kalibrierungs-ID",
                    CheckStatus.WARN, "VIN okunamadı (N/A) · CAL ID: $cal",
                    "VIN nicht lesbar (N/A) · CAL ID: $cal")
                else -> add(3, "VIN & Kalibrasyon kimliği", "VIN & Kalibrierungs-ID",
                    CheckStatus.NA, "VIN ve kalibrasyon ID bu araçta desteklenmiyor / N/A.",
                    "VIN und Kalibrierungs-ID werden nicht unterstützt / N/A.")
            }

            add(4, "Aktif / bekleyen / kalıcı DTC", "Aktive / pendente / permanente DTC", CheckStatus.RUNNING,
                "Mode 03, 07, 0A taranıyor…", "Mode 03, 07, 0A werden gescannt…")
            val active = mgr.readDtcCodes("03")
            val pending = mgr.readDtcCodes("07")
            val permanent = mgr.readDtcCodes("0A")
            val brand = Prefs.selectedVehicle.brand.ifBlank { "—" }
            val matches = LinkedHashMap<String, List<FuseMatch>>()
            (active + pending + permanent).distinct().forEach { code ->
                val m = FuseDatabase.matchDtc(brand, code)
                if (m.isNotEmpty()) matches[code] = m
            }
            val res = DtcScanResult(active, pending, permanent, matches)
            lastDtc = res
            if (res.total == 0) {
                add(4, "Aktif / bekleyen / kalıcı DTC", "Aktive / pendente / permanente DTC",
                    CheckStatus.OK, "Hata kodu yok (03/07/0A temiz).",
                    "Keine Fehlercodes (03/07/0A sauber).")
            } else {
                val fuseText = matches.values.flatten().take(3)
                    .joinToString(" · ") { "${it.entry.box} #${it.entry.no} ${it.entry.amp}" }
                add(4, "Aktif / bekleyen / kalıcı DTC", "Aktive / pendente / permanente DTC",
                    CheckStatus.WARN,
                    "Aktif: ${active.joinToString(", ").ifBlank { "—" }} · Bekleyen: ${pending.joinToString(", ").ifBlank { "—" }} · Kalıcı: ${permanent.joinToString(", ").ifBlank { "—" }}" +
                        if (fuseText.isNotBlank()) "\nSigorta eşleşmesi: $fuseText" else "",
                    "Aktiv: ${active.joinToString(", ").ifBlank { "—" }} · Pendente: ${pending.joinToString(", ").ifBlank { "—" }} · Permanent: ${permanent.joinToString(", ").ifBlank { "—" }}" +
                        if (fuseText.isNotBlank()) "\nSicherungszuordnung: $fuseText" else "")
            }

            add(5, "TÜV / emisyon hazırlığı", "TÜV / Abgasbereitschaft", CheckStatus.RUNNING,
                "Mode 01 PID 01 hazırlık bitleri okunuyor…", "Mode 01 PID 01 Bereitschaftsbits werden gelesen…")
            val readiness = readReadiness()
            if (readiness == null) {
                add(5, "TÜV / emisyon hazırlığı", "TÜV / Abgasbereitschaft", CheckStatus.NA,
                    "Hazırlık verisi yok / sensör desteklenmiyor (N/A).",
                    "Keine Bereitschaftsdaten / Sensor nicht unterstützt (N/A).")
            } else {
                val notReady = readiness.monitors.filter { it.supported && !it.complete }
                val status = if (readiness.allReady) CheckStatus.OK else CheckStatus.WARN
                val detailTr = "MIL: ${if (readiness.mil) "AÇIK" else "kapalı"} · DTC: ${readiness.dtcCount} · " +
                    "Hazır: ${readiness.ready}/${readiness.supported}" +
                    if (notReady.isNotEmpty()) " · Hazır değil: ${notReady.joinToString(", ") { it.tr }}" else ""
                val detailDe = "MIL: ${if (readiness.mil) "AN" else "aus"} · DTC: ${readiness.dtcCount} · " +
                    "Bereit: ${readiness.ready}/${readiness.supported}" +
                    if (notReady.isNotEmpty()) " · Nicht bereit: ${notReady.joinToString(", ") { it.de }}" else ""
                add(5, "TÜV / emisyon hazırlığı", "TÜV / Abgasbereitschaft", status, detailTr, detailDe)
            }
        } catch (e: Exception) {
            if (steps.size < 5) {
                add(steps.size + 1, "Check-In hatası", "Check-In-Fehler", CheckStatus.FAIL,
                    e.message ?: e.javaClass.simpleName, e.message ?: e.javaClass.simpleName)
            }
        } finally {
            mgr.pollingPaused = false
        }
    }

    /**
     * v3.3.0 — Periyodik arıza kontrolü (ConnectionWatchdog) için tek nokta
     * API: 01 01 (MIL/DTC sayısı) + Mode 03 (Confirmed) + Mode 07 (Pending).
     */
    suspend fun readFaultStatus(): FaultStatus {
        val mgr = manager ?: return FaultStatus(milOn = false, dtcCount = 0, activeDtcs = emptyList(), pendingDtcs = emptyList())
        if (!mgr.initDone || mgr.pollingPaused) return FaultStatus(milOn = false, dtcCount = 0, activeDtcs = emptyList(), pendingDtcs = emptyList())
        val resp = try {
            mgr.queryObd("01", "01", "7E0")
        } catch (_: Exception) {
            return FaultStatus(milOn = false, dtcCount = 0, activeDtcs = emptyList(), pendingDtcs = emptyList())
        }
        if (resp.noData || resp.data.size < 4) return FaultStatus(milOn = false, dtcCount = 0, activeDtcs = emptyList(), pendingDtcs = emptyList())
        val a = resp.data[0]
        val milOn = (a and 0x80) != 0
        val dtcCount = a and 0x7F
        val activeDtcs = try { mgr.readDtcCodes("03") } catch (_: Exception) { emptyList() }
        val pendingDtcs = try { mgr.readDtcCodes("07") } catch (_: Exception) { emptyList() }
        return FaultStatus(milOn, dtcCount, activeDtcs, pendingDtcs)
    }
}

/** v3.3.0 — Watchdog'nin "01 01 + Mode 03 + Mode 07" kontrol sonucu. */
data class FaultStatus(
    val milOn: Boolean,
    val dtcCount: Int,
    val activeDtcs: List<String>,
    val pendingDtcs: List<String>,
) {
    val hasFaults: Boolean get() = activeDtcs.isNotEmpty() || pendingDtcs.isNotEmpty()
}
