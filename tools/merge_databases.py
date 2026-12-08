#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AR-OBD2 Veritabanı Birleştirici
================================
Açık kaynak otomotiv veritabanlarını birleştirir:
1. vehicle-makes-models: 30K+ motor kaydı
2. obdex: 9533 DTC + 132 PID
3. dtc-codes: Markaya özel üretici kodları
4. obd-trouble-codes: Standart P/B/C/U kodları

Mevcut ar_obd2_vehicles_master.json korunur ve genişletilir.
"""
import json
import yaml
import os
import re
from collections import defaultdict, Counter
from pathlib import Path

# Yollar
ROOT = Path(__file__).parent.parent
TEMP = ROOT / "temp_data"
ASSETS = ROOT / "assets"
EXISTING_VEHICLES = ASSETS / "ar_obd2_vehicles_master.json"
OUTPUT_VEHICLES = ASSETS / "ar_obd2_vehicles_master_v2.5.json"

# Avrupa ve Türkiye'de yaygın markalar (öncelik sırasıyla)
PRIORITY_BRANDS = [
    "Mazda", "Volkswagen", "Audi", "Skoda", "Seat", "Cupra", "Porsche",
    "BMW", "MINI", "Mercedes-Benz", "Smart", "Opel", "Ford", "Renault",
    "Dacia", "Peugeot", "Citroën", "DS", "Fiat", "Alfa Romeo", "Lancia",
    "Toyota", "Lexus", "Honda", "Nissan", "Infiniti", "Subaru", "Suzuki",
    "Mitsubishi", "Hyundai", "Kia", "Volvo", "Polestar", "Tesla", "BYD",
    "MG", "Chery", "Togg", "SsangYong", "Land Rover", "Jaguar", "Jeep",
    "Dodge", "Chrysler", "Cadillac", "Chevrolet", "Lada", "Saab", "Rover",
    "Alpine", "Maserati", "Ferrari", "Lamborghini", "Bentley"
]

# OBD2 protokol eşlemeleri (yıl bazlı)
def guess_protocol(year_start, fuel_type):
    """Yıl ve yakıt tipine göre OBD2 protokolü tahmin et."""
    if year_start >= 2008:
        return "ISO 15765-4 CAN (11/29 bit, 500 kbaud)"
    elif year_start >= 2004:
        return "ISO 15765-4 CAN / ISO 14230-4 KWP2000 (AUTO)"
    elif year_start >= 2000:
        return "ISO 14230-4 KWP / ISO 9141-2 (AUTO)"
    else:
        return "ISO 9141-2 / ISO 14230-4 KWP2000 (AUTO)"

def load_existing_vehicles():
    """Mevcut araç veritabanını yükle."""
    if not EXISTING_VEHICLES.exists():
        return {"vehicles": [], "brands": [], "dtc_extended": {}}
    with open(EXISTING_VEHICLES, encoding="utf-8") as f:
        return json.load(f)

def load_obdex_dtc():
    """obdex'ten DTC kodlarını yükle (9533 detaylı kod)."""
    dtc_map = {}
    generic_file = TEMP / "obdex" / "generic.min.json"
    
    if not generic_file.exists():
        print("⚠️  obdex/generic.min.json bulunamadı, atlanıyor...")
        return dtc_map
    
    print("📥 obdex DTC veritabanı yükleniyor...")
    with open(generic_file, encoding="utf-8") as f:
        codes = json.load(f)
    
    for c in codes:
        code = c.get("code")
        if not code:
            continue
        
        title = c.get("title", {})
        desc = c.get("description", {})
        causes = c.get("common_causes", [])
        
        dtc_map[code] = {
            "tr": title.get("en", code),  # İngilizce → Türkçeye çeviri sonra yapılabilir
            "de": title.get("de", code),
            "causes_tr": [cc.get("label", {}).get("en", "") for cc in causes[:4]],
            "causes_de": [cc.get("label", {}).get("de", "") for cc in causes[:4]]
        }
    
    print(f"✅ {len(dtc_map)} DTC kodu yüklendi (obdex)")
    return dtc_map

