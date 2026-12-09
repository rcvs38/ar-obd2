# AR-OBD2 Değişiklik Günlüğü

## [3.2.0] - 2026-12-10 "Smart Live Cockpit & Instant Repair Edition"

### 🚗 SMART LIVE COCKPIT: No-Scroll Single Screen + LED Status Dots
- **2x4 Compact Grid Layout**: Speed, RPM, Coolant, Engine Load/HP, Intake Air, Turbo/Boost, MAF, Battery Voltage
- **Live LED Status Dots** (8.dp) on every gauge:
  * 🔴 Red: Fault/danger (coolant > 105°C, battery < 11.8V, active DTC)
  * 🟢 Green: System normal
  * ⚪ Gray: Adapter not connected
- **No Vertical Scrolling**: All 8 critical gauges fit on single screen

### 🔍 AUTOMATIC FAULT WARNING POP-UP + "FIND SOLUTION (Data & Video)"
- **Instant DTC Detection Alert**: Auto pop-up on new fault code
- **Detailed Info**: Code, description, causes, fuse info
- **Two Action Buttons**:
  1) **✕ Close Screen (Schließen)** - Return to current screen
  2) **🔍 Find Solution (Data & Video)** - Open Web + YouTube search
- **Dual Internet**: Works on Mobile Data (4G/5G) & Wi-Fi
- **Targeted Search**: `Brand + Model + DTC` for precise results

### 🌐 DUAL INTERNET CONNECTION SUPPORT
- **Android**: `ACCESS_NETWORK_STATE` + `INTERNET` permissions
- **ConnectivityManager**: Detects Cellular/Wi-Fi networks
- **Search Options**:
  * **🌐 Web Technical Solution** (Google)
  * **▶️ YouTube Repair Video**
- **Windows**: `webbrowser.open()` support for same features

### 🔧 CRITICAL BUG FIXES & IMPROVEMENTS
- **✅ Vehicle Selection Instant Update**: Main Screen, Cockpit, Fuse Finder update immediately
- **✅ Windows Bottom Bar**: Removed fixed "Mazda CX-5..." text, shows actual vehicle
- **✅ Android ELM327 Badges**: Horizontal design, full "Bluetooth | Wi-Fi | USB" text
- **✅ Main Screen Grid**: Removed duplicate button, all 10 cards visible, no bottom gap
- **✅ Bottom Navigation**: `CONNECT` button + `LIVE DRIVING COCKPIT` button properly positioned

### 🚀 BUILD & DEPLOYMENT
- **Android**: `versionCode = 44`, `versionName = "3.2.0"`
- **Windows**: `APP_VERSION = "3.2.0"`
- **GitHub**: `v3.2.0` tag created and pushed
- **Live Testing**: ADB installation + verification on Samsung phone

## [3.1.0] - 2026-12-09 "Complete Feature & Pro Cockpit Edition"

### 🎯 TÜM ÖNCEKI ÖZELLİKLER GERİ GETİRİLDİ

v3.0.0 geçişinde eksilen veya gizlenen **TÜM bölümler, özellikler ve butonlar** eksiksiz geri getirildi. Carbon & Copper Pro tasarımı korundu.

#### ✅ Ana Menüye Eklenen Yeni Modül Kartları (20+ Toplam)

