# AR-OBD2 Değişiklik Günlüğü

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