def load_manufacturer_dtc():
    """Markaya özel DTC kodlarını yükle (BMW, VW, Ford vb.)."""
    mfr_dtc = {}
    dtc_dir = TEMP / "dtc-codes"
    
    if not dtc_dir.exists():
        print("⚠️  dtc-codes klasörü bulunamadı, atlanıyor...")
        return mfr_dtc
    
    print("📥 Markaya özel DTC kodları yükleniyor...")
    for file in dtc_dir.glob("*.json"):
        brand = file.stem
        with open(file, encoding="utf-8") as f:
            data = json.load(f)
        
        for code, desc in data.items():
            # 00001 → P00001 formatında olabilir, standart koda çevir
            if code.isdigit():
                code = f"P{code}"
            if code not in mfr_dtc:
                mfr_dtc[code] = {}
            mfr_dtc[code][brand] = desc
    
    print(f"✅ {len(mfr_dtc)} üretici özel DTC kodu yüklendi")
    return mfr_dtc

def load_vehicle_data():
    """vehicle-makes-models'ten araç verilerini yükle (2000-2026)."""
    all_file = TEMP / "vehicle-makes-models" / "data" / "json" / "all.json"
    
    if not all_file.exists():
        print("⚠️  vehicle-makes-models/all.json bulunamadı, atlanıyor...")
        return []
    
    print("📥 vehicle-makes-models yükleniyor (30K+ motor)...")
    with open(all_file, encoding="utf-8") as f:
        data = json.load(f)
    
    vehicles = []
    seen_ids = set()
    
    for group in data:
        for make in group.get("makes", []):
            brand = make["name"]
            
            # Sadece öncelikli markalar
            if brand not in PRIORITY_BRANDS:
                continue
            
            for model in make.get("models", []):
                model_name = model["name"]
                
                for gen in model.get("generations", []):
                    gen_name = gen.get("name", model_name)
                    year_start = gen.get("yearStart") or model.get("yearStart") or 2000
                    year_end = gen.get("yearEnd") or model.get("yearEnd") or 2026
                    
                    # 2000-2026 filtresi
                    if year_end < 2000 or year_start > 2026:
                        continue
                    
                    body = gen.get("bodyType") or ""
                    
                    for engine in gen.get("engines", []):
                        label = engine.get("label", "")
                        fuel = engine.get("fuelType", "Gasoline")
                        power_hp = engine.get("powerHp") or 0
                        power_kw = int(power_hp * 0.7355) if power_hp else 0
                        displacement = engine.get("displacementCc") or 0
                        tank_l = 50.0  # Varsayılan
                        
                        # Unique ID oluştur
                        vid = f"{brand.lower().replace(' ', '_').replace('-', '_')}_" \
                              f"{model_name.lower().replace(' ', '_').replace('-', '_')}_" \
                              f"{year_start}_{year_end}_{power_hp}"
                        vid = re.sub(r'[^a-z0-9_]', '', vid)[:80]
                        
                        if vid in seen_ids:
                            continue
                        seen_ids.add(vid)
                        
                        # Türkçe yakıt tipi
                        fuel_tr = {
                            "Gasoline": "Benzin", "Diesel": "Dizel", "Electric": "Elektrik",
                            "Hybrid": "Hibrit", "Plug-in Hybrid": "Plug-in Hibrit",
                            "Mild Hybrid": "Hafif Hibrit", "Natural Gas": "CNG"
                        }.get(fuel, fuel)
                        
                        protocol = guess_protocol(year_start, fuel)
                        
                        vehicle = {
                            "id": vid,
                            "brand": brand,
                            "model": model_name,
                            "generation": gen_name,
                            "chassis": "",
                            "body": body,
                            "year": f"{year_start}-{year_end}",
                            "year_start": year_start,
                            "year_end": year_end,
                            "hsn_tsn": "—",
                            "wmi": "",
                            "engine": label[:50],
                            "fuel": fuel_tr,
                            "tank_l": tank_l,
                            "power_kw": power_kw,
                            "power_hp": power_hp,
                            "protocol": protocol,
                            "protocols": [protocol.split(" (")[0]],
                            "battery": "12V 60-70Ah standart",
                            "fuse_layout": {"engine": 0, "cabin": 0, "battery": "—"},
                            "notes_tr": f"{brand} {model_name} · {year_start}-{year_end} · {fuel_tr} {power_hp} HP. "
                                        f"Desteklenen OBD2 protokolleri: {protocol}.",
                            "notes_de": f"{brand} {model_name} · {year_start}-{year_end} · {fuel_tr} {power_hp} PS. "
                                        f"Unterstützte OBD2-Protokolle: {protocol}."
                        }
                        vehicles.append(vehicle)
    
    print(f"✅ {len(vehicles)} yeni araç kaydı hazırlandı (2000-2026, {len(PRIORITY_BRANDS)} marka)")
    return vehicles