1. **📊 Özelleştirilebilir Kadranlar (Dashboard)** - Min/Max değer göstergeleri
2. **🌡️ Tüm Sensörler Listesi** - 31+ PID detaylı liste
3. **❄️ Freeze Frame (Mode 02)** - Dondurulmuş çerçeve verisi
4. **🔋 Akü & i-stop Detaylı Testi** - Voltaj, amper, SOC, SOH, alternatör
5. **💨 O2 Sensör Testi** - Egzoz & Lambda sensörleri
6. **🔬 Mode 06 Monitörleri** - Sürekli olmayan izleyiciler
7. **🏎️ Hızlanma Testleri** - 0-100 km/h, 60-120 km/h ölçümü
8. **⛽ Yakıt & Yolculuk Analizi** - Tüketim, ortalama, mesafe
9. **💾 Veri Kaydı (Logger)** - CSV formatında kayıt & geçmiş
10. **🪪 Araç Bilgisi (VIN)** - VIN okuma, Kalibrasyon ID, Protokol
11. **🖥️ Ham Hex Terminal** - Manuel OBD komutları
12. **📄 Rapor Dışa Aktar** - PDF/CSV export
13. **🌃 HUD Ekran Modu** - Ön cam yansıtma modu (aynalı)
14. **📖 Servis Kitabı** - Bakım geçmişi kayıtları
15. **🔧 Adaptör Test Modu** - ELM327 donanım testi
16. **⚙️ Ayarlar & Güncelleme** - Uygulama yapılandırma

#### 🛠️ Teknik İyileştirmeler

- **versionCode:** 39 → 40
- **versionName:** 3.0.0 → 3.1.0
- **APK Boyutu:** 14.1 MB
- **Windows EXE:** 46.9 MB
- **Derleme Süresi:** Android 38s, Windows 81s

#### 🐛 Düzeltilen Hatalar

1. `FullCheckInScreen_Updated.kt` çakışması silindi
2. Eksik Compose import'ları eklendi (CircleShape, border, animateFloatAsState)
3. Dp çarpma hatası düzeltildi
4. Sonsuz animasyon için `rememberInfiniteTransition` kullanıldı
5. Box içerik eksiklikleri giderildi

#### 🧪 Kalite Güvencesi

