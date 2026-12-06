package com.arobd2.app

/**
 * Localization.kt — Çift dil (Türkçe / Almanca) sözlüğü ve yardımcıları.
 * Üst bardaki 🇹🇷 TR / 🇩🇪 DE butonu ile tüm ekranlar yeniden çizilir.
 */
object Lang {
    var current: String = "tr" // "tr" | "de"
    val isDE: Boolean get() = current == "de"
}

data class L8(val tr: String, val de: String) {
    fun get(): String = if (Lang.isDE) de else tr
    override fun toString(): String = get()
}

/** Türkçe-Almanca statik sözlük (menüler, butonlar, durumlar). */
val T = object {
    val appName = L8("AR-OBD2", "AR-OBD2")
    val liveCockpit = L8("🚗 CANLI SÜRÜŞ KOKPİTİ (LIVE DRIVING)", "🚗 LIVE-DRIVING-COCKPIT (LIVE FAHREN)")
    val fuseMenu = L8("⚡ SİGORTA KONTROL & TESPİT (SICHERUNGEN)", "⚡ SICHERUNGEN-DIAGNOSE")
    val customizeDash = L8("📊 Özelleştirilebilir Kadranlar (Min/Max Hafızalı)", "📊 Anpassbare Anzeigen (Min/Max)")
    val allSensors = L8("🌡️ Tüm Sensörler Listesi (31+ PID Canlı Tablo)", "🌡️ Alle Sensoren (31+ PID Tabelle)")
    val dtcMenu = L8("🔴 Arıza Kodları Oku & Sil (DTC + Kütüphane)", "🔴 Fehlercodes Lesen & Löschen (DTC)")
    val freezeFrame = L8("🧊 Dondurulmuş Çerçeve (Freeze Frame - Mode 02)", "🧊 Standbild (Freeze Frame - Mode 02)")
    val batteryTest = L8("🔋 Akü & i-stop Detaylı Testi", "🔋 Batterie & i-stop Detaillierter Test")
    val dpfService = L8("🧹 Mazda DPF & UDS Servis Sıfırlama", "🧹 Mazda DPF & UDS Service-Reset")
    val imReadiness = L8("🖥️ I/M Hazırlık & Emisyon Testi (TÜV)", "🖥️ I/M-Bereitschaft & Abgastest (TÜV)")
    val o2Test = L8("💨 Egzoz & O2 Sensör Testi", "💨 Abgas- & O2-Sensortest")
    val accelTest = L8("🏎️ Hızlanma Testleri (0-100 / 80-120)", "🏎️ Beschleunigungstests (0-100 / 80-120)")
    val dataLog = L8("💾 Veri Kaydı (CSV Logger) & Geçmiş", "💾 Datenlogger (CSV) & Verlauf")
    val vehicleInfo = L8("🪪 Araç Bilgisi (VIN, CVN, 7118/AFE)", "🪪 Fahrzeuginfo (VIN, CVN, 7118/AFE)")
    val settings = L8("⚙️ Ayarlar, Ham Hex Konsolu & Otomatik Güncelleme", "⚙️ Einstellungen, Hex-Konsole & Auto-Update")
    val detailBtn = L8("ℹ️ DETAY / AÇIKLAMA", "ℹ️ DETAIL / ERKLÄRUNG")
    val elm = L8("ELM:", "ELM:")
    val ecu = L8("ECU:", "ECU:")
    val connected = L8("Bağlı", "Verbunden")
    val notConnected = L8("Bağlı Değil", "Nicht verbunden")
    val connect = L8("BAĞLAN (CONNECT)", "VERBINDEN")
    val disconnect = L8("KES (DISCONNECT)", "TRENNEN")
    val demoMode = L8("DEMO MODU (Start Demo)", "DEMO-MODUS (Start Demo)")
    val usbOtg = L8("USB OTG", "USB OTG")
    val bluetooth = L8("BLUETOOTH", "BLUETOOTH")
    val wifi = L8("WI-FI / WLAN", "WLAN")
    val back = L8("← Geri", "← Zurück")
    val noData = L8("Veri yok", "Keine Daten")
    val vol = L8("Volt", "Spannung")
    val amp = L8("Amper", "Strom")
    val watt = L8("Güç", "Leistung")
    val soc = L8("Doluluk SOC", "SOC")
    val soh = L8("SOH", "SOH")
    val life = L8("Kalan Süre", "Restdauer")
}

/** 11 gösterge başlıkları (Çift dil). */
val GAUGE_TITLES = listOf(
    "BatteryStatus" to L8("AKÜ DURUMU", "BATTERIESTATUS"),
    "LiveFault" to L8("CANLI ARIZA GÖSTERGESİ", "LIVE-FEHLERANZEIGE"),
    "FuseMonitor" to L8("SİGORTA & ELEKTRİK DEVRE DURUMU", "SICHERUNGS- & STROMKREISSTATUS"),
    "SpeedRpm" to L8("HIZ & DEVİR", "GESCHWINDIGKEIT & DREHZAHL"),
    "FuelRange" to L8("YAKIT DURUMU & MENZİL", "KRAFTSTOFF & REICHWEITE"),
    "SensorsHealth" to L8("SENSÖRLER DURUMU", "SENSORSTATUS"),
    "BrakeSystem" to L8("FREN DURUMU", "BREMSZUSTAND"),
    "TripRest" to L8("YOLCULUK & MOLA ZAMANI", "FAHRTZEIT & PAUSENEMPFEHLUNG"),
    "EngineBoost" to L8("MOTOR & TURBO BASINCI", "MOTOR- & LADEDRUCK"),
    "Temperatures" to L8("HARARET / SICAKLIKLAR", "MOTORTEMPERATUR"),
    "OverallHealth" to L8("GENEL DURUM BİLDİRİMİ", "GESAMTZUSTAND"),
)

/** Statik durum sözlüğü (sürüş içi hızlı çeviriler). */
object LiveDict {
    fun gear(raw: Int): String = when (raw) {
        0, 1 -> "P"
        2 -> "R"
        3 -> "N"
        else -> if (raw <= 9) "D${raw - 3}" else "D"
    }
}
