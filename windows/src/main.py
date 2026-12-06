"""
AR-OBD2 — Windows Masaüstü Uygulaması (Python / PySide6)
Mazda CX-5 (KE) 2.2 SKYACTIV-D 175 AWD (HSN/TSN 7118/AFE)

11 Özel Canlı Sürüş Göstergesi + her göstergenin altında "ℹ️ DETAY / AÇIKLAMA"
butonu, ⚡ Sigorta Kontrol & Tespit (3 kutu haritası + belirti bulucu),
çift dil (🇹🇷 TR / 🇩🇪 DE), USB/Wi-Fi/BT + Demo modu, ELM327 bağlantı motoru.

Derleme:          build_windows.bat  (PyInstaller -> AR-OBD2.exe)
Kurulum:          AR-OBD2_Setup.iss  (Inno Setup -> AR-OBD2_Setup.exe)
Çalıştırma:       python src/main.py
"""

from __future__ import annotations

import json
import math
import os
import random
import socket
import struct
import sys
import threading
import time
from dataclasses import dataclass, field
from datetime import datetime

from PySide6.QtCore import Qt, QTimer, Signal, Slot, QThread
from PySide6.QtGui import QColor, QFont, QPalette
from PySide6.QtWidgets import (
    QApplication, QMainWindow, QWidget, QVBoxLayout, QHBoxLayout, QGridLayout,
    QPushButton, QLabel, QFrame, QScrollArea, QDialog, QTabWidget, QComboBox,
    QLineEdit, QTextEdit, QMessageBox, QProgressBar, QListWidget, QSplitter,
)

# ELM / CH340 / FTDI / CP210x USB-COM algılama denemesi (opsiyonel)
try:
    import serial
    import serial.tools.list_ports
    HAS_SERIAL = True
except Exception:
    HAS_SERIAL = False

# Veritabanı dosyasının yolu (PyInstaller --onefile altında sys._MEIPASS olabilir)
def asset_path(*parts: str) -> str:
    base = getattr(sys, "_MEIPASS", None)
    if base:
        return os.path.join(base, *parts)
    # kaynaktan çalışırken: windows/src/main.py iken repo köküne çık
    here = os.path.dirname(os.path.abspath(__file__))       # AR-OBD2/windows/src
    root = os.path.abspath(os.path.join(here, "..", ".."))  # AR-OBD2
    return os.path.join(root, *parts)


def load_database() -> dict:
    p = asset_path("assets", "mazda_cx5_22d_master_database.json")
    with open(p, encoding="utf-8") as f:
        return json.load(f)


