# AR-OBD2 Veritabanı Kaynakları

## v2.5.0 Açık Kaynak Entegrasyonu

AR-OBD2 v2.5.0, aşağıdaki açık kaynak otomotiv veritabanlarını birleştirerek toplam **16.769 araç** ve **23.281 DTC açıklaması** sunmaktadır.

---

## 🚗 Araç Teknik Verileri

### 1. gor3a/vehicle-makes-models
- **Kaynak:** https://github.com/gor3a/vehicle-makes-models
- **Lisans:** ODbL (Open Database License)
- **İçerik:** 
  - 216 marka
  - 3.640 model
  - 8.102 nesil/kasa
  - 31.520 motor varyantı
  - Güç (HP/kW), hacim (cc), yakıt tipi, üretim yılları

**AR-OBD2'de Kullanımı:**
- 2000-2026 yıl aralığı filtrelendi
- 54 Avrupa ve Türkiye markası seçildi
- Her motor için OBD2 protokolü tahmin edildi
- 13.362 yeni araç kaydı eklendi

---

## 🔴 OBD2 Arıza Kodları (DTC)

### 2. foerbsnavi/obdex
- **Kaynak:** https://github.com/foerbsnavi/obdex
- **Lisans:** CC0-1.0 (veri), MIT (kod)
- **İçerik:**
  - 9.533 SAE J2012 standart DTC (her biri bireysel olarak gözden geçirilmiş)
  - İngilizce ve Almanca tam açıklama
  - Olası sebepler (causes) + olasılık derecesi (high/medium/low)
  - Belirtiler (symptoms)
  - Tamir zorluk derecesi ve maliyet tahmini
  - 30.875 kaynak referansı
  - 132 PID (Mode 01/09) tanımı

**AR-OBD2'de Kullanımı:**
- Tüm 9.533 kod `dtc_extended` alanına eklendi
- DTC detay ekranlarında olası sebepler gösteriliyor
- İngilizce açıklamalar (Türkçe çeviri planlanıyor)

**Örnek Kod (P0420):**
```json
{
  "code": "P0420",
  "title": {
    "en": "Catalyst System Efficiency Below Threshold Bank 1",
    "de": "Katalysatorsystem Wirkungsgrad unter Schwellwert Bank 1"
  },
  "common_causes": [
    {
      "likelihood": "high",
      "label": {
        "en": "Catalyst aged or poisoned (oil consumption, silicone, coolant)",
        "de": "Katalysator gealtert oder vergiftet (Ölverbrauch, Silikon, Kühlmittel)"
      }
    }
  ]
}
```

### 3. Automotive-9/dtc-codes
- **Kaynak:** https://github.com/Automotive-9/dtc-codes
- **Lisans:** Açık kaynak (spesifik lisans belirtilmemiş)
- **İçerik:**
  - 31.272 markaya özel üretici DTC kodu
  - 10 marka: BMW (4.781), Volkswagen (9.137), Ford (3.315), GM (5.325), Honda (367), Mitsubishi (3.998), Nissan (3.409), Chrysler (665), Fiat (246), Alfa Romeo (29)

**AR-OBD2'de Kullanımı:**
- 13.748 kod eklendi
- Standart SAE kodlarında olmayan üretici özel kodlar
- BMW 00001 → P00001 formatına çevrildi

### 4. mytrile/obd-trouble-codes
- **Kaynak:** https://github.com/mytrile/obd-trouble-codes
- **Lisans:** Açık kaynak
- **İçerik:**
  - 3.070 standart P/B/C/U DTC kodu
  - JSON ve CSV formatında

**AR-OBD2'de Kullanımı:**
- obdex ile çakışan kodlar için referans olarak kullanıldı
- Eksik kodlar için yedek açıklama kaynağı

---

## 📊 Birleştirme Süreci

### tools/merge_databases.py

```bash
python tools/merge_databases.py
```

**İşlem Adımları:**
1. Mevcut `ar_obd2_vehicles_master.json` yüklenir (3.407 araç korunur)
2. `vehicle-makes-models/all.json` yüklenir → 2000-2026 filtrelenir → 13.362 yeni araç
3. `obdex/generic.min.json` yüklenir → 9.533 DTC açıklaması
4. `dtc-codes/*.json` yüklenir → 13.748 üretici özel kod
5. Tekrar kontrolü (ID bazlı)
6. `ar_obd2_vehicles_master_v2.5.json` oluşturulur
7. Android `app/src/main/assets/` senkronize edilir

