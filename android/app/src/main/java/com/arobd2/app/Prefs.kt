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
    var selectedVehicleId by mutableStateOf("")
    var lastBrand by mutableStateOf("")
    var vehicleVin by mutableStateOf("")
    var autoCaptureEnabled by mutableStateOf(true)
    var themeName by mutableStateOf("CARBON_COPPER_PRO")
    var wifiHost by mutableStateOf("192.168.0.10")
    var wifiPort by mutableStateOf(35000)
    var btAddress by mutableStateOf("")
    var btIsBle by mutableStateOf(false)
    var usbDeviceId by mutableStateOf(-1)
    var usbBaud by mutableStateOf(0)
    // v3.2.2 — OBDb v3 veri katmanı seçimleri
    var obdbVehicleName by mutableStateOf("")
    var obdbSelectedSensors by mutableStateOf<Set<String>>(emptySet())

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
        selectedVehicleId = p.getString("vehicle_id", "") ?: ""
        lastBrand = p.getString("last_brand", "") ?: ""
        vehicleVin = p.getString("vehicle_vin", "") ?: ""
        autoCaptureEnabled = p.getBoolean("auto_capture_enabled", true)
        themeName = p.getString("theme_name", "CARBON_COPPER_PRO") ?: "CARBON_COPPER_PRO"
        wifiHost = p.getString("wifi_host", "192.168.0.10") ?: "192.168.0.10"
        wifiPort = p.getInt("wifi_port", 35000)
        btAddress = p.getString("bt_address", "") ?: ""
        btIsBle = p.getBoolean("bt_is_ble", false)
        usbDeviceId = p.getInt("usb_device_id", -1)
        usbBaud = p.getInt("usb_baud", 0)
        obdbVehicleName = p.getString("obdb_vehicle", "") ?: ""
        obdbSelectedSensors = (p.getString("obdb_sensors", "") ?: "")
            .split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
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
        Vehicles.byId(id)?.let { 
            lastBrand = it.brand 
            // Reaktif güncelleme: selectedVehicleId değiştiği için tüm ekranlar otomatik güncellenir
        } ?: run { }
        sp?.edit()?.putString("vehicle_id", id)?.apply()
        if (lastBrand.isNotBlank()) sp?.edit()?.putString("last_brand", lastBrand)?.apply()
    }

    fun persistLastBrand(brand: String) {
        lastBrand = brand
        sp?.edit()?.putString("last_brand", brand)?.apply()
    }

    fun persistVehicleVin(vin: String) {
        vehicleVin = vin
        sp?.edit()?.putString("vehicle_vin", vin)?.apply()
    }

    /** OBDb araç seçimi kalıcı hafızaya yazılır (SharedPreferences). */
    fun setObdbVehicle(name: String) {
        obdbVehicleName = name
        sp?.edit()?.putString("obdb_vehicle", name)?.apply()
    }

    fun setObdbSensors(keys: Set<String>) {
        obdbSelectedSensors = keys
        sp?.edit()?.putString("obdb_sensors", keys.sorted().joinToString(","))?.apply()
    }

    fun saveConnType(v: String) { connType = v; sp?.edit()?.putString("conn_type", v)?.apply() }
    fun setWifi(host: String, port: Int) {
        wifiHost = host; wifiPort = port
        sp?.edit()?.putString("wifi_host", host)?.putInt("wifi_port", port)?.apply()
    }
    fun setBluetooth(address: String, isBle: Boolean) {
        btAddress = address; btIsBle = isBle
        sp?.edit()?.putString("bt_address", address)?.putBoolean("bt_is_ble", isBle)?.apply()
    }
    fun setUsb(deviceId: Int, baud: Int) {
        usbDeviceId = deviceId; usbBaud = baud
        sp?.edit()?.putInt("usb_device_id", deviceId)?.putInt("usb_baud", baud)?.apply()
    }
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
        get() = Vehicles.byId(selectedVehicleId) ?: VehicleDef.empty()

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
    val wmi: String = "",
) {
    val display: String get() = "$brand $model ($year | $hsnTsn) $engine"
    val notes: L8 get() = L8(notesTr, notesDe)
    val generationLabel: String get() = generation.ifBlank { model }
    val yearLabel: String get() = year.ifBlank { if (yearStart > 0) "$yearStart-$yearEnd" else "" }

    companion object {
        fun empty() = VehicleDef(
            "", "—", "Araç seçilmedi / Kein Fahrzeug", "", "—",
            "", "", 0.0, 0, 0, "", "", 0, 0, "-", "", "")
        fun fallback() = empty()
    }
}

object Vehicles {
    var all: List<VehicleDef> = emptyList()
    var brands: List<String> = emptyList()
    private val byBrandMap = LinkedHashMap<String, MutableList<VehicleDef>>()
    private val byWmiMap = HashMap<String, MutableList<VehicleDef>>()