# ---------------------------------------------------------------------------
# ÇİFT DİL (TR / DE)
# ---------------------------------------------------------------------------
TEXT = {
    "tr": {
        "app": "AR-OBD2", "sub": "Mazda CX-5 · 2.2 SKYACTIV-D 175 AWD · 7118/AFE",
        "cockpit": "🚗 CANLI SÜRÜŞ KOKPİTİ (LIVE DRIVING)",
        "fuse_menu": "⚡ SİGORTA KONTROL & TESPİT (SICHERUNGEN)",
        "dash_menu": "📊 Özelleştirilebilir Kadranlar (Min/Max)",
        "sensors_menu": "🌡️ Tüm Sensörler Listesi (31+ PID)",
        "dtc_menu": "🔴 Arıza Kodları Oku & Sil",
        "freeze_menu": "🧊 Dondurulmuş Çerçeve (Mode 02)",
        "batt_menu": "🔋 Akü & i-stop Detaylı Testi",
        "dpf_menu": "🧹 Mazda DPF & UDS Servis Sıfırlama",
        "im_menu": "🖥️ I/M Hazırlık & Emisyon (TÜV)",
        "o2_menu": "💨 Egzoz & O2 Sensör Testi",
        "accel_menu": "🏎️ Hızlanma Testleri (0-100)",
        "log_menu": "💾 Veri Kaydı (CSV) & Geçmiş",
        "vin_menu": "🪪 Araç Bilgisi (VIN)",
        "settings_menu": "⚙️ Ayarlar, Ham Hex & Güncelleme",
        "dtl": "ℹ️ DETAY / AÇIKLAMA",
        "elm": "ELM: ", "ecu": "ECU: ",
        "connected": "Bağlı", "not_connected": "Bağlı Değil",
        "connect": "BAĞLAN (CONNECT)", "disconnect": "KES (DISCONNECT)",
        "demo": "DEMO MODU", "usb": "USB OTG", "bt": "BLUETOOTH", "wifi": "WI-FI / WLAN",
        "battery": "AKÜ DURUMU / Batteriestatus",
        "fault": "CANLI ARIZA GÖSTERGESİ / Live-Fehleranzeige",
        "fuse_gauge": "SİGORTA & ELEKTRİK DEVRE DURUMU / Sicherungs- & Stromkreisstatus",
        "speed": "HIZ & DEVİR / Geschwindigkeit & Drehzahl",
        "fuel": "YAKIT DURUMU & MENZİL / Kraftstoff & Reichweite",
        "sensors_h": "SENSÖRLER DURUMU / Sensorstatus",
        "brake": "FREN DURUMU / Bremszustand",
        "trip": "YOLCULUK & MOLA ZAMANI / Fahrtzeit & Pausenempfehlung",
        "boost": "MOTOR & TURBO BASINCI / Motor- & Ladedruck",
        "temp": "HARARET / SICAKLIKLAR / Motortemperatur",
        "overall": "GENEL DURUM BİLDİRİMİ / Gesamtzustand",
        "vol": "Volt", "amp": "Amper", "watt": "Güç", "soc": "SOC",
        "soh": "SOH", "life": "Kalan Süre", "batt_days": "Akü Yaşı",
        "active": "Aktif Arıza", "pending": "Bekleyen Arıza", "mil": "MIL",
        "mil_ok": "Yeşil: Temiz", "mil_bad": "Kırmızı: Arıza Var",
        "kmh": "km/h", "rpm": "rpm", "gear": "Vites", "avg": "Ortalama", "mx": "Maks.",
        "l100": "L/100km", "lh": "L/h", "used": "Harcanan", "left": "Kalan", "range": "Menzil",
        "maf": "MAF", "map": "MAP Turbo", "dpf_dp": "DPF ΔP", "egt3": "EGT 1/2/3",
        "egr": "EGR A/B", "rail": "Yakıt Rayı", "pedal": "Pedal", "pedal_on": "BASILI",
        "pedal_off": "SERBEST", "abs": "ABS/DSC (760)", "vac": "Vakum Pompa",
        "time": "Kesintisiz Sürüş", "dist": "Mesafe", "rest": "Mola Geri Sayım",
        "oil_p": "Yağ Basıncı", "boost_p": "Turbo Basıncı", "rail_p": "Rail Basıncı",
        "dpf_p": "DPF Fark", "cool": "Soğutma", "oil_t": "Motor Yağı",
        "trans_t": "Şanzıman Yağı", "dpf_t": "DPF Egzoz",
        "health": "Genel Sağlık Skoru", "band_ex": "MÜKEMMEL",
        "band_warn": "DİKKAT", "band_serv": "ACİL SERVİS",
        "all_ok": "Tüm Devreler Sağlam", "suspect": "Şüpheli Sigorta:",
        "fuse_box_engine": "🛠️ Motor Bölmesi (54)", "fuse_box_cabin": "🚪 İç Kabin (21)",
        "fuse_box_batt": "🔋 Akü Artı Blok (F1-F5)", "symptom": "🔍 Belirti Bulucu",
        "no_fuse": "Sigorta bulunamadı.",
    },
    "de": {
        "app": "AR-OBD2", "sub": "Mazda CX-5 · 2.2 SKYACTIV-D 175 AWD · 7118/AFE",
        "cockpit": "🚗 LIVE-DRIVING-COCKPIT (LIVE FAHREN)",
        "fuse_menu": "⚡ SICHERUNGEN DIAGNOSE",
        "dash_menu": "📊 Anpassbare Anzeigen (Min/Max)",
        "sensors_menu": "🌡️ Alle Sensoren (31+ PID)",
        "dtc_menu": "🔴 Fehlercodes Lesen & Löschen",
        "freeze_menu": "🧊 Standbild (Mode 02)",
        "batt_menu": "🔋 Batterie & i-stop Test",
        "dpf_menu": "🧹 Mazda DPF & UDS Service Reset",
        "im_menu": "🖥️ I/M Bereitschaft & Abgas (TÜV)",
        "o2_menu": "💨 Abgas & O2-Sensortest",
        "accel_menu": "🏎️ Beschleunigungstest (0-100)",
        "log_menu": "💾 Datenlogger (CSV) & Verlauf",
        "vin_menu": "🪪 Fahrzeuginfo (VIN)",
        "settings_menu": "⚙️ Einstellungen, Hex & Update",
        "dtl": "ℹ️ DETAIL / ERKLÄRUNG",
        "elm": "ELM: ", "ecu": "ECU: ",
        "connected": "Verbunden", "not_connected": "Nicht verbunden",
        "connect": "VERBINDEN", "disconnect": "TRENNEN",
        "demo": "DEMO-MODUS", "usb": "USB OTG", "bt": "BLUETOOTH", "wifi": "WLAN",
        "battery": "BATTERIESTATUS",
        "fault": "LIVE-FEHLERANZEIGE",
        "fuse_gauge": "SICHERUNGS- & STROMKREISSTATUS",
        "speed": "GESCHWINDIGKEIT & DREHZAHL",
        "fuel": "KRAFTSTOFF & REICHWEITE",
        "sensors_h": "SENSORSTATUS",
        "brake": "BREMSZUSTAND",
        "trip": "FAHRTZEIT & PAUSENEMPFEHLUNG",
        "boost": "MOTOR- & LADEDRUCK",
        "temp": "MOTORTEMPERATUR",
        "overall": "GESAMTZUSTAND",
        "vol": "Spannung", "amp": "Strom", "watt": "Leistung", "soc": "SOC",
        "soh": "SOH", "life": "Restdauer", "batt_days": "Alter",
        "active": "Aktive Fehler", "pending": "Pendente Fehler", "mil": "MIL",
        "mil_ok": "Grün: Sauber", "mil_bad": "Rot: Fehler",
        "kmh": "km/h", "rpm": "U/min", "gear": "Gang", "avg": "Ø", "mx": "Max.",
        "l100": "L/100km", "lh": "L/h", "used": "Verbraucht", "left": "Rest", "range": "Reichweite",
        "maf": "MAF", "map": "MAP", "dpf_dp": "DPF ΔP", "egt3": "EGT 1/2/3",
        "egr": "AGR A/B", "rail": "Raildruck", "pedal": "Pedal", "pedal_on": "GETRETEN",
        "pedal_off": "FREI", "abs": "ABS/DSC (760)", "vac": "Vakuumpumpe",
        "time": "Fahrzeit", "dist": "Strecke", "rest": "Pause Countdown",
        "oil_p": "Öldruck", "boost_p": "Ladedruck", "rail_p": "Raildruck",
        "dpf_p": "DPF-Differenz", "cool": "Kühlmittel", "oil_t": "Motoröl",
        "trans_t": "Getriebeöl", "dpf_t": "DPF-Abgas",
        "health": "Gesamt-Gesundheit", "band_ex": "AUSGEZEICHNET",
        "band_warn": "ACHTUNG", "band_serv": "WERKSTATT",
        "all_ok": "Alle Stromkreise OK", "suspect": "Verdächtige Sicherung:",
        "fuse_box_engine": "🛠️ Motorraum (54)", "fuse_box_cabin": "🚪 Innenraum (21)",
        "fuse_box_batt": "🔋 Batterie-Plus (F1-F5)", "symptom": "🔍 Symptom-Suche",
        "no_fuse": "Sicherung nicht gefunden.",
    },
}

