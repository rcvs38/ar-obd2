# AR-OBD2

**Mazda CX-5 (KE Facelift, 11.2015) — 2.2 SKYACTIV-D 175 PS AWD (SH-VPTS) · HSN/TSN 7118/AFE**
**v2.4.0**: Çift platformlu (Android APK + Windows Setup EXE) ve çift dilli (🇹🇷 TR / 🇩🇪 DE) otomotiv teşhis ve canlı sürüş kokpiti uygulaması.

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
- 🚗 **Canlı Sürüş Kokpiti** — 11 gösterge kartı + her kartın altında "ℹ️ DETAY / AÇIKLAMA" butonu (BottomSheet/Modal)
- ⚡ **Sigorta (Sicherung) Kontrol & Tespit** — 3 katmanlı akıllı tespit: OBD2/ECU eşleştirme + belirti bulucu + 3 sigorta kutusu haritası (Motor Bölmesi 54, İç Kabin 21, Akü Bloğu F1–F5)
- 🔌 **Bağlantı Merkezi (BT SPP + BLE / Wi-Fi / USB)** — tarama, eşleşmiş & yakın cihaz listesi, IP/port otomatik algılama, COM + baud (38400/115200/Otomatik) ve canlı ATZ/ATI/ATSP0 testi
- 🧾 **Ekspertiz / Satın Alma Öncesi Kontrol** — Mode 0A kalıcı DTC, 01 31 silinme mesafesi, I/M hazırlık, VIN ve akü kontrolü (Windows + Android aynı JSON)
- 🗂️ **2000–2026 araç kataloğu** — 54 marka · 880 model/nesil · 3400+ motor; marka → model → yıl → motor seçimi yerel JSON'dan
- 🌡️ **35+ PID canlı sensör tablosu** (Mode 01 + Mode 22 UDS)
- 🔴 **Arıza Kodları Oku & Sil** (Mode 03/07/04) + DTC kütüphanesi + otomatik sigorta eşleştirme
- 🧊 Freeze Frame (Mode 02) · 🔋 Akü & i-stop detaylı testi · 🧹 DPF & UDS servis sıfırlama · 🖥️ I/M TÜV · 💨 O2 testi · 🏎️ Hızlanma testleri · 💾 CSV logger · 🪪 VIN/CVN · ⚙️ Ayarlar + ham hex konsolu
- 📲 **Dahili GitHub Auto-Updater** — her açılışta yeni sürümü kontrol eder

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
