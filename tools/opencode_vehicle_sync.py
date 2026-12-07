#!/usr/bin/env python3
"""
AR-OBD2 v2.2.0 — Canlı Araç -> Telefon -> PC Otomatik Veri Öğrenme Köprüsü
OpenCode ile USB/Wi-Fi bağlantısı üzerinden Android telefonundan araç verilerini çeker,
analiz eder ve uygulama veritabanına ekler.
Kullanım: python opencode_vehicle_sync.py [--adb DEVICE_ID] [--wifi IP:PORT] [--pull-path PATH]
"""

import json
import os
import sys
import subprocess
import argparse
from datetime import datetime
from pathlib import Path

# Proje kök dizini
ROOT = Path(__file__).parent.parent.absolute()
ASSETS_DIR = ROOT / "assets"
VEHICLE_DB = ASSETS_DIR / "ar_obd2_vehicles_master.json"
CAPTURE_FILE = "arobd2_live_capture.json"

class VehicleSync:
    def __init__(self, adb_device=None, wifi_addr=None, pull_path=None):
        self.adb_device = adb_device
        self.wifi_addr = wifi_addr
        self.pull_path = pull_path
        self.capture_data = None
        
    def pull_from_android(self):
        """Android telefonundan canlı yakalama dosyasını çeker."""
        print("📱 Android telefondan veri çekiliyor...")
        
        if self.pull_path:
            # Doğrudan dosya yolu verildiyse
            capture_path = Path(self.pull_path)
            if not capture_path.exists():
                print(f"❌ Dosya bulunamadı: {capture_path}")
                return False
        elif self.adb_device:
            # ADB ile çek
            try:
                # Önce dosyanın var olup olmadığını kontrol et
                check_cmd = ["adb"]
                if self.adb_device != "any":
                    check_cmd.extend(["-s", self.adb_device])
                check_cmd.extend(["shell", "ls", f"/sdcard/Download/{CAPTURE_FILE}", "2>/dev/null || echo ''"])
                
                result = subprocess.run(check_cmd, capture_output=True, text=True, encoding="utf-8")
                if not result.stdout.strip():
                    # Alternatif konumları dene
                    alt_locations = [
                        "/storage/emulated/0/Download/",
                        "/storage/emulated/0/",
                        "/data/data/com.arobd2.app/files/",
                    ]
                    for loc in alt_locations:
                        check_cmd = ["adb"]
                        if self.adb_device != "any":
                            check_cmd.extend(["-s", self.adb_device])
                        check_cmd.extend(["shell", "ls", f"{loc}{CAPTURE_FILE}", "2>/dev/null || echo ''"])
                        result = subprocess.run(check_cmd, capture_output=True, text=True, encoding="utf-8")
                        if result.stdout.strip():
                            remote_path = f"{loc}{CAPTURE_FILE}"
                            break
                    else:
                        print("❌ Telefonda canlı yakalama dosyası bulunamadı.")
                        return False
                else:
                    remote_path = f"/sdcard/Download/{CAPTURE_FILE}"
                
                # Dosyayı çek
                local_path = ROOT / "temp_capture.json"
                pull_cmd = ["adb"]
                if self.adb_device != "any":
                    pull_cmd.extend(["-s", self.adb_device])
                pull_cmd.extend(["pull", remote_path, str(local_path)])
                
                print(f"🔄 {remote_path} -> {local_path}")
                subprocess.run(pull_cmd, check=True)
                
                if not local_path.exists():
                    print("❌ ADB pull başarısız.")
                    return False
                    
                capture_path = local_path
                
            except subprocess.CalledProcessError as e:
                print(f"❌ ADB hatası: {e}")
                return False
        elif self.wifi_addr:
            # Wi-Fi üzerinden HTTP ile çek (basit implementasyon)
            import requests
            try:
                url = f"http://{self.wifi_addr}/{CAPTURE_FILE}"
                response = requests.get(url, timeout=10)
                if response.status_code == 200:
                    local_path = ROOT / "temp_capture.json"
                    with open(local_path, "wb") as f:
                        f.write(response.content)
                    capture_path = local_path
                else:
                    print(f"❌ HTTP {response.status_code}: {url}")
                    return False
            except Exception as e:
                print(f"❌ Wi-Fi bağlantı hatası: {e}")
                return False
        else:
            print("❌ Bağlantı yöntemi belirtilmedi (--adb, --wifi veya --pull-path)")
            return False
        
        # Dosyayı oku
        try:
            with open(capture_path, "r", encoding="utf-8") as f:
                self.capture_data = json.load(f)
            print(f"✅ {len(self.capture_data.get('sensors', []))} sensör ile {len(self.capture_data.get('dtcs', []))} DTC okundu.")
            return True
        except Exception as e:
            print(f"❌ JSON okuma hatası: {e}")
            return False
    
    def analyze_vehicle(self):
        """Yakalanan verilerden araç profilini çıkar."""
        if not self.capture_data:
            print("❌ Analiz için veri yok.")
            return None
        
        data = self.capture_data
        vin = data.get("vin", "").strip()
        brand = data.get("brand", "Bilinmeyen").strip()
        model = data.get("model", "Bilinmeyen").strip()
        year = data.get("year", "").strip()
        engine = data.get("engine", "Bilinmeyen").strip()
        
        # VIN'den marka/model çıkar (basit)
        if not brand or brand == "Bilinmeyen":
            if vin.startswith("WV"):
                brand = "Volkswagen"
            elif vin.startswith("WAU"):
                brand = "Audi"
            elif vin.startswith("WBA"):
                brand = "BMW"
            elif vin.startswith("WDB"):
                brand = "Mercedes-Benz"
            elif vin.startswith("JMZ"):
                brand = "Mazda"
            elif vin.startswith("JTD"):
                brand = "Toyota"
            elif vin.startswith("KMH"):
                brand = "Hyundai"
        
        # Motor tipini sensörlerden tahmin et
        fuel_type = "Bilinmeyen"
        if any("rail" in s.lower() for s in data.get("supported_pids", [])):
            fuel_type = "Dizel"
        elif any("lambda" in s.lower() or "o2" in s.lower() for s in data.get("supported_pids", [])):
            fuel_type = "Benzin"
        
        # HSN/TSN tahmini (VIN'den)
        hsn_tsn = f"{vin[:4]}/{vin[4:6]}" if len(vin) >= 6 else "0000/000"
        
        # Desteklenen PID listesi
        supported_pids = data.get("supported_pids", [])
        
        # Aktif arızalar
        dtcs = data.get("dtcs", [])
        active_dtcs = [dtc for dtc in dtcs if dtc.get("status") in ["active", "confirmed"]]
        
        vehicle_profile = {
            "id": f"{brand.lower()}_{model.lower().replace(' ', '_')}_{datetime.now().strftime('%Y%m%d_%H%M')}",
            "brand": brand,
            "model": model,
            "year": year if year else datetime.now().year,
            "hsn_tsn": hsn_tsn,
            "engine": engine if engine != "Bilinmeyen" else f"{data.get('displacement', '')}L {fuel_type}",
            "fuel": fuel_type,
            "protocol": data.get("protocol", "ISO 15765-4 CAN (11 bit, 500 kbaud)"),
            "battery": data.get("battery_info", "12V 70Ah EFB"),
            "detected_pids": supported_pids,
            "dtcs_found": len(active_dtcs),
            "notes_tr": f"Otomatik öğrenme ile {datetime.now().strftime('%d.%m.%Y')} tarihinde eklendi. VIN: {vin}",
            "notes_de": f"Automatisch gelernt am {datetime.now().strftime('%d.%m.%Y')}. VIN: {vin}",
            "capture_time": data.get("timestamp", datetime.now().isoformat()),
            "vin": vin
        }
        
        print(f"🚗 Tespit Edilen Araç: {brand} {model} ({year})")
        print(f"🔧 Motor: {vehicle_profile['engine']}")
        print(f"⚡ Desteklenen PID'ler: {len(supported_pids)} adet")
        print(f"🔴 Aktif Arızalar: {len(active_dtcs)} adet")
        
        return vehicle_profile
    
    def update_vehicle_database(self, profile):
        """Araç profilini master veritabanına ekler."""
        try:
            with open(VEHICLE_DB, "r", encoding="utf-8") as f:
                db = json.load(f)
        except Exception as e:
            print(f"❌ Veritabanı okuma hatası: {e}")
            return False
        
        # Mevcut araçları kontrol et (VIN ile)
        existing_idx = -1
        for i, vehicle in enumerate(db.get("vehicles", [])):
            if vehicle.get("vin") == profile["vin"] and profile["vin"]:
                existing_idx = i
                break
        
        if existing_idx >= 0:
            # Güncelle
            db["vehicles"][existing_idx].update({
                "detected_pids": profile["detected_pids"],
                "notes_tr": f"Güncellendi {datetime.now().strftime('%d.%m.%Y')}. {profile['notes_tr']}",
                "notes_de": f"Aktualisiert am {datetime.now().strftime('%d.%m.%Y')}. {profile['notes_de']}"
            })
            print(f"✅ Mevcut araç güncellendi: {profile['brand']} {profile['model']}")
        else:
            # Yeni ekle
            db["vehicles"].append({
                "id": profile["id"],
                "brand": profile["brand"],
                "model": profile["model"],
                "year": str(profile["year"]),
                "hsn_tsn": profile["hsn_tsn"],
                "engine": profile["engine"],
                "fuel": profile["fuel"],
                "protocol": profile["protocol"],
                "battery": profile["battery"],
                "fuse_layout": {"engine": 0, "cabin": 0, "battery": ""},
                "notes_tr": profile["notes_tr"],
                "notes_de": profile["notes_de"],
                "vin": profile["vin"],
                "learned_date": datetime.now().strftime("%Y-%m-%d"),
                "detected_pids": profile["detected_pids"]
            })
            print(f"✅ Yeni araç eklendi: {profile['brand']} {profile['model']}")
        
        # Veritabanını kaydet
        try:
            with open(VEHICLE_DB, "w", encoding="utf-8") as f:
                json.dump(db, f, ensure_ascii=False, indent=2)
            print(f"💾 Veritabanı güncellendi: {VEHICLE_DB}")
            return True
        except Exception as e:
            print(f"❌ Veritabanı kaydetme hatası: {e}")
            return False
    
    def generate_diagnostic_report(self):
        """Teşhis raporu oluştur."""
        if not self.capture_data:
            return None
        
        data = self.capture_data
        dtcs = data.get("dtcs", [])
        sensors = data.get("sensors", [])
        
        report = {
            "generated_at": datetime.now().isoformat(),
            "vehicle": {
                "vin": data.get("vin", ""),
                "brand": data.get("brand", ""),
                "model": data.get("model", ""),
                "year": data.get("year", ""),
            },
            "diagnostics": {
                "total_dtcs": len(dtcs),
                "active_dtcs": len([d for d in dtcs if d.get("status") in ["active", "confirmed"]]),
                "pending_dtcs": len([d for d in dtcs if d.get("status") == "pending"]),
                "permanent_dtcs": len([d for d in dtcs if d.get("status") == "permanent"]),
                "dtc_list": dtcs,
            },
            "sensor_summary": {
                "total_sensors": len(sensors),
                "out_of_range": len([s for s in sensors if s.get("status") == "out_of_range"]),
                "critical": len([s for s in sensors if s.get("status") == "critical"]),
                "sensor_samples": sensors[:10]  # İlk 10 sensör
            },
            "recommendations": []
        }
        
        # Tavsiyeler
        if report["diagnostics"]["active_dtcs"] > 0:
            report["recommendations"].append({
                "level": "HIGH",
                "tr": f"{report['diagnostics']['active_dtcs']} aktif arıza kodu bulundu. Araç derhal servise götürülmelidir.",
                "de": f"{report['diagnostics']['active_dtcs']} aktive Fehlercodes gefunden. Fahrzeug sollte sofort in die Werkstatt."
            })
        
        if report["sensor_summary"]["out_of_range"] > 3:
            report["recommendations"].append({
                "level": "MEDIUM",
                "tr": f"{report['sensor_summary']['out_of_range']} sensör referans aralığı dışında. Detaylı kontrol önerilir.",
                "de": f"{report['sensor_summary']['out_of_range']} Sensoren außerhalb des Referenzbereichs. Detaillierte Prüfung empfohlen."
            })
        
        if not report["recommendations"]:
            report["recommendations"].append({
                "level": "LOW",
                "tr": "Araç genel durumu iyi görünüyor. Rutin bakım kontrolü yapılabilir.",
                "de": "Fahrzeugzustand scheint insgesamt gut. Routinemäßige Wartungskontrolle möglich."
            })
        
        return report
    
    def print_report(self, report):
        """Raporu konsola yazdır."""
        print("\n" + "="*60)
        print("🔍 TAM TEŞHİS RAPORU")
        print("="*60)
        
        vehicle = report["vehicle"]
        print(f"🚗 Araç: {vehicle['brand']} {vehicle['model']} ({vehicle['year']})")
        print(f"🔢 VIN: {vehicle['vin']}")
        
        diag = report["diagnostics"]
        print(f"\n⚡ ARIZA KODLARI:")
        print(f"   Toplam DTC: {diag['total_dtcs']}")
        print(f"   Aktif: {diag['active_dtcs']} | Bekleyen: {diag['pending_dtcs']} | Kalıcı: {diag['permanent_dtcs']}")
        
        sensors = report["sensor_summary"]
        print(f"\n🌡️ SENSÖR DURUMU:")
        print(f"   Toplam Sensör: {sensors['total_sensors']}")
        print(f"   Referans Dışı: {sensors['out_of_range']} | Kritik: {sensors['critical']}")
        
        print(f"\n💡 TAVSİYELER:")
        for rec in report["recommendations"]:
            print(f"   [{rec['level']}] {rec['tr']}")
        
        print("\n" + "="*60)