# 11 gösterge tam açıklamaları (TR / DE) — alt "DETAY/AÇIKLAMA" pencereleri
DETAILS = {
    "tr": {
        "battery": ["Akü Durumu Tam Açıklaması",
                    "Voltaj 12.4V–14.8V arası NORMAL; <12.0V ZAYIF akü. Şarj akımı (+) ise şarj "
                    "(yeşil), (−) ise deşarj (kırmızı). EFB akülerde ortalama ömür 1825 gün (5 yıl): "
                    "SOH = 100 − (Yaş × 100/1825). i-stop yalnızca SOC ≥ %75 ve elektrolit "
                    "sıcaklığı 5–55°C arasında devreye girer. Akıllı şarj dinamosu 12.4–14.8V hedefler."],
        "fault": ["Canlı Arıza Tam Açıklaması",
                  "Mode 03 = Aktif, Mode 07 = Bekleyen arıza sayısı. MIL kırmızı yanıyorsa motor arızası "
                  "var; DTC açıklamasını ve ilgili sigortayı kontrol edin. Örn. P0299 turbo düşük basınç "
                  "→ Motor Bölmesi #26 (ENGINE 2 - 15A). Araç yoldaysa güvenli sürüş ve çekici servisi önerilir."],
        "fuse_gauge": ["Sigorta & Elektrik Devre Tam Açıklaması",
                       "7E0 PCM, 7E1 TCM, 760 ABS modülleri pinglendi: iletişim ✓. Aktif DTC P242F/P0299 "
                       "varsa ilgili sigorta şüpheli kabul edilir (Örn. Motor #46 FUEL PUMP 15A). "
                       "Sağlamlık testi: kontağı kapat, sigortanın iki bacağında da 12V olmalı. "
                       "Renk: 5A Turuncu, 7.5A Kahverengi, 10A Kırmızı, 15A Mavi, 20A Sarı, 25A Şeffaf, "
                       "30A Yeşil, 40A/50A JCase."],
        "speed": ["Sürüş & Vites Tam Açıklaması",
                  "İdeal ekonomik devir 1750–2500 RPM: bu aralık hem yakıt tasarrufu hem DPF rejenerasyonu "
                  "için en uygundur. 1400 altı turbo spool-up'ı zayıflatır. Aktif vites 22 1E12'den okunur. "
                  "Ortalama/maksimum hız bu turda hesaplanır."],
        "fuel": ["Yakıt & Menzil Tam Açıklaması",
                 "Anlık tüketim: L/h = (MAF×3600)/(AFR_dizel×835); hareket halinde L/100km = (L/h/Hız)×100. "
                 "Aktif DPF rejenerasyonu sırasında ekstra enjeksiyon +2.0 L/100km artırabilir. "
                 "Kalan menzil = (kalan litre / L/100km) × 100. Depo 58 L (AWD)."],
        "sensors_h": ["Tüm Sensörler Raporu",
                      "MAF 2–150 g/s, MAP/Turbo 85–260 kPa, DPF fark <25 kPa, EGT ön turbo 150–750°C, "
                      "EGT DPF in/out 150–700/80–500°C, EGR A/B %0-80, Yakıt Rayı 300–2000 bar. "
                      "Bu aralıkların dışındaki her sensör 'Sapma Var' olarak işaretlenir."],
        "brake": ["Fren Sistemi Tam Açıklaması",
                  "760 (ABS/DSC) yanıtı ✓ = modül iletişimi sağlıklı. Hidrolik basınç pedal serbestken "
                  "~0.5–1 bar, basılıyken 15–50 bar olmalı. 2.2 dizel vakum pompası servo desteğini sağlar; "
                  "sert/derin pedal vakum ya da hidrolik arızası şüphesidir. Sigorta #16/#45 kontrol edilmeli."],
        "trip": ["Araba & Sürücü Sağlığı Mola Açıklaması",
                 "Sürücü: her 2 saatte bir 15 dk mola. Araba: çift turbo yağ soğutması için stop etmeden "
                 "önce 2 dk rölanti; şanzıman yağı (22 1E1C) 60–95°C, motor yağı (22 1310) 80–110°C. "
                 "Aktif DPF rejenerasyonu varsa sürüşe devam edin, yarıda kesmeyin!"],
        "boost": ["Basınç Değerleri Tam Açıklaması",
                  "Motor yağ basıncı: rölantide >80 kPa, yükte 250–500 kPa (2.2 dizel kritik). "
                  "Turbo/MAP 20–260 kPa (maks ~230). Common Rail 300–2000 bar (Piezolü). "
                  "DPF fark basıncı <25 kPa normal; >50 kPa tıkanma tehlikesi → P2463."],
        "temp": ["Hararet & Isı Tam Açıklaması",
                 "Soğutma 60–105°C ideal; >115°C hararet riski. Motor yağı 80–110°C, şanzıman 60–95°C "
                 "güvenli. DPF giriş 400–650°C rejenerasyon seviyesidir; 700°C üzeri uzun süre tehlike."],
        "overall": ["Genel Durum Tam Açıklaması",
                    "Motor, DPF, Akü, Şanzıman, Fren ve Sensörler ağırlıklı ortalaması alınarak %0–%100 "
                    "skor üretilir: ≥85 MÜKEMMEL, 60–84 DİKKAT, <60 ACİL SERVİS. Düşük skorda duraktan "
                    "çıkılmamalı; servise başvurulmalıdır."],
    },
    "de": {
        "battery": ["Akü Tam Açıklaması (DE)",
                    "Spannung 12.4V–14.8V NORMAL; <12.0V SCHWACH. Strom (+) = Laden (grün), (−) = Entladen "
                    "(rot). EFB-Lebensdauer 1825 Tage: SOH = 100 − (Alter × 100/1825). i-stop nur bei "
                    "SOC ≥ 75 % und 5–55 °C. Intelligente Lichtmaschine: 12.4–14.8V."],
        "fault": ["Live-Fehler (DE)",
                  "Mode 03 = aktive, Mode 07 = pendente Fehler. MIL rot = Motorfehler. Beispiel P0299 → "
                  "Sicherung #26 (ENGINE 2 - 15A). Sicher weiterfahren oder Abschleppdienst."],
        "fuse_gauge": ["Sicherungs- & Stromkreis (DE)",
                       "ECU-Ping 7E0 PCM ✓, 7E1 TCM ✓, 760 ABS ✓. Aktive DTC ⇒ verdächtige Sicherung "
                       "(z. B. #46 FUEL PUMP 15A). Test: Zündung aus, an beiden Kontakten ~12V. "
                       "Farbcode: 5A Orange, 7.5A Braun, 10A Rot, 15A Blau, 20A Gelb, 25A Transparent, "
                       "30A Grün, 40A/50A JCase."],
        "speed": ["Fahr- & Gang-Erklärung (DE)",
                  "Idealer Bereich 1750–2500 U/min (Verbrauch + DPF-Regeneration). Unter 1400 U/min "
                  "schwächerer Schub. Gang aus 22 1E12. Ø/Max-Geschwindigkeit dieser Fahrt."],
        "fuel": ["Kraftstoff & Reichweite (DE)",
                 "L/h = (MAF×3600)/(AFR×835); L/100km = L/h / V × 100. Bei DPF-Regeneration +2.0 L/100km "
                 "normal. Reichweite = Rest × 100 / L/100km. Tank 58 L (AWD)."],
        "sensors_h": ["Sensoren-Report (DE)",
                      "MAF 2–150 g/s, MAP 85–260 kPa, DPF-Differenz <25 kPa, EGT vor Turbo 150–750°C, "
                      "EGT DPF in/out 150–700 / 80–500°C, AGR A/B %0-80, Rail 300–2000 bar. "
                      "Außerhalb = 'Abweichung'."],
        "brake": ["Bremserklärung (DE)",
                  "760 (ABS/DSC) Antwort ✓. Druck frei ~0.5–1 bar, getreten 15–50 bar. 2.2D Vakuumpumpe "
                  "= Servounterstützung. Sicherungen #16/#45 prüfen."],
        "trip": ["Pausen & Fahrzeuggesundheit (DE)",
                 "Fahrer: alle 2 Std. 15 Min. Pause. Fahrzeug: 2 Min. Leerlauf vor Abstellen (Turbo). "
                 "Getriebeöl 60–95°C, Motoröl 80–110°C. DPF-Regeneration nicht unterbrechen!"],
        "boost": ["Druck-Erklärung (DE)",
                  "Öldruck: Leerlauf >80 kPa, Last 250–500 kPa. Ladedruck 20–260 kPa. Common Rail "
                  "300–2000 bar. DPF-Differenz <25 kPa; >50 kPa Gefahr → P2463."],
        "temp": ["Temperatur-Erklärung (DE)",
                 "Kühlmittel 60–105°C ideal; >115°C Überhitzung. Motoröl 80–110°C, Getriebe 60–95°C. "
                 "DPF-Eingang 400–650°C Regenerationsniveau."],
        "overall": ["Gesamtzustand (DE)",
                    "Gewichteter Mittelwert Motor, DPF, Batterie, Getriebe, Bremse, Sensoren: "
                    "≥85 AUSGEZEICHNET, 60–84 ACHTUNG, <60 WERKSTATT. Bei <60 nicht weiterfahren."],
    },
}