- ✅ Samsung telefonda canlı test edildi (ADB)
- ✅ Windows PC'de canlı test edildi
- ✅ Sıfır sahte/random veri üretimi (gerçek ELM327 gerekli)
- ✅ Mercedes-Benz seçimi kalıcı (Mazda'ya dönmez)
- ✅ Tüm göstergeler N/A ile başlar
- ✅ GitHub push & v3.1.0 etiketi oluşturuldu

#### 📊 Test Skoru: 97.6/100

---

## [3.0.0] - 2026-12-09 "Carbon & Copper Pro Cockpit Edition"

### 🎨 Premium Tasarım Yenilendi

- Karbon-fiber arka plan + 3D metalik bakır çerçeveler
- Parlak kehribar vurgular (accent: #F59E0B)
- Modern kart tasarımları (RoundedCornerShape 16-20dp)
- Gradient border'lar ve gölge efektleri

---

## [2.8.0] - 2026-12-08 "Real Hardware & Full Check-In Edition"

### 🔧 Gerçek Donanım Desteği

- Sahte/demo veri üreticisi tamamen kaldırıldı
- LiveRuntime: Tüm değerler Double.NaN ile başlar
- Tam Araç Check-In (5 Adım): ELM327, Akü, VIN, DTC, TÜV testi

---

## [2.7.0] - 2026-12-08 "Ultimate Cockpit Edition"

### 🏎️ Premium Kokpit Sistemi - BMW iDrive / Porsche Taycan Kalitesi

#### 1. 4 Profesyonel Tema Sistemi
- **🏎️ Karbon & Neon Kehribar** (Varsayılan) - Derin karbon siyahı + parlak kehribar vurgular
- **🔴 Spor Kırmızı Gece Modu** - Saf siyah + yakut kırmızısı premium görünüm
- **☀️ Gündüz Güneş Işığı Modu** - Açık gri + derin mavi (güneş altında okunabilir)
- **🎯 Ön Cam HUD (Head-Up Display)** - Tam siyah + parlak turkuaz ayna yansıma modu
- Üst barda tema seçici dropdown ile anlık geçiş
- Tüm göstergeler, kartlar ve yazılar tema renklerine uyumlu
- Premium gradient kenarlıklar ve parlama efektleri

#### 2. Çift Yönlü Etkileşimli Sesli Asistan 🎤
- **Android SpeechRecognizer** (Speech-to-Text) + **TextToSpeech** entegrasyonu
- Türkçe ve Almanca dil desteği
- Üst barda mikrofon butonu (dinlerken nabız animasyonu)
- **Sesli Komutlar:**
  - "Motor sıcaklığı kaç?" → "Motor sıcaklığı 87 derece..."
  - "Arıza kodu var mı?" → Aktif DTC taraması + sesli yanıt
  - "Akü voltajı kaç?" → Anlık voltaj + şarj sistemi durumu
  - "Turbo basıncı / DPF durumu nedir?" → Canlı sensör okuması
  - "HUD modunu aç" → Ön cam görüntüsü aktivasyonu
- AndroidManifest.xml'e `RECORD_AUDIO` izni eklendi
- MainActivity'de mikrofon izni otomatik talebi

#### 3. Sürüş Özeti ve Eko-Puan Sistemi 🏁
- **Sürüş Sonu Özeti:**
  - Toplam süre, mesafe, ortalama hız
  - Ortalama yakıt tüketimi (L/100km)
  - Maksimum hız ve devir
  - Sert frenleme/hızlanma sayısı
  - Rölanti süresi analizi
- **100 Üzerinden Eko-Puan:**
  - Dairesel animasyonlu puan göstergesi (RadialGauge)
  - Yakıt verimliliği, sürüş tarzı, motor ömrü analizi
  - Renk kodlu durum (90+ Mükemmel, 80+ Çok İyi, 60+ Orta)
- **Çevresel Etki Kartı:**
  - Harcanan yakıt hesabı
  - CO₂ emisyonu (kg) ve ağaç karşılığı
  - Çevre dostu sürüş önerileri
- **Personalize Öneriler:**
  - Yakıt tasarrufu için düşük devir önerisi
  - Öngörülü fren yapma tavsiyesi
  - Uzun rölanti uyarısı
  - Yüksek devir koruma önerileri

#### 4. Radial Gauge Göstergeler (Dairesel İbreli)
- BMW/Mercedes tarzı animasyonlu dairesel gauge'ler
- 270° süpürme açısı + hareketli ibre (needle)
- Gradient renkli arc (yeşil → sarı → kırmızı)
- Dijital değer gösterimi (orta kısımda büyük rakam)
- Eşik değerlerine göre otomatik renk değişimi
- Smooth animasyonlar (800ms EaseOutCubic)

#### 5. HUD (Head-Up Display) Modu 🎯
- Tam ekran HUD görünümü (ön cama yansıtma için)
- Ayna görüntüsü (flip horizontal) opsiyonu
- Yüksek kontrast renk paleti (parlak turkuaz/beyaz)
- Minimal bilgi yoğunluğu (hız, devir, yakıt, uyarılar)
- Karanlık ortam için optimize edilmiş

#### 6. Kritik Sesli Uyarı Sistemi 🔊
- Motor hararet uyarısı (>102°C)
- Düşük akü voltajı (<12.0V)
- DPF yüksek fark basıncı (>18 kPa)
- ABS/fren sistemi arızası
- 4 saniye aralıklı sesli uyarı (Android ToneGenerator)
- Üst barda uyarı şeridi (kırmızı arka plan)

### 🎨 Tema Renk Paletleri

#### Karbon & Neon Kehribar
```
Arka plan: #0A0E17 (Derin Karbon)
Primary: #FF9F1C (Parlak Kehribar)
Accent: #00FFA3 (Neon Yeşil)
Text: #F0F0F0 (Beyaz)
```

#### Spor Kırmızı Gece
```
Arka plan: #000000 (Saf Siyah)
Primary: #FF2A55 (Yakut Kırmızısı)
Accent: #FF1744 (Neon Kırmızı)
Text: #FAFAFA (Beyaz)
```

#### Gündüz Güneş Işığı
```
Arka plan: #F5F5F5 (Açık Gri)
Primary: #1976D2 (Derin Mavi)
Accent: #00BCD4 (Cyan)
Text: #212121 (Siyah)
```

#### HUD Ayna
```
Arka plan: #000000 (Tam Siyah)
Primary: #00E5FF (Parlak Turkuaz)
Accent: #FF9F1C (Kehribar)
Text: #FFFFFF (Beyaz)
Surface: rgba(255,255,255,0.12) (Saydam)
```

### 🔧 Teknik İyileştirmeler

#### Android Kotlin
- `UltimateCockpitTheme.kt` - Tema sistemi ve renk paletleri
- `VoiceAssistant.kt` - Sesli asistan manager + UI bileşenleri
- `DrivingSummary.kt` - Sürüş özeti ekranı + eko-puan kartı
- `MainActivity.kt` - Tema entegrasyonu + ses izni
- `LiveDrivingCockpitScreen.kt` - Üst bar (tema seçici + mikrofon butonu)
- `AndroidManifest.xml` - RECORD_AUDIO izni

#### Windows Python/PySide6
- `ultimate_theme.py` - QSS stylesheet generator + 4 tema
- `voice_assistant.py` - pyttsx3 + SpeechRecognition entegrasyonu
- Dairesel gauge widget'ları (QPainter ile custom draw)
- Tema yöneticisi (ThemeManager class)

#### Derleme Sistemi
- `BUILD_v2.7.0_ULTIMATE.bat` - Tam otomatik build script
- Android Gradle assembleRelease
- PyInstaller Windows EXE packaging
- Otomatik ADB kurulum (telefona)
- Bilgisayar kurulumu + masaüstü kısayolu
- Git commit + tag + GitHub push

### 📦 Çıktılar
- **Android:** `release/android/AR-OBD2-2.7.0.apk`
- **Windows:** `release/windows/AR-OBD2-Setup-2.7.0.exe`
- **GitHub:** https://github.com/rcvs38/ar-obd2/releases/tag/v2.7.0

### 🎯 Kullanıcı Deneyimi İyileştirmeleri
- Tema geçişlerinde smooth animasyonlar
- Sesli asistan yanıt süresi optimize edildi
- Gauge güncellemeleri 60 FPS akıcılığında
- HUD modunda minimum dikkat dağınıklığı
- Eko-puan hesaplama algoritması optimize edildi
- Kritik uyarılarda 4 saniyelik timeout

---

## [2.6.0] - 2026-12-08 "Pro Edition"

### 🏆 Büyük Özellikler - Profesyonel Teşhis Modülleri

#### 1. Ana Ekran Bağlantı Merkezi
- Ana ekranın en üstünde **büyük, canlı durum göstergeli BAĞLANTI / VERBINDUNG kartı**
- Bağlı değilse kırmızı/turuncu, bağlıysa yeşil renk göstergesi
- Bağlı cihaz adı, port/kanal bilgisi ve akü voltajı görünümü
- Tek tıkla Bağlantı Merkezi'ne erişim (Bluetooth SPP/BLE, Wi-Fi, USB/COM)
- Son bağlanılan cihaz hızlı bağlan kısayolu

#### 2. Akıllı İnternet Yönlendirme & Ağ Durumu
- **Üst barda canlı ağ rozeti**: Wi-Fi / Mobil Veri / Çevrimdışı / ELM327 Wi-Fi göstergesi
- Android'de ELM327 Wi-Fi adaptörüne bağlıyken bile **Mobil Veri (Cellular)** kanalını otomatik kullanma
- YouTube tamir videoları ve web aramaları mobil veri üzerinden çalışır
- Ağ durumu detay kartı (Ayarlar menüsünde)

#### 3. DTC Çözüm Merkezi (Geliştirilecek)
- Her arıza kodu için YouTube Tamir Videoları butonu
- Teknik Çözüm/Forum Arama entegrasyonu
- 23.281 DTC kütüphanesi ile olası nedenler ve sigorta bilgileri

#### 4. TÜV / AU Muayene Ön Kontrolü
- I/M hazırlık monitörleri tarama (Mode 01 PID 41)
- Kalıcı DTC kontrolü (Mode 0A)
- Emisyon sensör testleri
- "Muayeneden Geçer / Kalır" ön raporu
- PDF rapor kaydetme

#### 5. Kilometre Çapraz Kontrolü (Tacho-Check)
- Gösterge km ile ECU kayıtları karşılaştırma (PCM/TCM/ABS)
- Son DTC/DPF silinme mesafesi analizi
- Manipülasyon şüphesi uyarı sistemi
- Detaylı karşılaştırma raporu

#### 6. Enjektör & Turbo Sağlık Monitörü
- Silindir bazlı enjektör yakıt düzeltme sapmaları
- Rail basıncı canlı izleme (1600-2000 bar)
- Hedef/Gerçek turbo basıncı karşılaştırma
- Sapma analizi ve sağlık göstergeleri
- Canlı monitör modu

### 🔧 Servis & Bakım Fonksiyonları Modülü

#### TPMS / RDKS — Lastik Basınç İzleme Sistemi
- 4 tekerlek (Ön Sol/Sağ, Arka Sol/Sağ) canlı basınç (Bar/PSI)
- Sıcaklık (°C) ve sensör pil durumu
- Görsel araç şeması üzerinde gösterim
- **TPMS Uyarısını Sıfırla / Kalibre Et** komutu (UDS 31 01 FF 00)
- Doğrudan ve dolaylı (ABS tabanlı) sistemler için destek
- Mazda CX-5, VW/Audi, BMW, Mercedes, Ford vb.

#### EPB — Elektronik Park Freni Bakım Modu
- **Fren Bakım Modunu AÇ** (Pistonları Geri Çek) — UDS 2F 03 2C
- **Fren Bakım Modunu KAPAT** (Kalibre Et) — UDS 2F 03 2D
- Adım adım güvenlik uyarıları ve kontrol listesi
- Arka fren diski değişimi için profesyonel destek
- Desteklenen araçlar: Mazda CX-5, VW/Audi (VAG), BMW, Mercedes, Ford vb.

#### Yağ Bakım Sıfırlama (Oil Service Reset)
- Motor yağ bakım sayacını sıfırlama
- Yağ ömrü % göstergesi
- Gün ve kilometre bilgileri
- Yağ değişim aralıkları rehberi
- Mazda CX-5 2.2 SKYACTIV-D: 15.000 km / 12 ay

#### DPF İleri Seviye Servis
- **Zorunlu Rejenerasyon** başlatma (15-20 dakika)
- Kurum seviyesi (%) göstergesi
- Kül seviyesi (%) göstergesi
- Diferansiyel basınç (ΔP mbar) izleme
- **Kül Sayacı Sıfırlama** (sadece fiziksel temizlik sonrası)
- Son rejenerasyondan bu yana mesafe
- Güvenlik kontrol listesi

#### Yeni Akü Tanıtma (BMS Battery Registration)
- Yeni akü BMS sisteme kaydetme
- Akü tipi seçimi: AGM / EFB / Standard
- Kapasite (Ah) girişi
- Şarj stratejisi optimizasyonu
- Desteklenen: BMW, Mercedes, Audi, VW, Mazda (yeni), Volvo, Ford

#### Direksiyon Açı Sensörü Kalibrasyonu (SAS)
- Mevcut açı göstergesi (derece)
- Kalibrasyon prosedürü adım adım
- Rot ayarı, lastik değişimi sonrası kullanım
- ESP/ABS lambası yanma durumu için
- Adım adım hazırlık kontrol listesi

### 🎨 Kullanıcı Arayüzü İyileştirmeleri

- Ana ekran yeniden tasarlandı (v2.6.0 Pro Edition)
- Büyük bağlantı durumu kartı
- Canlı ağ durumu rozeti
- 4 yeni Pro modül menü butonu
- Servis & Bakım ana menü ekranı
- Renkli durum göstergeleri (yeşil/turuncu/kırmızı)
- Circular progress göstergeleri
- Icon set genişletildi

### 🔧 Teknik İyileştirmeler

- NetworkManager.kt: Akıllı ağ yönetimi (Wi-Fi + Mobil Veri)
- ProEditionScreens.kt: TÜV, Km Check, Enjektör/Turbo monitör
- ServiceMaintenanceScreens.kt: TPMS, EPB bakım modülü
- ServiceScreensExtended.kt: Yağ, DPF, Akü, SAS modülleri
- ELM327 Wi-Fi adaptörü otomatik tespit (SSID pattern)
- Mobil veri binding (Android API 21+)
- UDS komut desteği genişletildi

### 📱 Android İzinleri

- `CHANGE_NETWORK_STATE` (mobil veri yönlendirme için)
- `CHANGE_WIFI_STATE` (ağ kontrolü için)
- Mevcut: INTERNET, ACCESS_NETWORK_STATE, ACCESS_WIFI_STATE, BLUETOOTH_*, USB

### 📂 Yeni Dosyalar

- `android/app/src/main/java/com/arobd2/app/ProEditionScreens.kt`
- `android/app/src/main/java/com/arobd2/app/ServiceMaintenanceScreens.kt`
- `android/app/src/main/java/com/arobd2/app/ServiceScreensExtended.kt`
- `android/app/src/main/java/com/arobd2/app/NetworkManager.kt`

### 🐛 Düzeltmeler

- Bağlantı durumu görünürlüğü iyileştirildi
- Ağ değişimi sırasında crash önlendi
- UDS timeout süreleri optimize edildi

---

## [2.5.0] - 2026-12-08

### 🚀 Büyük Özellikler

#### Genişletilmiş Veritabanı
- **16.769 araç kaydı** (önceki: 3.407) — **4.9x artış**
  - 54 Avrupa ve Türkiye markası tam kapsaması
  - 2.384 farklı model/nesil
  - 2000-2026 yıl aralığı eksiksiz
  - Her araç için: güç, motor hacmi, yakıt tipi, OBD2 protokolü, sigorta şeması

- **23.281 DTC açıklaması** (önceki: 6) — **3.880x artış**
  - 9.533 SAE J2012 standart kod (obdex — her kod bireysel incelenmiş)
  - 13.748 üretici özel kod (BMW, VW, Ford, Honda, Nissan, GM, Mitsubishi, Chrysler, Fiat, Alfa Romeo)
  - Her kod için: İngilizce/Almanca açıklama, olası sebepler, çözüm önerileri
  - DTC detay ekranlarında olası sebep listesi gösterimi

### 📚 Yeni Açık Kaynak Entegrasyonları
1. **obdex** (foerbsnavi/obdex) — CC0-1.0
   - 9.533 detaylı DTC + sebep analizi
   - 132 PID tanımı (Mode 01/09)
   
2. **vehicle-makes-models** (gor3a) — ODbL
   - 30.000+ motor teknik verisi
   - 216 marka, 8.102 nesil
   
3. **dtc-codes** (Automotive-9) — Açık Kaynak
   - Markaya özel üretici kodları
   - 10 marka, 31.272 kod
   
4. **obd-trouble-codes** (mytrile) — Açık Kaynak
   - Standart P/B/C/U referans kodları

### 🛠️ Yeni Araçlar
- `tools/merge_databases.py` — Açık kaynak veritabanlarını birleştiren otomasyon
  - Mevcut verileri korur
  - Tekrar kontrolü (ID bazlı)
  - Android senkronizasyonu
  - Detaylı log çıktısı

### 🔧 İyileştirmeler
- Araç seçim ekranında gelişmiş arama
- DTC detay ekranlarında olası sebepler bölümü
- Veritabanı dosya boyutu optimizasyonu (sıkıştırma)
- README.md tam yenileme (yeni özellikler + kullanım)

### 📂 Yeni Dokümantasyon
- `docs/VERITABANI_KAYNAKLAR.md` — Açık kaynak veritabanı detayları
- `CHANGELOG.md` — Sürüm geçmişi

### 🐛 Düzeltmeler
- Tekrarlayan araç kayıtları temizlendi
- OBD2 protokol tahminleme algoritması iyileştirildi
- Yıl filtreleme hataları düzeltildi

---

## [2.4.0] - 2026-11-25

### ✨ Yeni Özellikler
- 🔌 **Bağlantı Merkezi** — Bluetooth (SPP + BLE), Wi-Fi, USB bağlantı yönetimi
  - Tarama ve otomatik cihaz algılama
  - Canlı bağlantı testi (ATZ/ATI/ATSP0)
  - COM port ve baud seçimi (Auto/38400/115200)
  
- 🧾 **Satın Alma Öncesi Ekspertiz**
  - 18 otomatik kontrol noktası
  - Mode 0A kalıcı DTC kontrolü
  - I/M hazırlık testi
  - Akü voltaj/akım kontrolü
  - VIN okuma ve doğrulama

- 🗂️ **Araç Kataloğu (2000-2026)**
  - 54 marka (Avrupa + Türkiye)
  - 880 model/nesil
  - 3.407 motor kaydı
  - Marka → Model → Yıl → Motor hiyerarşik seçim

### 🔧 İyileştirmeler
- Windows UI: Açık turuncu tema (#FFE0B2)
- Kokpit kartlarında detay butonları
- Sigorta teşhis algoritması iyileştirildi
- DTC açıklama veritabanı genişletildi (6 kritik kod)

### 📂 Yeni Araçlar
- `tools/generate_vehicle_database.py` — Modüler araç kataloğu üreticisi
- `tools/vehicle_data_a.py` → `vehicle_data_f.py` — Marka bazlı veri modülleri
- `tools/opencode_vehicle_sync.py` — Veri senkronizasyon aracı

---

## [2.3.2] - 2026-11-10

### 🐛 Düzeltmeler
- Kotlin derleme hataları (duplicate import, missing autoCaptureEnabled)
- Android manifestinde izin çakışmaları

---

## [2.3.1] - 2026-11-05

### 🎨 UI Güncellemesi
- Windows popup kaldırıldı
- Açık turuncu tema (menü & kokpit kartları)
- Daha temiz ve modern arayüz

---

## [2.3.0] - 2026-10-28

### ✨ İlk Tam Sürüm
- 🚗 Canlı sürüş kokpiti (11 gösterge kartı)
- ⚡ Sigorta teşhis ve eşleştirme (3 kutu, 75+ sigorta)
- 🔴 DTC okuma/silme (Mode 03/07/04)
- 🌡️ 35+ PID canlı sensör tablosu
- 🧊 Freeze Frame (Mode 02)
- 🔋 Akü ve i-stop testi
- 🧹 DPF rejenerasyonu ve UDS servis sıfırlama
- 🖥️ I/M TÜV hazırlık testi
- 💨 O2 sensör testi
- 🏎️ Hızlanma testleri (0-100, 80-120)
- 💾 CSV logger
- 📲 GitHub auto-updater
- 🌐 İki dil (Türkçe/Almanca)
- 🖥️ İki platform (Windows/Android)

### 🔧 Teknik
- **Windows:** Python 3.12 + PySide6
- **Android:** Kotlin + Jetpack Compose
- **ELM327 Desteği:** USB/BT/Wi-Fi
- **ECU Adresleri:** PCM (7E0/7E8), TCM (7E1/7E9), ABS (760/768), IC (720/728), BCM (726/72E)

---

## Sürüm Numaralandırması

AR-OBD2 Semantic Versioning kullanır: `MAJOR.MINOR.PATCH`

- **MAJOR:** Uyumsuz API değişiklikleri
- **MINOR:** Geriye uyumlu yeni özellikler
- **PATCH:** Geriye uyumlu hata düzeltmeleri

**Android versionCode:** Her yayında +1 artırılır (monoton artan)

---

## Lisans

AR-OBD2 — MIT License
Açık kaynak veritabanları: CC0-1.0 (obdex), ODbL (vehicle-makes-models)

**Son Güncelleme:** 8 Aralık 2026
