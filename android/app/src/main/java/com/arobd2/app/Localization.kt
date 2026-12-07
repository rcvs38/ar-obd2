package com.arobd2.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Localization.kt — Çift dil (Türkçe / Almanca) motoru.
 *
 * ÖNEMLİ: `Lang.current` artık Compose `mutableStateOf`. Böylece 🇹🇷/🇩🇪 butonuna
 * basıldığında onu okuyan TÜM composable'lar anında yeniden çizilir (reaktif).
 * Seçim Prefs üzerinden kalıcıdır (SharedPreferences).
 */
object Lang {
    var current by mutableStateOf(Prefs.lang)
        private set
    val isDE: Boolean get() = current == "de"

    /** Dili değiştirir + kalıcı kaydeder + tüm ekranları yeniden çizer. */
    fun set(code: String) {
        val c = if (code == "de") "de" else "tr"
        if (current == c) return
        current = c
        Prefs.persistLang(c)
    }

    fun toggle() = set(if (isDE) "tr" else "de")

    /** Prefs yüklendikten sonra ilk senkron. */
    fun syncFromPrefs() { current = Prefs.lang }
}

data class L8(val tr: String, val de: String) {
    fun get(): String = if (Lang.current == "de") de else tr
    override fun toString(): String = get()
}

/** Kısa yardımcı: l("Türkçe", "Deutsch") */
fun l(tr: String, de: String): String = if (Lang.isDE) de else tr

/** Türkçe-Almanca statik sözlük (menüler, butonlar, durumlar). */
object T {
    val appName = L8("AR-OBD2", "AR-OBD2")
    val liveCockpit = L8("🚗 CANLI SÜRÜŞ KOKPİTİ (LIVE DRIVING)", "🚗 LIVE-DRIVING-COCKPIT (LIVE FAHREN)")
    val fuseMenu = L8("⚡ SİGORTA KONTROL & TESPİT (SICHERUNGEN)", "⚡ SICHERUNGEN-DIAGNOSE")
    val customizeDash = L8("📊 Özelleştirilebilir Kadranlar (Min/Max Hafızalı)", "📊 Anpassbare Anzeigen (Min/Max)")
    val allSensors = L8("🌡️ Tüm Sensörler Listesi (31+ PID Canlı Tablo)", "🌡️ Alle Sensoren (31+ PID Tabelle)")
    val dtcMenu = L8("🔴 Arıza Bul & Sil (DTC Detay + İnternet)", "🔴 Fehlercodes Lesen & Löschen (DTC)")
    val freezeFrame = L8("🧊 Dondurulmuş Çerçeve (Freeze Frame - Mode 02)", "🧊 Standbild (Freeze Frame - Mode 02)")
    val batteryTest = L8("🔋 Akü & i-stop Detaylı Testi", "🔋 Batterie & i-stop Detaillierter Test")
    val dpfService = L8("🧹 Mazda DPF & UDS Servis Sıfırlama", "🧹 Mazda DPF & UDS Service-Reset")
    val imReadiness = L8("🖥️ I/M Hazırlık & Emisyon Testi (TÜV)", "🖥️ I/M-Bereitschaft & Abgastest (TÜV)")
    val o2Test = L8("💨 Egzoz & O2 Sensör Testi", "💨 Abgas- & O2-Sensortest")
    val accelTest = L8("🏎️ Hızlanma Testleri (0-100 / 80-120)", "🏎️ Beschleunigungstests (0-100 / 80-120)")
    val dataLog = L8("💾 Veri Kaydı (CSV Logger) & Geçmiş", "💾 Datenlogger (CSV) & Verlauf")
    val vehicleInfo = L8("🪪 Araç Bilgisi (VIN, CVN, 7118/AFE)", "🪪 Fahrzeuginfo (VIN, CVN, 7118/AFE)")
    val settings = L8("⚙️ Yönetici & Ayarlar (Şifreli)", "⚙️ Admin & Einstellungen (Passwort)")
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

    // ---- Araç seçimi ----
    val selectedVehicle = L8("SEÇİLİ ARAÇ", "GEWÄHLTES FAHRZEUG")
    val changeVehicle = L8("Araba Seç / Değiştir ▼", "Fahrzeug wählen / ändern ▼")
    val vehicleSelect = L8("🚘 ARAÇ SEÇİMİ", "🚘 FAHRZEUGAUSWAHL")
    val brand = L8("Marka", "Marke")
    val model = L8("Model", "Modell")
    val selectVehicleHint = L8("Marka seçin, ardından modeli işaretleyin. Seçim tüm ekranlara anında uygulanır.",
        "Marke wählen, dann Modell markieren. Auswahl gilt sofort für alle Bildschirme.")
    val autoVin = L8("📡 OTOMATİK VIN ALGILAMA (Mode 09 PID 02 / 22 F1 90)", "📡 AUTOMATISCHE VIN-ERKENNUNG (Mode 09 PID 02 / 22 F1 90)")
    val vinRead = L8("VIN Oku", "VIN lesen")
    val vinDetected = L8("Algılanan marka: ", "Erkannte Marke: ")
    val vinNotFound = L8("VIN okunamadı. Marka/modeli elle seçin.", "VIN nicht lesbar. Marke/Modell manuell wählen.")