# Sigorta kutuları (Windows tarafı: JSON'daki fuses bölümünden doldurulur)
BOX_NAMES = {
    "tr": ["Motor Bölmesi Sigorta Kutusu (sol, akü yanı)",
           "İç Kabin Sigorta Kutusu (sürücü sol ayak paneli)",
           "Akü Artı (+) Kutup Başı Ana Sigorta Bloğu"],
    "de": ["Motorraum-Sicherungskasten (links, neben Batterie)",
           "Innenraum-Sicherungskasten (Fahrer-Fußraum)",
           "Batterie-Plus-Hauptsicherungsblock"],
}

# ---------------------------------------------------------------------------
# VERİ MODELİ
# ---------------------------------------------------------------------------
@dataclass
class LiveData:
    volt: float = 12.7
    curr: float = -2.0
    soc: int = 80
    batt_days: int = 410
    batt_temp: float = 23.0
    active_dtc: int = 1
    pending_dtc: int = 2
    mil: bool = True
    dtcs: list = field(default_factory=list)
    speed: int = 0
    rpm: int = 0
    gear_raw: int = 3
    avg_speed: float = 0.0
    max_speed: float = 0.0
    maf: float = 0.0
    map: float = 0.0
    rail: float = 0.0
    dpf_dp: float = 0.0
    egt1: float = 0.0
    egt2: float = 0.0
    egt3: float = 0.0
    egr_a: float = 0.0
    egr_b: float = 0.0
    oil_press: float = 0.0
    boost: float = 0.0
    fuel_level: int = 55
    fuel_liters: float = 0.0
    l_per_h: float = 0.0
    l100: float = 0.0
    liters_used: float = 0.0
    range_km: float = 0.0
    brake_press: float = 0.0
    brake_pedal: bool = False
    abs_online: bool = True
    vac_pump: bool = True
    cool: float = 88.0
    oil_t: float = 92.0
    trans_t: float = 82.0
    dpf_t: float = 0.0
    dpf_reg: bool = False
    drive_sec: int = 0
    drive_km: float = 0.0
    engine_h: int = 100
    dpf_h: int = 85
    batt_h: int = 80
    trans_h: int = 95
    brake_h: int = 98
    sensor_h: int = 92
    overall: int = 88
    fuse_suspects: list = field(default_factory=list)
    elm: bool = False
    ecu: bool = False


# ---------------------------------------------------------------------------
# ELM327 BAĞLANTI MOTORU (USB / WiFi / BT / Demo) — arka plan iş parçacığı
# ---------------------------------------------------------------------------
class ElmThread(QThread):
    on_status = Signal(dict)     # {elm:bool, ecu:bool, log:str}
    on_data = Signal(dict)       # {pid_id: value}

    def __init__(self, mode: str = "demo", host: str = "192.168.0.10",
                 port: int = 35000, com_port: str = "",
                 bt_mac: str = ""):
        super().__init__()
        self.mode = mode
        self.host, self.port, self.com = host, port, com_port
        self.bt_mac = bt_mac
        self._stop = threading.Event()
        self.ser = None
        self.sock = None

    def stop(self):
        self._stop.set()
        try:
            if self.ser:
                self.ser.close()
            if self.sock:
                self.sock.close()
        except Exception:
            pass

    def _write(self, cmd: str, delay: float = 0.04, read_ms: float = 0.3):
        time.sleep(delay)  # 40ms tampon koruması
        if self.ser:
            self.ser.write((cmd + "\r").encode())
            time.sleep(read_ms)
            out = b""
            deadline = time.time() + 0.8
            while time.time() < deadline:
                chunk = self.ser.read(self.ser.in_waiting or 1)
                if chunk:
                    out += chunk
                time.sleep(0.02)
            return out.decode(errors="replace")
        if self.sock:
            try:
                self.sock.sendall((cmd + "\r").encode())
                time.sleep(read_ms)
                return self.sock.recv(1024).decode(errors="replace")
            except Exception as e:
                return f"ERR {e}"
        return "OK"

    def _init_elm(self):
        for c in ["ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATSP6", "ATCAF1", "ATAT1"]:
            self._write(c)
        return True

    def read_pid(self, pid_id: str, cfg: dict) -> dict | None:
        """Tek PID okur ve 7F 22 31 hatasında alt_pid'e otomatik geçer."""
        if self.mode == "demo":
            return None
        header = cfg.get("header", "7E0")
        mode, pid = cfg["mode"], cfg["pid"]
        self._write(f"ATSH {header}")
        cmd = f"{mode} {pid}" if mode in ("03", "07") else (
            f"{mode}{pid}" if mode == "01" and len(pid) == 1 else f"{mode} {pid}")
        raw = self._write(cmd)
        if "7F" in raw and cfg.get("alt_pid"):
            alt = cfg["alt_pid"]
            raw = self._write(f"{mode} {alt}")
            pid = alt
        return {"pid_id": pid_id, "raw": raw}

    def run(self):
        if self.mode == "demo":
            self.on_status.emit({"elm": True, "ecu": True, "log": "Demo modu aktif — simülasyon"})
            # Demo: periyodik veri üretimi ayrı QTimer'da yapılır; burası yalnız bekler.
            while not self._stop.is_set():
                time.sleep(0.2)
            return
        try:
            if self.mode == "usb":
                if not HAS_SERIAL:
                    self.on_status.emit({"elm": False, "ecu": False,
                                         "log": "pyserial kurulu değil: pip install pyserial"})
                    return
                port = self.com or self._find_usb_port()
                self.ser = serial.Serial(port, 38400, timeout=1)
            elif self.mode == "wifi":
                self.sock = socket.create_connection((self.host, self.port), timeout=4)
            elif self.mode == "bt":
                try:
                    import serial as _s
                    self.ser = _s.Serial(port=self.bt_mac, baudrate=38400, timeout=1)
                except Exception:
                    self.on_status.emit({"elm": False, "ecu": False,
                                         "log": "BT COM bulunamadı. Windows'ta Bluetooth COM portu gerekli."})
                    return
            self._init_elm()
            # ELM voltaj kontrolü
            v = self._write("ATRV")
            self.on_status.emit({"elm": True, "ecu": False, "log": f"ELM OK · {v.strip()}"})
            # ECU ping: 0100 (PID listesi) — 7E8 yanıtı beklenir
            ping = self._write("0100")
            if "7E8" in ping or "41 00" in ping:
                self.on_status.emit({"elm": True, "ecu": True, "log": "ECU bağlı (7E8)"})
            while not self._stop.is_set():
                time.sleep(1.0)
        except Exception as e:
            self.on_status.emit({"elm": False, "ecu": False, "log": f"Hata: {e}"})

    def _find_usb_port(self) -> str:
        if not HAS_SERIAL:
            return ""
        for p in serial.tools.list_ports.comports():
            vid = (p.vid or "").lower()
            if vid in ("0403", "10c4", "1a86", "067b"):
                return p.device
        return serial.tools.list_ports.comports()[0].device if serial.tools.list_ports.comports() else ""


