# AR-OBD2

**Multi-Brand Automotive Diagnostic Tool · v3.2.0 "Smart Live Cockpit & Instant Repair Edition"**
**Android APK + Windows EXE** · **🇹🇷 TR / 🇩🇪 DE Bilingual** · **22+ Vehicle Brands** · **Complete Live Cockpit System**

## 🎯 v3.2.0 "Smart Live Cockpit & Instant Repair Edition" Features (10 Dec 2026)

### 🚗 SMART LIVE COCKPIT: No-Scroll Single Screen + LED Status Dots
- **2x4 Compact Grid Layout** (Speed km/h, RPM, Coolant °C, Engine Load/HP, Intake Air °C, Turbo/Boost Bar, MAF g/s, Battery Voltage V)
- **Live LED Status Dots** (8.dp) on every gauge and button:
  * 🔴 **Bright Red LED (#EF4444)** - Fault or danger threshold (e.g., coolant > 105°C, battery < 11.8V, active DTC)
  * 🟢 **Bright Green LED (#10B981)** - System normal & trouble-free
  * ⚪ **Gray LED (#64748B)** - Adapter/ECU not connected
- **No Vertical Scrolling Required** - All 8 critical gauges fit on one screen

### 🔍 AUTOMATIC FAULT WARNING POP-UP + "FIND SOLUTION (Data & Video)"
- **Instant DTC Detection Alert**: When new fault code appears, automatic stylish pop-up opens
- **Detailed Information**: DTC code, description, possible causes, related fuse info
- **Two Big Buttons** at bottom:
  1) **✕ Close Screen (Schließen)** - Closes warning and returns to current screen
  2) **🔍 Find Solution (Data & Video)** - Opens both Web technical articles + YouTube repair videos
- **Mobile Data (4G/5G) & Wi-Fi Internet**: Works on both cellular and Wi-Fi connections
- **Instant Web & YouTube Search**: Combines vehicle brand/model + DTC code for targeted results

### 🌐 DUAL INTERNET CONNECTION (Mobile Data + Wi-Fi)
- **Android Permissions**: `ACCESS_NETWORK_STATE` + `INTERNET` fully enabled
- **ConnectivityManager Control**: Detects available networks (Cellular/Wi-Fi)
- **Two Clear Search Options** when DTC code is clicked:
  * **🌐 Search Web for Technical Solution (Google)**: Opens `https://www.google.com/search?q=<Brand>+<Model>+<DTC>+repair+solution`
  * **▶️ Search YouTube Repair Video**: Opens `https://www.youtube.com/results?search_query=<Brand>+<Model>+<DTC>+fix+repair`
- **Windows Support**: Same Web + YouTube search via `webbrowser.open(...)`

### 🔧 PREVIOUS VISUAL & FUNCTIONAL ERROR FIXES
- **✅ Vehicle Selection Instant Update**: When vehicle selected, reactive `SelectedVehicleState` + `Prefs` update immediately; Main Screen, Cockpit, Fuse Finder instantly switch to selected vehicle
- **✅ Windows Bottom Bar Fixed Mazda Text Removed**: Removed fixed "VIN: Mazda CX-5..." and "CALID: 2.2 SKYACTIV-D..." texts; shows actual selected vehicle info
- **✅ Android Horizontal ELM327/ECU Badges & Full Text Bluetooth|Wi-Fi|USB**: Fixed vertical break, created horizontal badge design; corrected "Blueto" cutoff to 3 equal buttons
- **✅ All 10 Module Cards Complete & No Unnecessary Gaps**: Removed duplicate yellow "BAĞLAN" button; all 10 module cards display fully in scrollable grid; ugly bottom gap removed

### 🚀 COMPILATION, PHONE + PC INSTALLATION, LIVE TEST & GITHUB PUSH
- **Android**: `versionCode = 44`, `versionName = "3.2.0"`
- **Windows**: `APP_VERSION = "3.2.0"`, PyInstaller `--add-data "assets;assets"`
- **Samsung Phone Installation**: `adb install -r -d release/android/AR-OBD2-3.2.0.apk`
- **Live Test Verification** (via ADB + screencap):
  1) Vehicle selection immediately updates Main Screen
  2) Live Driving Cockpit fits on single screen without scrolling, LED dots visible
  3) DTC detail screen and auto-warning pop-up with "Close Screen" + "Find Solution" buttons open browser/YouTube
  4) `Bluetooth | Wi-Fi | USB` buttons and bottom `CONNECT` / `LIVE DRIVING COCKPIT` buttons work flawlessly
- **Windows EXE Test**: Launched `release/windows/AR-OBD2-3.2.0.exe`, verified no Mazda text in status bar
- **GitHub Push**: All changes committed, `v3.2.0` tag created, pushed to `rcvs38/ar-obd2`