**Çıktı:**
```json
{
  "schema": "ar-obd2-vehicle-catalog/2.5",
  "version": "2026.12",
  "brand_count": 54,
  "model_count": 2384,
  "vehicle_count": 16769,
  "brands": ["Mazda", "Volkswagen", "Audi", ...],
  "vehicles": [...],
  "dtc_extended": {
    "P0420": { "tr": "...", "de": "...", "causes_tr": [...], "causes_de": [...] },
    ...
  }
}
```

---

## 📂 Veri Yapısı

### Araç Kaydı Örneği
```json
{
  "id": "volkswagen_golf_vii_5g_1_5_tsi_2015_2020_150",
  "brand": "Volkswagen",
  "model": "Golf",
  "generation": "Golf VII (5G)",
  "chassis": "5G",
  "body": "Hatchback",
  "year": "2015-2020",
  "year_start": 2015,
  "year_end": 2020,
  "hsn_tsn": "—",
  "engine": "1.5 TSI 6MT FWD (150 HP)",
  "fuel": "Benzin",
  "tank_l": 50.0,
  "power_kw": 110,
  "power_hp": 150,
  "protocol": "ISO 15765-4 CAN (11 bit, 500 kbaud)",
  "protocols": ["ISO 15765-4 CAN"],
  "battery": "12V 60-70Ah standart",
  "fuse_layout": {"engine": 0, "cabin": 0, "battery": "—"},
  "notes_tr": "Volkswagen Golf · 2015-2020 · Benzin 150 HP. Desteklenen OBD2 protokolleri: ISO 15765-4 CAN.",
  "notes_de": "Volkswagen Golf · 2015-2020 · Benzin 150 PS. Unterstützte OBD2-Protokolle: ISO 15765-4 CAN."
}
```

### DTC Kaydı Örneği
```json
"P0299": {
  "tr": "Turbocharger/Supercharger A Underboost Condition",
  "de": "Turbolader/Kompressor A Unterladung",
  "causes_tr": [
    "Leak in the charge air path (hose off or torn, cooler leaking, clamps)",
    "Wastegate faulty (rod off, preload lost, vacuum or solenoid, diaphragm)",
    "Turbo vanes sticking or turbo worn (diesel)",
    "Bypass valve leaking (torn diaphragm) or its control"
  ],
  "causes_de": [
    "Leck im Ladeluftweg (Schlauch abgerutscht oder gerissen, Kühler undicht, Schellen)",
    "Wastegate defekt (Stange ab, Vorspannung weg, Unterdruck oder Magnetventil, Membran)",
    "Laderschaufeln klemmen oder Lader verschlissen (Diesel)",
    "Schubumluftventil undicht (gerissene Membran) oder dessen Ansteuerung"
  ]
}
```

---

## 🔄 Güncelleme Politikası

AR-OBD2 veritabanı:
- **Manuel güncellemeler:** Yeni araç/kod eklendiğinde `tools/merge_databases.py` çalıştırılır
- **Otomatik güncellemeler:** Planlanmamış (veri boyutu nedeniyle)
- **Kaynak güncellemeleri:** 3-6 ayda bir kontrol edilir

### Yerel Güncelleme
```bash
# 1. temp_data klasörü oluştur ve kaynakları çek
git clone --depth 1 https://github.com/gor3a/vehicle-makes-models.git temp_data/vehicle-makes-models
git clone --depth 1 https://github.com/foerbsnavi/obdex.git temp_data/obdex
git clone --depth 1 https://github.com/mytrile/obd-trouble-codes.git temp_data/obd-trouble-codes
git clone --depth 1 https://github.com/Automotive-9/dtc-codes.git temp_data/dtc-codes

# obdex JSON indir (YAML yerine)
curl -o temp_data/obdex/generic.min.json https://foerbsnavi.github.io/OBDex/generic.min.json

# 2. Birleştir
python tools/merge_databases.py

# 3. Temizle
rm -rf temp_data
```

---

## 🙏 Teşekkürler

AR-OBD2 projesi, aşağıdaki açık kaynak katkıcılarına minnettardır:

- **foerbsnavi** (obdex) — En detaylı açık kaynak DTC veritabanı
- **gor3a** — Kapsamlı araç teknik veritabanı
- **Automotive-9** — Üretici özel kodlar
- **mytrile** — Standart OBD2 kod referansı

## 📄 Lisanslar

- **AR-OBD2 kodu:** MIT (açık kaynak)
- **obdex verileri:** CC0-1.0 (kamu malı)
- **vehicle-makes-models:** ODbL (Open Database License)
- **dtc-codes:** Açık kaynak
- **obd-trouble-codes:** Açık kaynak

---

**Son Güncelleme:** 8 Aralık 2026 (v2.5.0)