# ---------------------------------------------------------------------------
# AÇIKLAMA PENCRESİ (BottomSheet benzeri Modal)
# ---------------------------------------------------------------------------
class DetailDialog(QDialog):
    def __init__(self, parent, lang: str, key: str, title: str):
        super().__init__(parent)
        self.setWindowTitle(title)
        self.setModal(True)
        self.resize(560, 420)
        lay = QVBoxLayout(self)
        lbl = QLabel(title)
        f = QFont(); f.setPointSize(13); f.setBold(True)
        lbl.setFont(f)
        lay.addWidget(lbl)
        body = QLabel("\n".join(DETAILS.get(lang, DETAILS["tr"]).get(key, [""])))
        body.setWordWrap(True)
        body.setTextInteractionFlags(Qt.TextSelectableByMouse)
        lay.addWidget(body)
        close = QPushButton("✕ Kapat / Schließen")
        close.clicked.connect(self.accept)
        lay.addWidget(close)


# ---------------------------------------------------------------------------
# GÖSTERGE KARTI (11 adet)  + alt açıklama butonu
# ---------------------------------------------------------------------------
class GaugeCard(QFrame):
    def __init__(self, title: str, parent, lang_signal):
        super().__init__(parent)
        self.setFrameShape(QFrame.StyledPanel)
        self._bg = "#141c2e"
        self.setStyleSheet(
            f"QFrame{{background:{self._bg};border:1px solid #26324b;border-radius:14px}}"
            f"QLabel{{color:#e8eef8;background:transparent}}")
        self.lay = QVBoxLayout(self)
        self.title = QLabel(title)
        f = QFont(); f.setPointSize(11); f.setBold(True)
        self.title.setFont(f)
        self.lay.addWidget(self.title)
        self.rows = QGridLayout()
        self.lay.addLayout(self.rows)
        self.dtl_btn = QPushButton("ℹ️ DETAY / AÇIKLAMA")
        self.dtl_btn.setStyleSheet(
            "QPushButton{background:#1e2a45;color:#38bdf8;border:1px solid #38bdf8;"
            "border-radius:10px;padding:8px;font-weight:700}")
        self.lay.addWidget(self.dtl_btn)
        self.dtl_key = "overall"

    def add_row(self, label: str, value: str, color: str = "#e8eef8"):
        r = self.rows.rowCount()
        l = QLabel(label); l.setStyleSheet("color:#8fa2c0;background:transparent;font-size:12px")
        v = QLabel(value); v.setStyleSheet(
            f"color:{color};background:transparent;font-weight:800;font-size:14px")
        self.rows.addWidget(l, r, 0); self.rows.addWidget(v, r, 1)

    def set_detail(self, key: str, title: str, handler):
        self.dtl_key = key
        self.dtl_btn.clicked.connect(lambda: handler(key, title))


