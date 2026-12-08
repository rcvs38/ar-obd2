# -*- coding: utf-8 -*-
"""
generate_vehicle_database.py — AR-OBD2 araç veritabanı üreteci.

`vehicle_data_*.py` dosyalarındaki marka/model/nesil/motor tanımlarını
tek tek JSON kayıtlarına açar. Çıktı hem Windows hem Android tarafından
aynı şekilde kullanılır:

    assets/ar_obd2_vehicles_master.json
    android/app/src/main/assets/ar_obd2_vehicles_master.json

Mevcut referans araç (Mazda CX-5 2.2D) ve dtc_extended kütüphanesi korunur.
"""

from __future__ import annotations

import json
import os
import re
import sys
import unicodedata

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)

import vehicle_data_a as A  # noqa: E402
import vehicle_data_b as B  # noqa: E402
import vehicle_data_c as C  # noqa: E402
import vehicle_data_d as D  # noqa: E402
import vehicle_data_e as En  # noqa: E402
import vehicle_data_f as F  # noqa: E402

GROUPS = A.GROUPS + B.GROUPS + C.GROUPS + D.GROUPS + En.GROUPS + F.GROUPS

# Referans araçlar — aynen korunur (özellik kaybı olmasın)
REFERENCE_IDS = {"mazda_cx5_22d", "universal_obd2"}

FUEL_TR = {"Benzin": "Benzin", "Dizel": "Dizel", "Hibrit": "Hibrit",
           "Elektrik": "Elektrik", "LPG": "LPG"}
FUEL_DE = {"Benzin": "Benzin", "Dizel": "Diesel", "Hibrit": "Hybrid",
           "Elektrik": "Elektro", "LPG": "LPG"}


def slug(text: str) -> str:
    text = unicodedata.normalize("NFKD", text).encode("ascii", "ignore").decode("ascii")
    text = re.sub(r"[^a-zA-Z0-9]+", "_", text).strip("_").lower()
    return text or "x"


def protocol_for(y0: int, fuel: str) -> tuple[str, list[str]]:
    if fuel == "Elektrik":
        return ("ISO 15765-4 CAN (EV, 11 bit, 500 kbaud)",
                ["ISO 15765-4 CAN", "ISO 14230-4 KWP", "ISO 9141-2"])
    if y0 >= 2008:
        return ("ISO 15765-4 CAN (11 bit, 500 kbaud)",
                ["ISO 15765-4 CAN", "ISO 14230-4 KWP", "ISO 9141-2", "SAE J1850"])
    if y0 >= 2004:
        return ("ISO 15765-4 CAN / ISO 14230-4 KWP (AUTO)",
                ["ISO 15765-4 CAN", "ISO 14230-4 KWP", "ISO 9141-2"])
    return ("ISO 9141-2 / ISO 14230-4 KWP2000 (AUTO)",
            ["ISO 9141-2", "ISO 14230-4 KWP", "ISO 15765-4 CAN"])


def battery_for(fuel: str, hp: int) -> str:
    if fuel == "Elektrik":
        return "Yüksek voltaj Li-ion (400V/800V) + 12V yardımcı akü"
    if fuel == "Hibrit":
        return "12V AGM + yüksek voltaj Li-ion batarya"
    if hp >= 250:
        return "12V 80-95Ah AGM (D31, 800A EN)"
    if hp >= 150:
        return "12V 70-80Ah AGM/EFB"
    return "12V 55-65Ah standart"


def fuse_for(fuel: str, hp: int) -> dict:
    if fuel == "Elektrik":
        return {"engine": 32, "cabin": 18, "battery": "F1-F3 (HV ayrı)"}
    if hp >= 250:
        return {"engine": 54, "cabin": 24, "battery": "F1-F6"}
    if hp >= 150:
        return {"engine": 46, "cabin": 22, "battery": "F1-F5"}
    return {"engine": 38, "cabin": 18, "battery": "F1-F4"}