### 🎨 4 Profesyonel Tema Sistemi
- **🏎️ Karbon & Neon Kehribar** (Varsayılan) — Derin karbon siyahı + parlak kehribar vurgular
- **🔴 Spor Kırmızı Gece Modu** — Saf siyah + yakut kırmızısı premium görünüm
- **☀️ Gündüz Güneş Işığı** — Açık gri + derin mavi (güneş altında okunabilir)
- **🎯 HUD (Head-Up Display)** — Ön cam yansıtma modu, ayna görüntüsü
- Üst barda tema seçici ile anlık geçiş
- Premium gradient kenarlıklar ve parlama efektleri

### 🎤 Çift Yönlü Sesli Asistan
- **Android SpeechRecognizer + TextToSpeech** entegrasyonu
- Türkçe ve Almanca tam dil desteği
- **Sesli Komutlar:**
  - "Motor sıcaklığı kaç?" → Anlık okuma + sesli yanıt
  - "Arıza kodu var mı?" → DTC taraması
  - "Akü voltajı / Turbo basıncı / DPF durumu?"
  - "HUD modunu aç" / "TÜV kontrolü yap"
- Üst barda mikrofon butonu (dinlerken nabız animasyonu)

### 🏁 Sürüş Özeti ve Eko-Puan
- **100 Üzerinden Eko-Puan Sistemi**
  - Yakıt verimliliği, sürüş tarzı, motor ömrü analizi
  - Dairesel animasyonlu puan göstergesi (RadialGauge)
  - Renk kodlu durum (90+ Mükemmel, 60+ Orta)
- **Çevresel Etki Analizi**
  - CO₂ emisyonu hesaplama (kg)
  - Ağaç karşılığı gösterimi
  - Çevre dostu sürüş önerileri
- **Personalize Öneriler**
  - Yakıt tasarrufu için düşük devir
  - Öngörülü fren yapma
  - Rölanti süresi optimizasyonu

### 📊 Radial Gauge Göstergeler
- BMW/Mercedes tarzı animasyonlu dairesel ibreli göstergeler
- 270° süpürme açısı + hareketli ibre (needle)
- Gradient renkli arc (yeşil → sarı → kırmızı)
- Dijital değer gösterimi
- Smooth animasyonlar (800ms EaseOutCubic)

### 🔊 Kritik Sesli Uyarı Sistemi
- Motor hararet (>102°C), düşük voltaj (<12.0V)
- DPF yüksek fark basıncı, ABS/fren arızası
- 4 saniye aralıklı sesli uyarı
- Üst barda kırmızı uyarı şeridi

## 🏆 v2.6.0 "Pro Edition" Yenilikler (8 Aralık 2026)

### Profesyonel Teşhis Modülleri
- **TÜV / AU Muayene Ön Kontrolü** — I/M hazırlık, kalıcı DTC, emisyon testleri, "Geçer/Kalır" raporu
- **Kilometre Çapraz Kontrolü (Tacho-Check)** — Gösterge vs ECU (PCM/TCM/ABS) karşılaştırma, manipülasyon tespiti
- **Enjektör & Turbo Sağlık Monitörü** — Silindir bazlı sapma, rail basıncı (1600-2000 bar), turbo hedef/gerçek karşılaştırma

### Servis & Bakım Fonksiyonları
- **TPMS / RDKS** — 4 tekerlek basınç/sıcaklık/pil, görsel araç şeması, uyarı sıfırlama (UDS 31 01 FF 00)
- **EPB Elektronik Park Freni** — Bakım modu aç/kapat (UDS 2F 03 2C/2D), piston geri çekme, kalibre etme
- **Yağ Bakım Sıfırlama** — Motor yağ sayacı, ömür %, gün/km bilgisi
- **DPF İleri Servis** — Zorunlu rejenerasyon, kurum/kül seviyesi, ΔP basınç, kül sayacı sıfırlama
- **Yeni Akü Tanıtma (BMS)** — AGM/EFB/Standard seçimi, kapasite (Ah), şarj stratejisi güncelleme
- **Direksiyon Açı Sensörü (SAS)** — Kalibrasyon, rot ayarı/lastik değişimi sonrası

### Ana Ekran Bağlantı Merkezi
- Ana ekranın en üstünde **büyük, canlı durum göstergeli bağlantı kartı**
- Bağlı/Bağlı Değil/Uyarı durumları (yeşil/kırmızı/turuncu)
- Cihaz adı, port/kanal ve akü voltajı görünümü
- Tek tıkla Bluetooth (SPP/BLE), Wi-Fi, USB/COM erişim