    /** Gerçek WMI (World Manufacturer Identifier) → marka eşlemesi. */
    private val WMI_BRAND = mapOf(
        // Mercedes-Benz
        "WDB" to "Mercedes-Benz", "WDD" to "Mercedes-Benz", "W1K" to "Mercedes-Benz",
        "W1N" to "Mercedes-Benz", "4JG" to "Mercedes-Benz", "55S" to "Mercedes-Benz",
        "WDC" to "Mercedes-Benz", "W1V" to "Mercedes-Benz",
        // BMW / MINI
        "WBA" to "BMW", "WBS" to "BMW", "WBY" to "BMW", "WBX" to "BMW", "W3B" to "BMW",
        "WMW" to "MINI", "W4W" to "MINI",
        // Volkswagen Group
        "WVW" to "Volkswagen", "WV1" to "Volkswagen", "WV2" to "Volkswagen",
        "WVG" to "Volkswagen", "WVB" to "Volkswagen", "1VW" to "Volkswagen",
        "WAU" to "Audi", "WA1" to "Audi", "WAU" to "Audi", "TRU" to "Audi",
        "TMB" to "Skoda", "TMP" to "Skoda", "VSS" to "Seat", "VSE" to "Seat",
        "WP0" to "Porsche", "WP1" to "Porsche",
        // Stellantis / Opel / Ford
        "W0L" to "Opel", "W0V" to "Opel", "W0S" to "Opel", "XUF" to "Opel",
        "WF0" to "Ford", "WF1" to "Ford", "WF2" to "Ford", "1FA" to "Ford",
        "VF1" to "Renault", "VF2" to "Renault", "VF3" to "Peugeot",
        "VF6" to "Peugeot", "VF7" to "Citroën", "VR1" to "Citroën",
        "VXK" to "Citroën", "ZFA" to "Fiat", "ZAR" to "Alfa Romeo",
        // Türkiye / Asya
        "NM0" to "Ford", "NMT" to "Toyota", "NLT" to "Togg", "NLH" to "Togg",
        "JTD" to "Toyota", "JTH" to "Lexus", "JTM" to "Toyota",
        "JHM" to "Honda", "JHL" to "Honda", "JN1" to "Nissan",
        "KMH" to "Hyundai", "KNA" to "Kia", "KND" to "Kia",
        "JMB" to "Mitsubishi", "JA4" to "Mitsubishi", "SJN" to "Nissan",
        "YV1" to "Volvo", "YV4" to "Volvo", "LVY" to "Volvo",
        "LSV" to "Volkswagen", "LGW" to "Great Wall",
        "JMZ" to "Mazda", "JM1" to "Mazda", "JM3" to "Mazda",
    )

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
                    wmi = o.optString("wmi", ""),
                )
                list.add(v)
                byBrandMap.getOrPut(v.brand) { mutableListOf() }.add(v)
                if (v.wmi.isNotBlank()) byWmiMap.getOrPut(v.wmi.uppercase(Locale.ROOT)) { mutableListOf() }.add(v)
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
            all = emptyList()
            brands = emptyList()
        }
    }

    fun byId(id: String): VehicleDef? = if (id.isBlank()) null else all.firstOrNull { it.id == id }

    fun byBrand(brand: String): List<VehicleDef> =
        byBrandMap[brand] ?: all.filter { it.brand == brand }

    fun brandsMatching(wmi: String): List<String> {
        val v = byWmiMap[wmi]?.map { it.brand }?.distinct()
        if (!v.isNullOrEmpty()) return v
        val b = WMI_BRAND[wmi]
        return if (b != null) listOf(b) else emptyList()
    }

    /**
     * VIN içindeki gerçek WMI kodundan marka çözümü.
     * Önce araç veritabanındaki 16.000+ kaydın wmi alanı, sonra tam WMI tablosu,
     * en son yaygın WMI önekleri kullanılır. Eşleşme yoksa null döner; çağıran
     * kullanıcının seçili markasını KORUMAK zorundadır (Mazda'ya düşmez).
     */
    fun brandFromVin(vin: String): String? {
        val clean = vin.uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")
        if (clean.length < 3) return null
        val wmi = clean.substring(0, 3)
        byWmiMap[wmi]?.firstOrNull()?.brand?.let { return it }
        WMI_BRAND[wmi]?.let { return it }
        // 2 haneli üretici öneki (ör. W0, WF, VF, JM)
        val prefix = wmi.substring(0, 2)
        byWmiMap.keys.firstOrNull { it.startsWith(prefix) }?.let { return byWmiMap[it]?.firstOrNull()?.brand }
        val prefixBrand = when {
            wmi.startsWith("WDB") || wmi.startsWith("WDD") || wmi.startsWith("W1K") ||
                wmi.startsWith("W1N") || wmi.startsWith("4JG") -> "Mercedes-Benz"
            wmi.startsWith("WBA") || wmi.startsWith("WBS") || wmi.startsWith("WBY") -> "BMW"
            wmi.startsWith("WVW") || wmi.startsWith("WV1") || wmi.startsWith("WV2") -> "Volkswagen"
            wmi.startsWith("WAU") || wmi.startsWith("WA1") -> "Audi"
            wmi.startsWith("W0L") -> "Opel"
            wmi.startsWith("WF0") -> "Ford"
            wmi.startsWith("VF1") -> "Renault"
            wmi.startsWith("VF3") -> "Peugeot"
            wmi.startsWith("VF7") -> "Citroën"
            wmi.startsWith("TMB") -> "Skoda"
            wmi.startsWith("VSS") -> "Seat"
            wmi.startsWith("JTD") || wmi.startsWith("JTH") -> "Toyota"
            wmi.startsWith("KMH") -> "Hyundai"
            wmi.startsWith("KNA") -> "Kia"
            wmi.startsWith("ZFA") -> "Fiat"
            wmi.startsWith("YV1") -> "Volvo"
            wmi.startsWith("SJN") -> "Nissan"
            wmi.startsWith("JHM") -> "Honda"
            wmi.startsWith("JMZ") || wmi.startsWith("JM1") -> "Mazda"
            else -> null
        }
        return prefixBrand?.takeIf { brands.contains(it) }
    }

    /** WMI'ye uygun ilk araç; kullanıcının markası korunur. */
    fun suggestedVehicle(vin: String, keep: VehicleDef? = null): VehicleDef? {
        val brand = brandFromVin(vin) ?: return keep
        if (keep != null && keep.brand == brand && keep.id.isNotBlank()) return keep
        return byBrand(brand).firstOrNull()
    }
}