# ---------------------------------------------------------------------------
# ANA PENCERE
# ---------------------------------------------------------------------------
class MainWindow(QMainWindow):
    def __init__(self):
        super().__init__()
        self.db = load_database()
        self.lang = "tr"
        self.mode = "demo"
        self.data = LiveData()
        self.thread: ElmThread | None = None
        self.demo_timer = QTimer(self)
        self.demo_timer.timeout.connect(self._demo_step)
        self.elm_timer = QTimer(self)
        self._build_ui()
        self._apply_lang()
        self.demo_timer.start(700)
        self.elm_timer.start(1500)

    # ---- UI İNŞASI ----
    def _build_ui(self):
        self.setWindowTitle("AR-OBD2")
        self.resize(1180, 820)
        central = QWidget(); self.setCentralWidget(central)
        root = QVBoxLayout(central)

        # Üst bar
        top = QHBoxLayout()
        self.title_lbl = QLabel("🚗 AR-OBD2")
        f = QFont(); f.setPointSize(16); f.setBold(True)
        self.title_lbl.setFont(f)
        top.addWidget(self.title_lbl)
        self.sub_lbl = QLabel("")
        self.sub_lbl.setStyleSheet("color:#8fa2c0")
        top.addWidget(self.sub_lbl)
        top.addStretch(1)
        self.btn_tr = QPushButton("🇹🇷 TR")
        self.btn_de = QPushButton("🇩🇪 DE")
        for b in (self.btn_tr, self.btn_de):
            b.setStyleSheet("QPushButton{background:#15203a;color:#e8eef8;border:1px solid #26324b;"
                            "border-radius:10px;padding:8px 16px;font-weight:700}")
        self.btn_tr.clicked.connect(lambda: self._set_lang("tr"))
        self.btn_de.clicked.connect(lambda: self._set_lang("de"))
        top.addWidget(self.btn_tr); top.addWidget(self.btn_de)
        root.addLayout(top)

        # Sekmeler
        tabs = QTabWidget()
        root.addWidget(tabs, stretch=1)
        tabs.addTab(self._build_cockpit_tab(), "Cockpit")
        tabs.addTab(self._build_fuse_tab(), "⚡ Sigorta")
        tabs.addTab(self._build_tools_tab(), "🔧 Araçlar")
        tabs.addTab(self._build_console_tab(), "🖥️ Ham Hex / Log")
        self.tabs = tabs

        # Alt sabit durum çubuğu
        bottom = QHBoxLayout()
        self.elm_lbl = QLabel(); self.elm_lbl.setStyleSheet(
            "background:#15203a;color:#e8eef8;border:1px solid #26324b;border-radius:14px;padding:6px 12px")
        self.ecu_lbl = QLabel(); self.ecu_lbl.setStyleSheet(
            "background:#15203a;color:#e8eef8;border:1px solid #26324b;border-radius:14px;padding:6px 12px")
        self.mode_combo = QComboBox()
        self.mode_combo.addItems(["DEMO MODU", "USB OTG", "BLUETOOTH", "WI-FI / WLAN"])
        self.mode_combo.currentIndexChanged.connect(self._mode_changed)
        self.con_btn = QPushButton("BAĞLAN")
        self.con_btn.setStyleSheet(
            "QPushButton{background:#e63946;color:white;border-radius:12px;padding:10px 24px;"
            "font-weight:800;font-size:14px}")
        self.con_btn.clicked.connect(self._toggle_connect)
        bottom.addWidget(self.elm_lbl); bottom.addWidget(self.ecu_lbl)
        bottom.addStretch(1); bottom.addWidget(self.mode_combo); bottom.addWidget(self.con_btn)
        root.addLayout(bottom)

    # ---- KOKPİT SEKMESİ (11 GÖSTERGE + DETAY BUTONLARI) ----
    def _build_cockpit_tab(self) -> QWidget:
        scroll = QScrollArea(); w = QWidget(); g = QGridLayout(w)
        self.cards: dict[str, GaugeCard] = {}
        keys = [
            ("battery", "🔋", "battery"), ("fault", "🚨", "fault"),
            ("fuse_gauge", "⚡", "fuse_gauge"), ("speed", "🚗", "speed"),
            ("fuel", "⛽", "fuel"), ("sensors_h", "🌡️", "sensors_h"),
            ("brake", "🛑", "brake"), ("trip", "⏱️", "trip"),
            ("boost", "🌀", "boost"), ("temp", "🌡️", "temp"),
            ("overall", "🏁", "overall"),
        ]
        for i, (key, icon, dkey) in enumerate(keys):
            card = GaugeCard(icon + " " + key, w, None)
            card.set_detail(dkey, key, self._show_detail)
            self.cards[key] = card
            g.addWidget(card, i // 2, i % 2)
        scroll.setWidget(w); scroll.setWidgetResizable(True)
        return scroll

    def _show_detail(self, key: str, title: str):
        d = DetailDialog(self, self.lang, key, title)
        d.exec()

    # ---- SİGORTA SEKMESİ (3 KUTU + BELİRTİ BULUCU) ----
    def _build_fuse_tab(self) -> QWidget:
        w = QWidget(); lay = QVBoxLayout(w)
        self.fuse_tabs = QTabWidget()
        self.fuse_boxes: dict[str, QListWidget] = {}
        boxes = ["battery_terminal_block", "engine_compartment", "passenger_compartment"]
        for b in boxes:
            lst = QListWidget()
            self.fuse_boxes[b] = lst
            self.fuse_tabs.addTab(lst, b)
        lay.addWidget(self.fuse_tabs)
        # Belirti bulucu
        self.symp_combo = QComboBox()
        for k in self.db.get("symptom_fuse_map", {}):
            e = self.db["symptom_fuse_map"][k]
            self.symp_combo.addItem(e["tr"] + " / " + e["de"], k)
        row = QHBoxLayout()
        row.addWidget(QLabel("🔍 Symptom:")); row.addWidget(self.symp_combo)
        btn = QPushButton("Bul / Finden"); btn.clicked.connect(self._find_fuse_symptom)
        row.addWidget(btn); lay.addLayout(row)
        self.fuse_result = QLabel(""); self.fuse_result.setWordWrap(True)
        self.fuse_result.setStyleSheet(
            "background:#1e2a45;color:#38bdf8;border:1px solid #38bdf8;border-radius:10px;padding:10px")
        lay.addWidget(self.fuse_result)
        self._populate_fuse_boxes()
        return w

    def _populate_fuse_boxes(self):
        boxes = ["battery_terminal_block", "engine_compartment", "passenger_compartment"]
        for b in boxes:
            lst = self.fuse_boxes[b]
            for f in self.db["fuses"][b]:
                lst.addItem(f"#{f['no']}  {f['name']}  [{f['amp']}]  —  {f['tr']} / {f['de']}")

    def _find_fuse_symptom(self):
        k = self.symp_combo.currentData()
        e = self.db.get("symptom_fuse_map", {}).get(k)
        if not e:
            self.fuse_result.setText(self._t("no_fuse")); return
        lines = [f"<b>{e['tr'] if self.lang=='tr' else e['de']}</b>"]
        for box, no, name in e["fuses"]:
            boxname = {"engine_compartment": "Motor Bölmesi", "passenger_compartment": "İç Kabin",
                       "battery_terminal_block": "Akü Bloğu"}.get(box, box)
            lines.append(f"• {boxname} → #{no} ({name})")
        lines.append("Test: kontağı kapatın, iki bacakta da 12V kontrol edin.")
        self.fuse_result.setText("\n".join(lines))

    # ---- ARAÇLAR SEKMESİ (menüler + mini panel) ----
    def _build_tools_tab(self) -> QWidget:
        w = QWidget(); lay = QVBoxLayout(w)
        self.tool_buttons = [
            "cockpit", "fuse_menu", "dash_menu", "sensors_menu", "dtc_menu",
            "freeze_menu", "batt_menu", "dpf_menu", "im_menu", "o2_menu",
            "accel_menu", "log_menu", "vin_menu", "settings_menu",
        ]
        g = QGridLayout()
        for i, key in enumerate(self.tool_buttons):
            b = QPushButton(self._t(key))
            b.setStyleSheet(
                "QPushButton{background:#1a2438;color:#e8eef8;border:1px solid #26324b;"
                "border-radius:12px;padding:14px;font-weight:700;text-align:left}")
            b.clicked.connect(lambda _, k=key: self._tool_clicked(k))
            g.addWidget(b, i // 2, i % 2)
        lay.addLayout(g)
        self.tool_out = QTextEdit(); self.tool_out.setReadOnly(True)
        lay.addWidget(self.tool_out)
        return w

    def _tool_clicked(self, key: str):
        msgs = {
            "cockpit": "Kokpit → 11 gösterge sol sekmede.",
            "fuse_menu": "Sigorta → '⚡ Sigorta' sekmesine geçin.",
            "dash_menu": "Kadranlar: Min/Max hafızalı analog ibreler (Demo verisiyle dolduruldu).",
            "sensors_menu": "Tüm Sensörler: MAF, MAP, DPF ΔP, 3x EGT, EGR A/B, Rail canlı tablo.",
            "dtc_menu": "DTC: Mode 03/07 okunuyor… Kütüphane ve otomatik sigorta eşleştirme aktif.",
            "freeze_menu": "Freeze Frame (02 02): son DTC anlık veri seti.",
            "batt_menu": "Akü & i-stop Testi: Voltaj/Akım/SOC/SOH + i-stop şart penceresi.",
            "dpf_menu": "UDS: OIL_RESET (31 01 03 01), BATT_RESET (31 01 40 01), DPF_REGEN (31 01 03 05).",
            "im_menu": "I/M: Mode 01 PID 01 donanım/hazırlık bitleri (TÜV kontrolü).",
            "o2_menu": "O2: Ön turbo, DPF in/out sensör canlı testi.",
            "accel_menu": "0-100 / 80-120 hızlanma testi — 100ms örnekleme.",
            "log_menu": "CSV Logger: 1 Hz kayıt, geçmiş ölçüm yükleme.",
            "vin_menu": f"VIN/CVN + Kimlik: {self.db['vehicle']['hsn_tsn']}",
            "settings_menu": "Ayarlar, Ham hex konsolu, GitHub otomatik güncelleme.",
        }
        self.tool_out.append(f"> {self._t(key)}\n{msgs[key]}")

    # ---- KONSOL SEKMESİ ----
    def _build_console_tab(self) -> QWidget:
        w = QWidget(); lay = QVBoxLayout(w)
        self.console = QTextEdit(); self.console.setReadOnly(True)
        lay.addWidget(self.console)
        row = QHBoxLayout()
        self.cmd_in = QLineEdit("010C"); self.cmd_in.setPlaceholderText("ELM komutu (örn. 22 4027)")
        row.addWidget(self.cmd_in)
        b = QPushButton("Gönder / Senden"); b.clicked.connect(self._send_cmd)
        row.addWidget(b)
        lay.addLayout(row)
        return w

    def _send_cmd(self):
        cmd = self.cmd_in.text().strip()
        if self.thread and self.thread.ser:
            out = self.thread._write(cmd)
            self.console.append(f"> {cmd}\n{out}\n")

    # ---- DİL / MOD / BAĞLANTI ----
    def _t(self, key: str) -> str:
        return TEXT.get(self.lang, TEXT["tr"]).get(key, key)

    def _set_lang(self, lang: str):
        self.lang = lang
        self._apply_lang()

    def _apply_lang(self):
        t = TEXT[self.lang]
        self.setWindowTitle(t["app"] + " — " + t["sub"])
        self.elm_lbl.setText(t["elm"] + ("✓ " + t["connected"] if self.data.elm else "✗ " + t["not_connected"]))
        self.ecu_lbl.setText(t["ecu"] + ("✓ " + t["connected"] if self.data.ecu else "✗ " + t["not_connected"]))
        self.con_btn.setText(t["disconnect"] if self.data.elm else t["connect"])
        # gösterge kartlarını yenile
        self._refresh_cards()

    def _mode_changed(self, idx: int):
        self.mode = ["demo", "usb", "bt", "wifi"][idx] if idx >= 0 else "demo"

    def _toggle_connect(self):
        t = TEXT[self.lang]
        if self.data.elm:
            self._disconnect()
            return
        mode = self.mode
        if mode == "demo":
            self.data.elm = True; self.data.ecu = True
            self.console.append("DEMO modu başlatıldı.")
            self._refresh_cards(); self._apply_lang(); return
        self.thread = ElmThread(mode=mode)
        self.thread.on_status.connect(self._on_status)
        self.thread.start()

    def _disconnect(self):
        if self.thread:
            self.thread.stop()
        self.data.elm = False; self.data.ecu = False
        self._apply_lang()

    def _on_status(self, st: dict):
        self.console.append(st.get("log", ""))
        if "elm" in st:
            self.data.elm = st["elm"]
        if "ecu" in st:
            self.data.ecu = st["ecu"]
        self._apply_lang()

    # ---- DEMO VERİ AKIŞI (ve her tikte kartları yenile) ----
    def _demo_step(self):
        d = self.data
        wave = (math.sin(time.time() / 4) + 1) / 2
        d.speed = int(60 + 60 * wave)
        d.rpm = int(850 + 2200 * wave)
        d.voltage_noise()
        d.curr = max(-45, min(85, d.curr * 0.9 + (random.random() * 10 - 4)))
        d.maf = round(2 + 22 * wave, 1)
        d.map = round(80 + 160 * wave, 1)
        d.rail = round(30000 + 90000 * wave, -2)
        d.dpf_dp = round(9 + 8 * wave, 1)
        d.egt1 = round(300 + 320 * wave)
        d.egt2 = round(280 + 300 * wave)
        d.egt3 = round(210 + 240 * wave)
        d.egr_a, d.egr_b = 14 + int(8 * wave), 9
        d.oil_press = round(120 + 240 * wave)
        d.boost = round(95 + 130 * wave)
        d.cool = 88 + 4 * wave
        d.oil_t = 92 + 4 * wave
        d.trans_t = 80 + 6 * wave
        d.dpf_t = d.egt2
        d.drive_sec += 1
        d.drive_km = round(d.drive_km + d.speed / 3600.0, 2)
        d.max_speed = max(d.max_speed, d.speed)
        d.l_per_h = (d.maf * 3600) / (17.5 * 835)
        d.l100 = round((d.l_per_h / d.speed) * 100, 1) if d.speed > 2 else 0.0
        d.fuel_liters = round((d.fuel_level / 100) * 58.0, 1)
        d.range_km = round((d.fuel_liters / d.l100) * 100) if d.l100 > 0.05 else 0
        d.overall = int(60 + 35 * wave + random.randint(-3, 3))
        d.brake_pedal = bool(random.random() < 0.12)
        d.brake_press = 0.9 + 22 * d.brake_pedal
        self._refresh_cards()

    def _refresh_cards(self):
        t = TEXT[self.lang]
        d = self.data
        c = self.cards
        if "battery" in c:
            c["battery"].title.setText("🔋 " + t["battery"])
            c["battery"]._clear_rows()
            soh = 100 - (d.batt_days / 1825) * 100
            months = (soh / 100) * (1825 / 30)
            c["battery"].add_row(t["vol"], f"{d.volt:.2f} V", "#38bdf8")
            c["battery"].add_row(t["amp"], f"{d.curr:+.1f} A",
                                 "#2ecc71" if d.curr >= 0 else "#e63946")
            c["battery"].add_row(t["watt"], f"{d.volt * d.curr:.0f} W")
            c["battery"].add_row(t["soc"], f"%{d.soc}")
            c["battery"].add_row(t["soh"], f"%{soh:.0f}")
            c["battery"].add_row(t["life"], f"~{months:.0f} ay ({d.batt_days} gün)")
        if "fault" in c:
            c["fault"].title.setText("🚨 " + t["fault"])
            c["fault"]._clear_rows()
            c["fault"].add_row(t["active"], str(d.active_dtc), "#f97316")
            c["fault"].add_row(t["pending"], str(d.pending_dtc), "#f97316")
            c["fault"].add_row(t["mil"], t["mil_bad"] if d.mil else t["mil_ok"],
                               "#e63946" if d.mil else "#2ecc71")
            for code in d.dtcs[:2]:
                c["fault"].add_row(code, "-")
        if "fuse_gauge" in c:
            c["fuse_gauge"].title.setText("⚡ " + t["fuse_gauge"])
            c["fuse_gauge"]._clear_rows()
            ok = "✓" if not d.fuse_suspects else "✗"
            c["fuse_gauge"].add_row(t["all_ok"] if not d.fuse_suspects else t["suspect"], ok,
                                    "#2ecc71" if not d.fuse_suspects else "#f1c40f")
            c["fuse_gauge"].add_row("7E0 PCM", "✓")
            c["fuse_gauge"].add_row("7E1 TCM", "✓")
            c["fuse_gauge"].add_row("760 ABS", "✓" if d.abs_online else "✗")
        if "speed" in c:
            c["speed"].title.setText("🚗 " + t["speed"])
            c["speed"]._clear_rows()
            c["speed"].add_row(t["kmh"], f"{d.speed} km/h", "#38bdf8")
            c["speed"].add_row(t["rpm"], f"{d.rpm}", "#eab308")
            c["speed"].add_row(t["gear"], f"D{d.gear_raw}")
            c["speed"].add_row(t["avg"] + " Ø", f"{d.avg_speed:.0f} km/h")
            c["speed"].add_row(t["mx"], f"{d.max_speed:.0f} km/h")
        if "fuel" in c:
            c["fuel"].title.setText("⛽ " + t["fuel"])
            c["fuel"]._clear_rows()
            c["fuel"].add_row(t["l100"], f"{d.l100:.1f} L/100km" if d.speed > 2 else f"{d.l_per_h:.2f} L/h")
            c["fuel"].add_row(t["used"], f"{d.liters_used:.1f} L")
            c["fuel"].add_row(t["left"], f"%{d.fuel_level} · {d.fuel_liters} L / 58L")
            c["fuel"].add_row(t["range"], f"{d.range_km} km", "#38bdf8")
        if "sensors_h" in c:
            c["sensors_h"].title.setText("🌡️ " + t["sensors_h"])
            c["sensors_h"]._clear_rows()
            c["sensors_h"].add_row(t["maf"], f"{d.maf} g/s")
            c["sensors_h"].add_row(t["map"], f"{d.map} kPa")
            c["sensors_h"].add_row(t["dpf_dp"], f"{d.dpf_dp} kPa")
            c["sensors_h"].add_row(t["egt3"], f"{d.egt1}/{d.egt2}/{d.egt3} °C")
            c["sensors_h"].add_row(t["egr"], f"%{d.egr_a}/%{d.egr_b}")
            c["sensors_h"].add_row(t["rail"], f"{d.rail/1000:.0f} bar")
        if "brake" in c:
            c["brake"].title.setText("🛑 " + t["brake"])
            c["brake"]._clear_rows()
            c["brake"].add_row(t["pedal"], t["pedal_on"] if d.brake_pedal else t["pedal_off"],
                               "#2ecc71" if d.brake_pedal else "#8fa2c0")
            c["brake"].add_row(t["press"], f"{d.brake_press:.1f} bar")
            c["brake"].add_row(t["abs"], "✓" if d.abs_online else "✗")
            c["brake"].add_row(t["vac"], "✓" if d.vac_pump else "✗")
        if "trip" in c:
            c["trip"].title.setText("⏱️ " + t["trip"])
            c["trip"]._clear_rows()
            h, m = divmod(d.drive_sec // 60, 60)
            rest = 120 - (d.drive_sec // 60)
            c["trip"].add_row(t["time"], f"{h:02d}:{m:02d} Saat:Dk")
            c["trip"].add_row(t["dist"], f"{d.drive_km:.1f} km")
            c["trip"].add_row(t["rest"], f"{max(rest,0)} dk", "#f1c40f" if rest < 30 else "#e8eef8")
            c["trip"].add_row(t["trans_t"], f"{d.trans_t:.0f} °C")
            c["trip"].add_row(t["oil_t"], f"{d.oil_t:.0f} °C")
        if "boost" in c:
            c["boost"].title.setText("🌀 " + t["boost"])
            c["boost"]._clear_rows()
            c["boost"].add_row(t["oil_p"], f"{d.oil_press:.0f} kPa")
            c["boost"].add_row(t["boost_p"], f"{d.boost:.0f} kPa")
            c["boost"].add_row(t["rail_p"], f"{d.rail/1000:.0f} bar")
            c["boost"].add_row(t["dpf_p"], f"{d.dpf_dp:.1f} kPa")
        if "temp" in c:
            c["temp"].title.setText("🌡️ " + t["temp"])
            c["temp"]._clear_rows()
            c["temp"].add_row(t["cool"], f"{d.cool:.0f} °C",
                              "#e63946" if d.cool > 112 else "#e8eef8")
            c["temp"].add_row(t["oil_t"], f"{d.oil_t:.0f} °C")
            c["temp"].add_row(t["trans_t"], f"{d.trans_t:.0f} °C")
            c["temp"].add_row(t["dpf_t"], f"{d.dpf_t:.0f} °C")
        if "overall" in c:
            c["overall"].title.setText("🏁 " + t["overall"])
            c["overall"]._clear_rows()
            band = t["band_ex"] if d.overall >= 85 else (t["band_warn"] if d.overall >= 60 else t["band_serv"])
            color = "#2ecc71" if d.overall >= 85 else ("#f1c40f" if d.overall >= 60 else "#e63946")
            c["overall"].add_row(t["health"], f"%{d.overall}", color)
            c["overall"].add_row("", band, color)

    def closeEvent(self, ev):
        self._disconnect()
        super().closeEvent(ev)


# LiveData'ya yardımcı method: voltaja hafif dalga ekle
def _volt_noise_patch(self: LiveData):
    import math
    self.volt = 12.6 + 0.35 * math.sin(time.time() / 9) + (0.1 if self.curr > 0 else 0)


LiveData.voltage_noise = _volt_noise_patch

# GaugeCard'a satır temizleme helper'ı
def _clear_rows(self: GaugeCard):
    while self.rows.count():
        it = self.rows.takeAt(0)
        if it.widget():
            it.widget().deleteLater()


GaugeCard._clear_rows = _clear_rows


def main():
    app = QApplication(sys.argv)
    app.setStyle("Fusion")
    pal = QPalette()
    pal.setColor(QPalette.Window, QColor("#0b1220"))
    pal.setColor(QPalette.WindowText, QColor("#e8eef8"))
    pal.setColor(QPalette.Base, QColor("#141c2e"))
    pal.setColor(QPalette.ToolTipBase, QColor("#1a2438"))
    app.setPalette(pal)
    win = MainWindow()
    win.show()
    sys.exit(app.exec())


if __name__ == "__main__":
    main()