def merge_vehicles(existing, new_data):
    """Mevcut ve yeni araç verilerini birleştir (tekrarları temizle)."""
    print("🔄 Araç verileri birleştiriliyor...")
    
    existing_ids = {v["id"] for v in existing["vehicles"]}
    merged = list(existing["vehicles"])
    
    # Yeni kayıtları ekle (ID tekrarı yoksa)
    added = 0
    for v in new_data:
        if v["id"] not in existing_ids:
            merged.append(v)
            added += 1
    
    print(f"✅ {added} yeni araç eklendi (mevcut: {len(existing_ids)}, toplam: {len(merged)})")
    
    # Marka listesini güncelle
    brands = []
    for b in PRIORITY_BRANDS:
        if any(v["brand"] == b for v in merged):
            brands.append(b)
    
    return merged, brands

def merge_dtc(existing, obdex_dtc, mfr_dtc):
    """DTC veritabanlarını birleştir."""
    print("🔄 DTC kodları birleştiriliyor...")
    
    merged = dict(existing.get("dtc_extended", {}))
    
    # obdex kodlarını ekle
    for code, data in obdex_dtc.items():
        if code not in merged:
            merged[code] = data
    
    # Üretici özel kodları ekle (sadece description, causes yok)
    for code, brands in mfr_dtc.items():
        if code not in merged:
            desc = list(brands.values())[0][:200]
            merged[code] = {
                "tr": desc,
                "de": desc,
                "causes_tr": [],
                "causes_de": []
            }
    
    print(f"✅ {len(merged)} DTC kodu toplam (obdex: {len(obdex_dtc)}, üretici: {len(mfr_dtc)})")
    return merged

def main():
    print("=" * 70)
    print("AR-OBD2 Veritabanı Birleştirme — v2.5.0")
    print("=" * 70)
    
    # 1. Mevcut veritabanını yükle
    print("\n📂 Mevcut veritabanı yükleniyor...")
    existing = load_existing_vehicles()
    print(f"   Mevcut: {len(existing['vehicles'])} araç, {len(existing.get('dtc_extended', {}))} DTC")
    
    # 2. Dış kaynakları yükle
    obdex_dtc = load_obdex_dtc()
    mfr_dtc = load_manufacturer_dtc()
    new_vehicles = load_vehicle_data()
    
    # 3. Birleştir
    merged_vehicles, merged_brands = merge_vehicles(existing, new_vehicles)
    merged_dtc = merge_dtc(existing, obdex_dtc, mfr_dtc)
    
    # 4. Yeni JSON oluştur
    output = {
        "schema": "ar-obd2-vehicle-catalog/2.5",
        "version": "2026.12",
        "note": "2000-2026 Avrupa ve Türkiye piyasası kapsamlı araç kataloğu + 9533 DTC açıklaması. "
                "obdex (CC0), vehicle-makes-models (ODbL), dtc-codes (açık kaynak) birleştirildi.",
        "generated_by": "tools/merge_databases.py",
        "brand_count": len(merged_brands),
        "model_count": len({v["model"] for v in merged_vehicles}),
        "vehicle_count": len(merged_vehicles),
        "brands": merged_brands,
        "vehicles": merged_vehicles,
        "dtc_extended": merged_dtc
    }
    
    # 5. Kaydet
    print(f"\n💾 Kaydediliyor: {OUTPUT_VEHICLES}")
    with open(OUTPUT_VEHICLES, "w", encoding="utf-8") as f:
        json.dump(output, f, ensure_ascii=False, indent=2)
    
    # 6. Android senkronize et
    android_assets = ROOT / "android" / "app" / "src" / "main" / "assets"
    android_file = android_assets / "ar_obd2_vehicles_master.json"
    
    print(f"📱 Android senkronize ediliyor: {android_file}")
    with open(android_file, "w", encoding="utf-8") as f:
        json.dump(output, f, ensure_ascii=False, indent=2)
    
    # Özet
    print("\n" + "=" * 70)
    print("✅ TAMAMLANDI")
    print("=" * 70)
    print(f"📊 Toplam Araç: {len(merged_vehicles)}")
    print(f"📊 Toplam Marka: {len(merged_brands)}")
    print(f"📊 Toplam Model: {output['model_count']}")
    print(f"📊 Toplam DTC: {len(merged_dtc)}")
    print(f"📂 Çıktı: {OUTPUT_VEHICLES}")
    print(f"📂 Android: {android_file}")
    print("=" * 70)

if __name__ == "__main__":
    main()