    // ---- Yönetici paneli ----
    val adminTitle = L8("🔐 YÖNETİCİ & AYARLAR", "🔐 ADMIN & EINSTELLUNGEN")
    val enterPassword = L8("Yönetici şifresini girin", "Admin-Passwort eingeben")
    val password = L8("Şifre", "Passwort")
    val login = L8("GİRİŞ YAP", "ANMELDEN")
    val wrongPassword = L8("❌ Hatalı şifre! Varsayılan: 1001", "❌ Falsches Passwort! Standard: 1001")
    val logout = L8("Kilitle / Çıkış", "Sperren / Abmelden")
    val changePass = L8("🔑 Yönetici Şifresini Değiştir", "🔑 Admin-Passwort ändern")
    val currentPass = L8("Mevcut şifre", "Aktuelles Passwort")
    val newPass = L8("Yeni şifre (min. 4 hane)", "Neues Passwort (min. 4 Zeichen)")
    val newPass2 = L8("Yeni şifre (tekrar)", "Neues Passwort (wiederholen)")
    val save = L8("KAYDET", "SPEICHERN")
    val saved = L8("✓ Kaydedildi", "✓ Gespeichert")
    val passMismatch = L8("❌ Yeni şifreler eşleşmiyor veya çok kısa.", "❌ Passwörter stimmen nicht überein oder zu kurz.")
    val updateCenter = L8("🔄 Manuel & Otomatik Güncelleme Merkezi", "🔄 Manuelles & automatisches Update-Center")
    val checkUpdate = L8("Güncellemeyi Kontrol Et", "Auf Update prüfen")
    val downloadInstall = L8("İndir ve Kur", "Herunterladen & installieren")
    val updateOnStart = L8("Açılışta otomatik kontrol et ve bildir", "Beim Start automatisch prüfen und melden")
    val updToDate = L8("✓ En son sürüm kullanılıyor.", "✓ Neueste Version installiert.")
    val updFound = L8("Yeni sürüm mevcut: v%s", "Neue Version verfügbar: v%s")
    val updError = L8("Güncelleme kontrol hatası: ", "Update-Prüffehler: ")
    val connSettings = L8("📡 Bağlantı & ELM327 Zamanlama", "📡 Verbindung & ELM327-Timing")
    val bufferDelay = L8("ECU tampon gecikmesi (ms)", "ECU-Pufferverzögerung (ms)")
    val protocolSel = L8("Protokol seçimi", "Protokollauswahl")
    val udsPerms = L8("🧹 Gelişmiş Servis & UDS Reset Yetkileri", "🧹 Erweiterte Service- & UDS-Reset-Rechte")
    val oilResetPerm = L8("Yağ sıfırlama izni", "Ölwechsel-Reset erlauben")
    val battRegPerm = L8("Akü tanıtma (BMS) izni", "Batterieregistrierung (BMS) erlauben")
    val dpfRegenPerm = L8("Statik DPF rejenerasyonu izni", "Statische DPF-Regeneration erlauben")
    val adminOnly = L8("Bu işlemler yalnızca yönetici şifresiyle açılır.", "Diese Funktionen nur mit Admin-Passwort.")
    val version = L8("Sürüm", "Version")

