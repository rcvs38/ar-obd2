# AR-OBD2 Değişiklik Günlüğü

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