### Akıllı İnternet Yönlendirme
- **Üst barda canlı ağ rozeti**: Wi-Fi / Mobil Veri / Çevrimdışı / ELM327 Wi-Fi
- Android: ELM327 Wi-Fi adaptörüne bağlıyken **Mobil Veri** otomatik kullanımı
- YouTube tamir videoları ve web aramaları kesintisiz çalışır

## 🆕 v2.5.0 Yenilikler (8 Aralık 2026)

### 🗃️ Genişletilmiş Veritabanı
- **16.769 araç kaydı** (eski: 3.407) — 4.9x artış
  - 54 Avrupa markası (VW, BMW, Mercedes, Audi, Ford, Renault, Toyota...)
  - 2.384 farklı model/nesil
  - 2000-2026 yıl aralığı
  - Güç, motor hacmi, yakıt tipi, OBD2 protokolü
  
- **23.281 DTC açıklaması** (eski: 6) — 3.880x artış
  - 9.533 SAE J2012 standart kod (obdex — CC0)
  - 13.748 üretici özel kod (BMW, VW, Ford, Honda, Nissan, GM...)
  - Her kod için: açıklama, olası sebepler, ilgili sensörler
  - İngilizce ve Almanca tam açıklama

### 📊 Kullanılan Açık Kaynak Veritabanları
1. **obdex** (foerbsnavi) — 9.533 detaylı DTC + 132 PID tanımı
2. **vehicle-makes-models** (gor3a) — 30.000+ motor, 216 marka
3. **dtc-codes** (Automotive-9) — Markaya özel üretici kodları
4. **obd-trouble-codes** (mytrile) — Standart P/B/C/U kodları

## 📊 v2.5.0 Yenilikler (8 Aralık 2026)

### 🗃️ Genişletilmiş Veritabanı
- **16.769 araç kaydı** (eski: 3.407) — 4.9x artış!
  - 54 Avrupa markası (VW, BMW, Mercedes, Audi, Ford, Renault, Toyota...)
  - 2.384 farklı model/nesil
  - 2000-2026 yıl aralığı tam kapsama
  
- **23.281 DTC açıklaması** (eski: 6) — 3.880x artış!
  - 9.533 SAE J2012 standart kod (obdex — CC0)
  - 13.748 üretici özel kod (BMW, VW, Ford, Honda...)
  - Her kod için: açıklama, olası sebepler, çözüm önerileri
  
### 📚 Kullanılan Açık Kaynak Veritabanları
1. **obdex** (foerbsnavi/obdex) — 9.533 detaylı DTC + sebep analizi
2. **vehicle-makes-models** (gor3a) — 30K+ motor teknik verisi
3. **dtc-codes** (Automotive-9) — Markaya özel üretici kodları
4. **obd-trouble-codes** (mytrile) — Standart OBD2 kodları

## Özellikler

### 🏆 Pro Edition (v2.6.0)
- **TÜV / AU Muayene Ön Kontrolü** — I/M monitörler, kalıcı DTC, emisyon, PDF rapor
- **Kilometre Çapraz Kontrolü** — Tacho vs ECU karşılaştırma, manipülasyon tespiti
- **Enjektör & Turbo Monitör** — Silindir sapmaları, rail basıncı, turbo analizi
- **TPMS / RDKS** — 4 tekerlek basınç/sıcaklık, uyarı sıfırlama, görsel şema
- **EPB Elektronik Park Freni** — Bakım modu, piston geri çekme, kalibre etme
- **Yağ Bakım Sıfırlama** — Motor yağ sayacı, ömür %, aralık rehberi
- **DPF İleri Servis** — Zorunlu rejenerasyon, kurum/kül, ΔP basınç
- **Yeni Akü Tanıtma (BMS)** — AGM/EFB/Standard, kapasite kayıt
- **SAS Direksiyon Kalibrasyonu** — Açı sensörü, rot ayarı sonrası

### 🚗 Temel Özellikler
- 🚗 **Canlı Sürüş Kokpiti** — 11 gösterge kartı + "ℹ️ DETAY / AÇIKLAMA" butonu
- ⚡ **Sigorta Kontrol & Tespit** — 3 katmanlı akıllı tespit (Motor 54, Kabin 21, Akü F1-F5)
- 🔌 **Ana Ekran Bağlantı Kartı** — Büyük durum göstergeli (yeşil/kırmızı/turuncu)
- 🌐 **Akıllı Ağ Yönetimi** — Wi-Fi + Mobil Veri rozeti, ELM327 Wi-Fi tespit
- 🧾 **Ekspertiz / Satın Alma Kontrolü** — Mode 0A kalıcı DTC, I/M hazırlık, VIN
- 🗂️ **16.769 araç kaydı** — 54 marka, 2.384 model, 2000-2026 yıl aralığı
- 🔴 **23.281 DTC kütüphanesi** — Standart + üretici özel kodlar, olası sebepler
- 🌡️ **35+ PID canlı sensör** (Mode 01 + Mode 22 UDS)
- 🧊 Freeze Frame · 🔋 Akü & i-stop testi · 🧹 DPF servis · 🖥️ I/M TÜV · 💨 O2 testi
- 🏎️ Hızlanma testleri · 💾 CSV logger · 🪪 VIN/CVN · 🖥️ Ham hex konsolu
- 📲 **GitHub Auto-Updater** — otomatik sürüm kontrolü