    // ---- DTC ----
    val dtcActive = L8("Aktif Arızalar (Mode 03)", "Aktive Fehler (Mode 03)")
    val dtcPending = L8("Bekleyen Arızalar (Mode 07)", "Pendente Fehler (Mode 07)")
    val dtcPermanent = L8("Kalıcı Arızalar (Mode 0A)", "Permanente Fehler (Mode 0A)")
    val dtcErase = L8("🗑️ Arıza Kodlarını Sil (MIL Söndür / Mode 04)", "🗑️ Fehlercodes löschen (MIL aus / Mode 04)")
    val dtcDetail = L8("Arıza Detayı", "Fehlerdetails")
    val offlineDesc = L8("Çevrimdışı veritabanı açıklaması", "Offline-Datenbankbeschreibung")
    val possibleCauses = L8("Olası sebepler", "Mögliche Ursachen")
    val relatedFuse = L8("İlgili sigorta", "Zugehörige Sicherung")
    val searchWeb = L8("🌐 İnternette Teknik Açıklama & Çözüm Ara", "🌐 Technische Erklärung & Lösung im Internet suchen")
    val searchYoutube = L8("▶️ YouTube Tamir & Sensör Videosu Bul", "▶️ YouTube Reparatur- & Sensorvideos finden")
    val fetchOnline = L8("📋 Canlı Çevrimiçi DTC Açıklamasını Getir", "📋 Live-Online-DTC-Beschreibung abrufen")
    val onlineFetching = L8("İnternetten açıklama getiriliyor…", "Beschreibung wird online abgerufen…")
    val onlineFail = L8("İnternet bağlantısı yok veya kaynak yanıt vermedi. Çevrimdışı veri gösteriliyor.",
        "Keine Internetverbindung oder Quelle antwortet nicht. Offline-Daten werden angezeigt.")
    val onlineResult = L8("Çevrimiçi genişletilmiş açıklama", "Erweiterte Online-Beschreibung")
    val eraseWarningTitle = L8("⚠️ GÜVENLİK UYARISI", "⚠️ SICHERHEITSWARNUNG")
    val engineRunning = L8("⚠️ UYARI: Motor çalışırken arıza kodlarını silmek tehlikelidir! Kontağı kapatıp sadece motor stop halinde (Kontak Açık) silin.",
        "⚠️ WARNUNG: Fehlercodes bei laufendem Motor zu löschen ist gefährlich! Zündung aus, nur bei stehendem Motor (Zündung an) löschen.")
    val criticalDtc = L8("⚠️ TEHLİKE UYARISI: Bu arıza kodu mekanik bir sorunu gösterir. Kök neden çözülmeden kodu silmek DPF tıkanmasına veya ciddi motor hasarına yol açabilir! Yine de silmek istediğinize emin misiniz?",
        "⚠️ GEFAHR: Dieser Fehlercode deutet auf ein mechanisches Problem hin. Löschen ohne Ursachenbehebung kann DPF-Verstopfung oder schweren Motorschaden verursachen! Trotzdem löschen?")
    val cancel = L8("İptal", "Abbrechen")
    val confirmErase = L8("Evet, Sorumluluğu Alıyorum ve Sil", "Ja, Verantwortung übernehmen und löschen")
    val eraseDone = L8("✓ Mode 04 gönderildi — DTC'ler silindi, MIL söndürüldü.", "✓ Mode 04 gesendet — DTC gelöscht, MIL aus.")
    val eraseSent = L8("Mode 04 (DTC Sil) gönderildi → PCM yanıtı bekleniyor…", "Mode 04 gesendet → warte auf PCM…")
    val tapForDetail = L8("Detay, sebepler ve internet araştırması için koda dokunun.", "Für Details, Ursachen und Internetsuche auf den Code tippen.")
    val noDtc = L8("✓ Arıza kaydı yok — sistem temiz.", "✓ Keine Fehler gespeichert — System sauber.")

    // ---- Kokpit ----
    val keepScreen = L8("Ekran açık", "Bildschirm an")
    val soundOn = L8("🔊 Sesli uyarı açık", "🔊 Akustische Warnung an")
    val soundOff = L8("🔇 Sesli uyarı kapalı", "🔇 Akustische Warnung aus")
    val alertBattery = L8("DİKKAT: Akü voltajı/SOC kritik!", "ACHTUNG: Batteriespannung/SOC kritisch!")
    val alertFault = L8("DİKKAT: Aktif arıza kodu var!", "ACHTUNG: Aktiver Fehlercode!")
    val alertTemp = L8("DİKKAT: Motor sıcaklığı yüksek!", "ACHTUNG: Motortemperatur hoch!")
    val alertBrake = L8("DİKKAT: Fren/ABS sistemi arızalı!", "ACHTUNG: Bremsen/ABS gestört!")
    val alertPressure = L8("DİKKAT: Yağ basıncı düşük!", "ACHTUNG: Öldruck niedrig!")
    val alertFuel = L8("DİKKAT: Yakıt/menzil düşük!", "ACHTUNG: Kraftstoff/Reichweite niedrig!")
    val alertGeneral = L8("DİKKAT: Genel sağlık skoru düşük!", "ACHTUNG: Gesamtgesundheit niedrig!")

    // ---- Ek modüller ----
    val purchaseCheck = L8("🔍 Satın Alma Öncesi Araç Kontrolü", "🔍 Fahrzeugcheck vor dem Kauf")
    val nightHud = L8("🌙 Gece HUD Ön Cam Yansıtma Modu", "🌙 Nacht-HUD Windschutzscheiben-Modus")
    val serviceBook = L8("📒 Akıllı Bakım & Servis Defteri", "📒 Intelligentes Service- & Wartungsbuch")
    val adapterTest = L8("📶 Adaptör Kalite & Gecikme Testi", "📶 Adapter-Qualität & Latenztest")
    val reportExport = L8("📄 PDF/HTML Teşhis Raporu Dışa Aktar", "📄 PDF/HTML-Diagnosebericht exportieren")
    val onBack = L8("Geri", "Zurück")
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