def main():
    parser = argparse.ArgumentParser(description="AR-OBD2 Canlı Araç -> PC Veri Öğrenme Köprüsü")
    parser.add_argument("--adb", help="ADB cihaz ID (ör: R3GYB09Z90H veya 'any')")
    parser.add_argument("--wifi", help="Wi-Fi adresi (ör: 192.168.1.100:8080)")
    parser.add_argument("--pull-path", help="Doğrudan dosya yolu")
    parser.add_argument("--no-update", action="store_true", help="Veritabanını güncelleme")
    parser.add_argument("--report-only", action="store_true", help="Sadece rapor oluştur")
    
    args = parser.parse_args()
    
    sync = VehicleSync(adb_device=args.adb, wifi_addr=args.wifi, pull_path=args.pull_path)
    
    if not sync.pull_from_android():
        print("❌ Veri çekme başarısız. Çıkılıyor.")
        return 1
    
    profile = sync.analyze_vehicle()
    if not profile:
        print("❌ Araç analizi başarısız.")
        return 1
    
    if not args.report_only and not args.no_update:
        if sync.update_vehicle_database(profile):
            print("✅ Veritabanı başarıyla güncellendi.")
        else:
            print("⚠️ Veritabanı güncellenemedi.")
    
    report = sync.generate_diagnostic_report()
    if report:
        sync.print_report(report)
    
    print("\n🎉 İşlem tamamlandı!")
    return 0

if __name__ == "__main__":
    sys.exit(main())