def build_entry(brand: str, wmi: str, model: dict, engine: dict, idx: int) -> dict:
    name = model["name"]
    chassis = model["chassis"]
    y0, y1 = model["y0"], model["y1"]
    hp = int(engine["hp"])
    kw = int(round(hp / 1.35962))
    fuel = engine["fuel"]
    tank = float(engine.get("tank", 0))
    year = f"{y0}" if y0 == y1 else f"{y0}-{y1}"
    model_label = name if chassis.lower() in name.lower() else f"{name} ({chassis})"
    proto, protos = protocol_for(y0, fuel)
    hsn = model.get("hsn") or "—"

    notes_tr = (f"{brand} {name} · kasa {chassis} · {year} · {FUEL_TR.get(fuel, fuel)} "
                f"{hp} HP. Desteklenen OBD2 protokolleri: {', '.join(protos)}. "
                f"Sigorta şeması: motor {fuse_for(fuel, hp)['engine']}, "
                f"kabin {fuse_for(fuel, hp)['cabin']}.")
    notes_de = (f"{brand} {name} · Karosserie {chassis} · {year} · {FUEL_DE.get(fuel, fuel)} "
                f"{hp} PS. Unterstützte OBD2-Protokolle: {', '.join(protos)}. "
                f"Sicherungen: Motorraum {fuse_for(fuel, hp)['engine']}, "
                f"Innenraum {fuse_for(fuel, hp)['cabin']}.")

    return {
        "id": f"{slug(brand)}_{slug(name)}_{slug(chassis)}_{slug(engine['name'])}_{y0}_{y1}_{idx}",
        "brand": brand,
        "model": model_label,
        "generation": name,
        "chassis": chassis,
        "body": model.get("body", ""),
        "year": year,
        "year_start": y0,
        "year_end": y1,
        "hsn_tsn": hsn,
        "wmi": wmi,
        "engine": engine["name"],
        "fuel": FUEL_TR.get(fuel, fuel),
        "tank_l": tank,
        "power_kw": kw,
        "power_hp": hp,
        "protocol": proto,
        "protocols": protos,
        "battery": battery_for(fuel, hp),
        "fuse_layout": fuse_for(fuel, hp),
        "notes_tr": notes_tr,
        "notes_de": notes_de,
    }


def main() -> None:
    src = os.path.join(ROOT, "assets", "ar_obd2_vehicles_master.json")
    existing = {}
    dtc_extended = {}
    if os.path.exists(src):
        with open(src, encoding="utf-8") as f:
            old = json.load(f)
        existing = {v["id"]: v for v in old.get("vehicles", []) if v.get("id") in REFERENCE_IDS}
        dtc_extended = old.get("dtc_extended", {})

    vehicles = []
    # Referansları en başa koy (Mazda CX-5 2.2D ve Evrensel OBD2)
    for rid in ("mazda_cx5_22d", "universal_obd2"):
        if rid in existing:
            vehicles.append(existing[rid])

    brands = []
    seen_ids = set(v["id"] for v in vehicles)
    for brand, wmi, models in GROUPS:
        if brand not in brands:
            brands.append(brand)
        for model in models:
            for i, engine in enumerate(model["engines"]):
                entry = build_entry(brand, wmi, model, engine, i)
                if entry["id"] in seen_ids:
                    continue
                seen_ids.add(entry["id"])
                vehicles.append(entry)

    # Referans Mazda'yı marka sırasında en başa al
    ordered_brands = ["Mazda"] + [b for b in brands if b != "Mazda"]
    ordered_brands.append("Evrensel OBD2")

    out = {
        "schema": "ar-obd2-vehicle-catalog/2.0",
        "version": "2026.1",
        "note": ("2000-2026 Avrupa ve Türkiye piyasası kapsamlı araç kataloğu. "
                 "Marka -> model/nesil -> kasa -> yıl -> motor -> yakıt -> OBD2 protokolü. "
                 "Android ve Windows aynı dosyayı kullanır."),
        "generated_by": "tools/generate_vehicle_database.py",
        "brand_count": len([b for b in ordered_brands if b != "Evrensel OBD2"]),
        "model_count": len({(v.get("brand"), v.get("generation") or v.get("model")) for v in vehicles}),
        "vehicle_count": len(vehicles),
        "brands": ordered_brands,
        "vehicles": vehicles,
        "dtc_extended": dtc_extended,
    }

    text = json.dumps(out, ensure_ascii=False, indent=2)
    targets = [
        os.path.join(ROOT, "assets", "ar_obd2_vehicles_master.json"),
        os.path.join(ROOT, "android", "app", "src", "main", "assets", "ar_obd2_vehicles_master.json"),
    ]
    for t in targets:
        os.makedirs(os.path.dirname(t), exist_ok=True)
        with open(t, "w", encoding="utf-8", newline="\n") as f:
            f.write(text)
        print(f"yazildi: {t}  ({len(text)/1024:.1f} KB)")

    print(f"marka={out['brand_count']} model={out['model_count']} arac={out['vehicle_count']}")


if __name__ == "__main__":
    main()