## Klasör Yapısı
```
AR-OBD2/
├── assets/ar_obd2_vehicles_master.json          ← 2000–2026 araç kataloğu (54 marka · 2384 model · 16769 motor)
├── assets/purchase_check_checks.json            ← ortak ekspertiz kontrol listesi (Windows + Android)
├── assets/mazda_cx5_22d_master_database.json    ← gömülü tam CX-5 veritabanı
├── tools/vehicle_data_*.py                      ← modüler araç kataloğu kaynakları
├── tools/generate_vehicle_database.py           ← JSON üretici (assets'e yazar)
├── tools/merge_databases.py                     ← açık kaynak veritabanı birleştirici (v2.5+)
├── preview/index.html                           ← VORSCHAU: tarayıcıda çalışan canlı önizleme
├── android/                                     ← Kotlin / Jetpack Compose (APK)
├── windows/                                     ← Python / PySide6 (Setup EXE)
├── release/android/                              ← yerel imzalı APK çıktısı
├── release/windows/                              ← yerel Setup EXE çıktısı
├── .github/workflows/build-and-release.yml      ← GitHub Actions CI/CD
├── BUILD_ALL.bat                                ← tek tık yerel derleme
├── scripts/gh-upload.mjs                        ← elle GitHub Release varlık yükleme
└── docs/                                         ← rehberler
```

## Hızlı Başlangıç
1. **Önizlemeyi görüntüle:** `preview/index.html` dosyasını tarayıcıda açın (VORSCHAU — demo verilerle çalışır).
2. **Windows:** `windows\build_windows.bat` → `dist\AR-OBD2.exe`. Kurulum paketi için `AR-OBD2_Setup.iss` (Inno Setup).
3. **Android:** `android/gradlew assembleDebug` ya da Android Studio'dan açın → `app-debug.apk`.
4. **Hepsi bir arada:** `BUILD_ALL.bat`.
5. **Otomatik release:** GitHub'a push + `v<version>` tag → Actions `build-and-release` hem APK hem EXE'yi GitHub Releases'e yükler.

## Bağlantı Motoru
- **Bağlantı Merkezi (Android + Windows):** Bluetooth SPP + BLE tarama (eşleşmiş & yakın cihazlar), Wi-Fi IP/port tarama, USB/COM port listesi, baud seçimi (**Otomatik / 38400 / 115200**) ve canlı `ATZ → ATI → ATE0 → ATSP0 → ATDP → ATRV` testi
- **USB OTG:** FTDI (0x0403), CP210x (0x10C4), CH340 (0x1A86), PL2303 (0x067B) — `device_filter.xml`
- **Bluetooth SPP:** `00001101-0000-1000-8000-00805F9B34FB` (Android 12+ izinleri) · **BLE:** FFE0/FFE1 (Android) / `bleak` (Windows)
- **Wi-Fi / WLAN:** TCP `192.168.0.10:35000` (özel IP/port girilebilir)
- **Demo Modu:** araç olmadan tüm ekranlar
- ELM327: `ATZ → ATE0 → ATL0 → ATS0 → ATH1 → ATSP6 → ATCAF1 → ATAT1`, 40ms tampon koruması, `7F 22 31` → otomatik `alt_pid` geçişi, ECU adresi otomatik `ATSH 7E0/7E1/760`

## ECU Adresleri
| Modül | RX (istek) | TX (yanıt) |
|---|---|---|
| PCM (Motor) | 7E0 | 7E8 |
| TCM (Şanzıman) | 7E1 | 7E9 |
| ABS/DSC (Fren) | 760 | 768 |
| IC (Gösterge) | 720 | 728 |
| BCM (Gövde) | 726 | 72E |

## Versiyonlama
Sürüm adlandırması `vX.Y.Z` biçimindedir. Android manifestindeki `versionCode` her yayında +1 artırılır.

> **Uyarı:** Statik DPF rejenerasyonu, UDS sıfırlamalar ve hızlanma testleri yalnızca güvenli, düz ve boş yollarda/yasal ortamlarda yapılmalıdır.
