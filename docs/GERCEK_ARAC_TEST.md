# 🚗 Gerçek Araçta Sigorta & Sensör Testi — Bağlantı Doğrulama Rehberi

Bu rehber, uygulamayı **gerçek Mazda CX-5'e** bağladığınızda beklenen ilk canlı verileri ve
sensör eşiklerini doğrulamanıza yardımcı olur.

## 1) Hazırlık
- ELM327 adaptörünüzü (USB OTG / BT SPP / Wi-Fi) seçin:
  - **USB:** FTDI (0x0403), CP210x (0x10C4), CH340 (0x1A86), PL2303 (0x067B)
  - **BLUETOOTH:** eşleşmiş SPP cihazı (Android 12+ izinlerini onaylayın)
  - **WIFI:** `192.168.0.10:35000` (veya araç adaptörünüzün IP/portu)
- OBD2 soketi: **direksiyon alt paneli sol taraf** (sürücü diz hizası).
- Kontağı **II (ACC ON, motor kapalı)** pozisyonuna alın.

## 2) İlk bağlantı kontrolü
1. ELM başlatma dizisi: `ATZ → ATE0 → ATL0 → ATS0 → ATH1 → ATSP6 → ATCAF1 → ATAT1`
2. `ATRV` → ~12.5V civarı okumalısınız (ELM gücü ✓).
3. `0100` → `7E8 ... 41 00` yanıtı gelirse **ECU (PCM) bağlı**.
4. ELM yanıt vermiyorsa:
   - OBD2 soketinin gücü için **sigorta #37 (ENG. +B / OBD-II 7.5A)** ve **#54 (ROOM 15A)**.
   - Kontak pozisyonu ve adaptör LED'i.

## 3) Beklenen ilk canlı veriler (kontağın açık, motor kapalı)
| Gösterge | PID | Beklenen Aralık | Not |
|---|---|---|---|
| OBD Voltajı | 01 42 | 11.5–13.5 V | motor kapalı |
| Akü Voltajı (PCM) | 22 4027 | 12.0–12.8 V | kontak açık |
| Akü SOC | 22 4028 | ≥ 60–75 % | i-stop için ≥ 75 gerekir |
| Akü Akımı | 22 4029 | 0 A civarı | motor kapalıyken hafif negatif |
| Akü Sıcaklığı | 22 402A | dış sıcaklık civarı | 5–55°C i-stop aralığı |
| Akü Yaşı | 22 402B | gün cinsinden | örn. 410 gün |
| Motor Devri | 01 0C | 0 veya ~0 | motor kapalı |
| Hız | 01 0D | 0 km/h | |

**Motor çalıştırınca** (2.2 dizel, güvenli şekilde):
| Gösterge | PID | Beklenen Aralık |
|---|---|---|
| Motor Devri | 01 0C | 750–850 rpm (rölanti) |
| Motor Yükü | 01 04 | 20–40 % (rölanti) |
| Soğutma Suyu | 01 05 | 60–105 °C (ılındıktan sonra ~90°C) |
| MAF | 01 10 | 2–8 g/s (rölanti) |
| Yakıt Rayı | 01 23 | 300–1200 bar (rölanti) |
| Yağ Sıcaklığı | 22 1310 | 80–110 °C (sıcak iken) |
| Yağ Basıncı | 22 041D | 80–260 kPa (rölanti) |
| Turbo (MAP) | 22 033E | 95–110 kPa (rölanti) |
| EGT Ön Turbo | 22 0381 | 150–350 °C (rölanti) |
| DPF Fark | 22 037B | 0–10 kPa (temiz filtre) |
| Şanzıman Yağı | 22 1E1C (TCM) | 60–95 °C |
| Fren Basıncı | 760 → 22 2B01 | ~1 bar (serbest), 15–50 bar (pedal basılı) |

## 4) TCM / ABS iletişim kontrolü (7E1 / 760)
- `ATSH 7E1` + `22 1E1C` → yanıt gelirse TCM çevrimiçi.
- `ATSH 760` + `22 2B01` → yanıt gelirse ABS/DSC çevrimiçi.
- **TCM yanıt yok** → şüpheli sigortalar: **#28 (AT 15A)** ve **#31 (AT PUMP 15A)**.
- **ABS yanıt yok** → **#16 (ABS/DSC M 50A)** ve **#45 (ABS/DSC S 30A)**.

## 5) DTC ve sigorta eşleştirme doğrulaması
- `03` → aktif arıza kodları (ör. `P242F`, `P0299`).
- `07` → bekleyen arızalar.
- Otomatik eşleştirme:
  - P0627/P0087 → Motor #46 (FUEL PUMP 15A) + #49
  - P0683/P0380 → Motor #39 (GLOW SIG 5A) + Akü F1 (80A)
  - P0641/P0651 → Motor #25/#26/#27 (ENGINE 15A)
  - P0A8D/P1794 → Motor #10 (DCDC DE 40A) + #20 (30A)
  - P0571 → Motor #32 (STOP 10A)
  - P0299/P2263/P0401 → Motor #26 (ENGINE 2 15A)

## 6) Sigorta sağlamlık testi (3 saniye)
1. İlgili sigortayı kutu kapağından bulun (pens kapağın içindedir).
2. Kontağı kapatın.
3. Sigortanın iki küçük test gözüne multimetre/kontrol kalemiyle voltaj bakın.
4. Her iki bacakta da ~12V → sağlam. Tek bacakta → atmış. Hiç yok → besleme/şase sorunu.

## 7) Loglar
- Ham ELM yanıtlarını **Ayarlar → Ham Hex Konsolu** veya **Konsol** sekmesinden izleyin.
- `7F 22 31` görürseniz uygulama otomatik `alt_pid`'e geçer (veritabanında tanımlıysa).

> ⚠️ Statik DPF rejenerasyonu ve UDS sıfırlamalar yalnızca üretici servis prosedürlerine uygun,
> güvenli ve yasal ortamlarda yapılmalıdır.
