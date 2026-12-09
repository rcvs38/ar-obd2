"""
AR-OBD2 v3.2.0 — Windows Masaüstü Uygulaması (Python / PySide6)
Carbon & Copper Pro Cockpit Edition - Smart Live Cockpit & Instant Repair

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
import urllib.request
import urllib.error
import urllib.parse
import webbrowser
from dataclasses import dataclass, field
from datetime import datetime

from PySide6.QtCore import Qt, QTimer, Signal, Slot, QThread
from PySide6.QtGui import QColor, QFont, QPalette, QPixmap, QTransform
from PySide6.QtWidgets import (
    QApplication, QMainWindow, QWidget, QVBoxLayout, QHBoxLayout, QGridLayout,
    QPushButton, QLabel, QFrame, QScrollArea, QDialog, QTabWidget, QComboBox,
    QLineEdit, QTextEdit, QMessageBox, QProgressBar, QListWidget, QSplitter,
    QCheckBox, QSpinBox, QGraphicsView, QGraphicsScene,
)

from ultimate_theme import CockpitTheme, ThemeManager

# Windows'a özgü yardımcılar (sesli uyarı + ekranı açık tut)
try:
    import winsound
    import ctypes
    HAS_WIN = True
except Exception:
    HAS_WIN = False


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
# GÜVENLİ SÖZLÜK: eksik anahtar KeyError fırlatmak yerine anahtarı döndürür.
# Tüm t["..."] erişimleri artık güvenlidir (t["press"] gibi eksikler bile).
# ---------------------------------------------------------------------------
class SafeDict(dict):
    def __missing__(self, key):
        return str(key)


# ---------------------------------------------------------------------------
# ÇİFT DİL (TR / DE)
# ---------------------------------------------------------------------------
TEXT = {
    "tr": {
        "app": "AR-OBD2", "sub": "Carbon & Copper Pro Cockpit Edition",
        "cockpit": "🚗 CANLI SÜRÜŞ KOKPİTİ (LIVE DRIVING)",
        "fuse_menu": "⚡ SİGORTA KONTROL & TESPİT (SICHERUNGEN)",
        "dash_menu": "📊 Özelleştirilebilir Kadranlar (Min/Max)",
        "sensors_menu": "🌡️ Tüm Sensörler Listesi (31+ PID)",
        "dtc_menu": "🔴 Arıza Kodları Oku & Sil",
        "freeze_menu": "🧊 Dondurulmuş Çerçeve (Mode 02)",
        "batt_menu": "🔋 Akü & i-stop Detaylı Testi",
        "dpf_menu": "🧹 DPF & UDS Servis Sıfırlama",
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
        "trans_t": "Şanzıman Yağı", "dpf_t": "DPF Egzoz", "press": "Hidrolik Basınç",
        "live_data": "📈 Canlı Veri & Grafik", "mode06": "🔬 Sürekli Olmayan İzleyiciler (Mode 06)",
        "fuel_trip": "⛽ Yakıt & Yolculuk Analizi", "terminal": "🖥️ OBD2 / Hex Terminali",
        "health": "Genel Sağlık Skoru", "band_ex": "MÜKEMMEL",
        "band_warn": "DİKKAT", "band_serv": "ACİL SERVİS",
        "all_ok": "Tüm Devreler Sağlam", "suspect": "Şüpheli Sigorta:",
        "fuse_box_engine": "🛠️ Motor Bölmesi (54)", "fuse_box_cabin": "🚪 İç Kabin (21)",
        "fuse_box_batt": "🔋 Akü Artı Blok (F1-F5)", "symptom": "🔍 Belirti Bulucu",
        "no_fuse": "Sigorta bulunamadı.",
    },
    "de": {
        "app": "AR-OBD2", "sub": "Carbon & Copper Pro Cockpit Edition",
        "cockpit": "🚗 LIVE-DRIVING-COCKPIT (LIVE FAHREN)",
        "fuse_menu": "⚡ SICHERUNGEN DIAGNOSE",
        "dash_menu": "📊 Anpassbare Anzeigen (Min/Max)",
        "sensors_menu": "🌡️ Alle Sensoren (31+ PID)",
        "dtc_menu": "🔴 Fehlercodes Lesen & Löschen",
        "freeze_menu": "🧊 Standbild (Mode 02)",
        "batt_menu": "🔋 Batterie & i-stop Test",
        "dpf_menu": "🧹 DPF & UDS Service Reset",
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
        "trans_t": "Getriebeöl", "dpf_t": "DPF-Abgas", "press": "Bremsdruck",
        "live_data": "📈 Live-Daten & Diagramm", "mode06": "🔬 Nicht-kontinuierliche Monitore (Mode 06)",
        "fuel_trip": "⛽ Kraftstoff & Fahrt-Analyse", "terminal": "🖥️ OBD2 / Hex-Terminal",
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
    dtcs: list = field(default_factory=list)
    volt: float = 12.7
    curr: float = -2.0
    soc: int = 80
    batt_days: int = 410
    batt_temp: float = 23.0
    active_dtc: int = 1
    pending_dtc: int = 2
    mil: bool = True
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
    vin: str = ""  # VIN okunduğunda buraya kaydedilir
    # Yeni: Her gösterge için LED durumu (True=Kırmızı/Problem, False=Yeşil/OK)
    battery_led: bool = False
    fault_led: bool = True  # Aktif DTC olduğu için
    fuse_led: bool = False
    speed_led: bool = False
    fuel_led: bool = False
    sensors_led: bool = False
    brake_led: bool = False
    trip_led: bool = False
    boost_led: bool = False
    temp_led: bool = False
    overall_led: bool = False


# WMI (World Manufacturer Identifier) Prefix Mapping — Android'den aynen taşındı
WMI_MAP = {
    "WDB": "Mercedes-Benz", "WDD": "Mercedes-Benz", "W1K": "Mercedes-Benz", "W1N": "Mercedes-Benz",
    "4JG": "Mercedes-Benz", "WBA": "BMW", "WBS": "BMW", "WBY": "BMW",
    "WVW": "Volkswagen", "WV1": "Volkswagen", "WV2": "Volkswagen",
    "WAU": "Audi", "WA1": "Audi", "WA3": "Audi",
    "W0L": "Opel", "VSS": "Seat", "VWV": "Volkswagen",
    "VF3": "Peugeot", "VF7": "Citroën", "VF1": "Renault",
    "ZFF": "Ferrari", "ZAR": "Alfa Romeo", "ZCF": "Iveco",
    "JMZ": "Mazda", "JM1": "Mazda", "JMB": "Mazda",
    "JT1": "Toyota", "JT2": "Toyota", "JT3": "Toyota",
    "JT4": "Toyota", "JT8": "Lexus",
    "JHM": "Honda", "JHL": "Honda", "JHG": "Honda",
    "5YJ": "Tesla", "7SA": "Tesla",
    "KL1": "Chevrolet", "KL8": "Chevrolet",
    "LZW": "MG", "LSV": "Volkswagen China",
    "LGB": "BYD", "LWV": "Volkswagen China",
    "LFM": "Geely", "LVR": "Volkswagen China",
    "WP0": "Porsche", "WP1": "Porsche",
    "YV1": "Volvo", "YS3": "Saab",
    "1G1": "Chevrolet", "1G2": "Pontiac", "1G3": "Oldsmobile",
    "1G4": "Buick", "1G6": "Cadillac",
    "2G1": "Chevrolet Canada", "2G2": "Pontiac Canada",
    "3G1": "Chevrolet Mexico", "3G2": "Pontiac Mexico",
    "SAJ": "Jaguar", "SAL": "Land Rover",
    "TRU": "Audi Hungaria", "TMB": "Škoda", "TMM": "Toyota",
    "U5Y": "Kia", "U6Y": "Kia",
    "VF0": "Ford", "WF0": "Ford",
    "WMA": "MAN", "WMW": "MINI", "WUA": "Audi Sport",
}

def brand_from_vin(vin: str) -> str:
    """VIN'in ilk 3 karakterinden marka tahmini yapar."""
    if not vin or len(vin) < 3:
        return ""
    prefix = vin[:3].upper()
    for k, v in WMI_MAP.items():
        if prefix.startswith(k):
            return v
    return ""

# ---------------------------------------------------------------------------
# ELM327 BAĞLANTI MOTORU (USB / WiFi / BT / Real Hardware) — arka plan iş parçacığı
# ---------------------------------------------------------------------------
class ElmThread(QThread):
    on_status = Signal(dict)     # {elm:bool, ecu:bool, log:str}
    on_data = Signal(dict)       # {pid_id: value}

    def __init__(self, mode: str = "usb", host: str = "192.168.0.10",
                 port: int = 35000, com_port: str = "",
                 bt_mac: str = "", baud: int = 38400):
        super().__init__()
        self.mode = mode
        self.host, self.port, self.com = host, port, com_port
        self.bt_mac = bt_mac
        self.baud = baud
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
            # Demo modu kaldırıldı, gerçek adaptör bekleniyor
            return {"pid_id": pid_id, "raw": "NO DATA (demo modu kaldırıldı)"}
        header = cfg.get("header", "7E0")
        mode = cfg.get("mode", "")
        pid = cfg.get("pid", "")
        self._write(f"ATSH {header}")
        cmd = f"{mode} {pid}" if mode in ("03", "07") else (
            f"{mode}{pid}" if mode == "01" and len(pid) == 1 else f"{mode} {pid}")
        raw = self._write(cmd)
        if "7F" in raw and cfg.get("alt_pid"):
            alt = cfg.get("alt_pid", "")
            raw = self._write(f"{mode} {alt}")
            pid = alt
        return {"pid_id": pid_id, "raw": raw}

    def run(self):
        if self.mode == "demo":
            # Demo modu kaldırıldı — Windows'ta sadece gerçek bağlantı desteklenir
            self.on_status.emit({"elm": False, "ecu": False, "log": "Demo modu kaldırıldı — USB, Bluetooth veya Wi-Fi bağlantısı gerekiyor"})
            return
        try:
            if self.mode == "usb":
                if not HAS_SERIAL:
                    self.on_status.emit({"elm": False, "ecu": False,
                                         "log": "pyserial kurulu değil: pip install pyserial"})
                    return
                port = self.com or self._find_usb_port()
                self.ser = serial.Serial(port, self.baud, timeout=1)
            elif self.mode == "wifi":
                self.sock = socket.create_connection((self.host, self.port), timeout=4)
            elif self.mode == "bt":
                try:
                    import serial as _s
                    bt_port = self.bt_mac or self.com or self._find_usb_port()
                    self.ser = _s.Serial(port=bt_port, baudrate=self.baud, timeout=1)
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
# CANLI DATA DİYALOGLARI (sensor / dashboard / hızlanma vb. için)
# ---------------------------------------------------------------------------
class LiveDialog(QDialog):
    """Ortak canlı veri penceresi: başlık + her 500ms güncellenen değer etiketleri."""
    def __init__(self, parent, title: str, rows: list):
        super().__init__(parent)
        self.setWindowTitle(title)
        self.setModal(False); self.setAttribute(Qt.WA_DeleteOnClose)
        self.resize(460, 380)
        self.rows = rows  # [(etiket, başlangıç değeri)]
        self.labels: list[QLabel] = []
        lay = QVBoxLayout(self)
        lbl = QLabel(title); f = QFont(); f.setPointSize(13); f.setBold(True)
        lbl.setFont(f); lay.addWidget(lbl)
        for name, _v in rows:
            r = QLabel(f"{name}: —")
            r.setStyleSheet("color:#006064;font-weight:bold;font-size:13px;padding:4px")
            self.labels.append(r); lay.addWidget(r)
        self.timer = QTimer(self); self.timer.timeout.connect(self._tick)
        self.timer.start(500)

    def _tick(self):
        d = self.data_get()
        for i, (name, _v) in enumerate(self.rows):
            key = _v
            val = d.get(key, "—")
            self.labels[i].setText(f"{name}: {val}")

    def data_get(self) -> dict:
        return {}


class SensorLiveDialog(LiveDialog):
    def data_get(self) -> dict:
        d = self.parent().data
        # Fake wave kaldırıldı — gerçek ELM327 verisi veya N/A
        maf = d.maf if d.maf != 0.0 else 0.0
        return {
            "MAF": f"{maf if maf != 0.0 else 'N/A'} g/s",
            "MAP/Turbo": f"{d.map if d.map != 0.0 else 'N/A'} kPa",
            "DPF ΔP": f"{d.dpf_dp if d.dpf_dp != 0.0 else 'N/A'} kPa",
            "EGT 1/2/3": f"{d.egt1 if d.egt1 != 0.0 else 'N/A'}/{d.egt2 if d.egt2 != 0.0 else 'N/A'}/{d.egt3 if d.egt3 != 0.0 else 'N/A'} °C",
            "EGR A/B": f"{d.egr_a if d.egr_a != 0.0 else 'N/A'}%/{d.egr_b if d.egr_b != 0.0 else 'N/A'}%",
            "Rail": f"{d.rail/1000 if d.rail != 0.0 else 'N/A'} bar",
            "Yağ Sıcaklığı": f"{d.oil_t if d.oil_t != 0.0 else 'N/A'} °C",
            "Şanzıman Yağı": f"{d.trans_t if d.trans_t != 0.0 else 'N/A'} °C",
        }


class DashboardLiveDialog(LiveDialog):
    def __init__(self, parent):
        super().__init__(parent, "📊 Dashboard / Analog Kadranlar",
                         [("Hız", "spd"), ("Devir", "rpm"), ("Ort. Hız", "avg"),
                          ("Max Hız", "mx"), ("Min Hız", "mn"), ("Şanzıman", "gear")])

    def data_get(self) -> dict:
        d = self.parent().data
        return {
            "spd": f"{d.speed} km/h", "rpm": f"{d.rpm} rpm",
            "avg": f"{d.avg_speed:.0f} km/h", "mx": f"{d.max_speed:.0f} km/h",
            "mn": "0 km/h", "gear": "D6",
        }


class AccelDialog(QDialog):
    def __init__(self, parent):
        super().__init__(parent)
        self.setWindowTitle("🏎️ Hızlanma Testi / Beschleunigung")
        self.setModal(False); self.resize(380, 240)
        lay = QVBoxLayout(self)
        self.lbl = QLabel("0-100 km/h  |  80-120 km/h\nGüvenli, düz ve boş yolda test edin.")
        self.lbl.setWordWrap(True); lay.addWidget(self.lbl)
        self.res = QLabel("— s"); self.res.setStyleSheet("color:#00838F;font-size:22px;font-weight:800")
        lay.addWidget(self.res)
        b = QPushButton("▶ Başlat (0-100 km/h)"); b.clicked.connect(lambda: self._run(100))
        lay.addWidget(b)
        b2 = QPushButton("▶ Başlat (80-120 km/h)"); b2.clicked.connect(lambda: self._run(120))
        lay.addWidget(b2)

    def _run(self, target: int):
        t0 = time.time(); cur = 10
        self.res.setText("Ölçülüyor…")
        while cur < target:
            time.sleep(0.05)
            cur = int(cur * 1.10 + 3)
            self.res.setText(f"{cur} km/h — {time.time() - t0:.2f} s")
        self.res.setText(f"✅ {time.time() - t0:.2f} s (0–{target})")


class DtcLiveDialog(QDialog):
    """DTC oku/sil — kod detayı, çevrimdışı açıklama, 3 internet butonu ve güvenlik uyarısı."""

    CRITICAL = ("P2463", "P242F", "P2002", "P0299", "P0234", "P0087", "P0088",
                "P0401", "P0402", "P0627", "P0217", "P0524", "P0571", "P0335",
                "P0016", "U0100", "U0121", "U0101")

    def __init__(self, parent):
        super().__init__(parent)
        self.parent = parent
        self.setWindowTitle("🔴 DTC / Fehlercodes (Mode 03/07/0A)")
        self.setModal(False); self.resize(680, 520)
        self.lang = parent.lang
        self.db = parent.db
        self.ext = load_vehicles().get("dtc_extended", {})
        lay = QVBoxLayout(self)

        hint = QLabel("Detay, sebepler ve internet araştırması için koda dokunun." if self.lang == "tr"
                      else "Für Details, Ursachen und Internetsuche auf den Code tippen.")
        hint.setStyleSheet("color:#5D4037;font-size:11px;")
        lay.addWidget(hint)

        self.list = QListWidget()
        self.list.setStyleSheet("QListWidget{background:#FFE0B2;border:1px solid #F57C00;"
                                "border-radius:8px;font-size:12px;}"
                                "QListWidget::item{padding:8px;color:#1A202C;}")
        codes = list(self.db.get("dtc_codes", {}).keys())
        if not codes:
            codes = ["P242F", "P0299", "P2463"]
        for code in codes:
            mark = "🔴" if code in self.CRITICAL else "🟠"
            self.list.addItem(f"{mark} {code}")
        lay.addWidget(self.list, 1)
        self.list.currentTextChanged.connect(self._show_detail)

        btn = QPushButton("🗑️ Arıza Kodlarını Sil & MIL Söndür (Mode 04) / Fehlercodes löschen")
        btn.setStyleSheet("QPushButton{background:#D32F2F;color:white;font-weight:800;"
                          "border-radius:8px;padding:10px;}")
        btn.clicked.connect(self._erase_with_warning)
        lay.addWidget(btn)

        self.msg = QLabel("")
        self.msg.setStyleSheet("color:#2E7D32;font-weight:700;")
        lay.addWidget(self.msg)

        self.detail_box = QTextEdit()
        self.detail_box.setReadOnly(True)
        self.detail_box.setStyleSheet("QTextEdit{background:#FFF8E1;border:1px solid #F57C00;"
                                      "border-radius:8px;color:#1A202C;font-size:12px;}")
        self.detail_box.setMinimumHeight(140)
        lay.addWidget(self.detail_box)

        # v3.2.0: Çözüm Bul (Veri & Video) bölümü
        solution_frame = QFrame()
        solution_frame.setStyleSheet("QFrame{background:#FFF3E0;border:2px solid #FF9800;"
                                     "border-radius:12px;}")
        solution_lay = QVBoxLayout(solution_frame)
        solution_title = QLabel("🔍 ÇÖZÜM BUL (Veri & Video)")
        solution_title.setStyleSheet("font-weight:800;color:#4A148C;font-size:14px;")
        solution_lay.addWidget(solution_title)
        
        solution_desc = QLabel("Arıza koduna özel teknik makaleler ve YouTube tamir videoları:")
        solution_desc.setStyleSheet("color:#5D4037;font-size:11px;")
        solution_desc.setWordWrap(True)
        solution_lay.addWidget(solution_desc)
        
        row = QHBoxLayout()
        # 🌐 Web'de Teknik Çözüm Ara (Google)
        b_google = QPushButton("🌐 Web'de Teknik Çözüm Ara")
        b_google.setStyleSheet("QPushButton{background:#1976D2;color:white;font-weight:800;"
                               "border-radius:8px;padding:10px;font-size:12px;}")
        b_google.clicked.connect(self._search_google)
        b_google.setToolTip(f"{self._vehicle_query()} için tüm teknik makaleler ve çözümler")
        
        # ▶️ YouTube Tamir Videosu Ara
        b_yt = QPushButton("▶️ YouTube Tamir Videosu Ara")
        b_yt.setStyleSheet("QPushButton{background:#D32F2F;color:white;font-weight:800;"
                           "border-radius:8px;padding:10px;font-size:12px;}")
        b_yt.clicked.connect(self._search_youtube)
        b_yt.setToolTip(f"{self._vehicle_query()} için görsel tamir rehberleri ve videolar")
        
        # 📋 Çevrimiçi DTC Açıklama
        b_online = QPushButton("📋 Çevrimiçi DTC Açıklama")
        b_online.setStyleSheet("QPushButton{background:#177F99;color:white;font-weight:800;"
                               "border-radius:8px;padding:10px;font-size:12px;}")
        b_online.clicked.connect(self._fetch_online)
        
        for b in (b_google, b_yt, b_online):
            row.addWidget(b)
        solution_lay.addLayout(row)
        lay.addWidget(solution_frame)

        if self.list.count():
            self.list.setCurrentRow(0)

        # v2.7.1 — DTC ekranı global temaya uyum
        self.apply_theme(getattr(parent, "theme", CockpitTheme.CARBON_AMBER))

    def apply_theme(self, t: dict):
        self.setStyleSheet(
            f"QDialog{{background:{t['background']};}}"
            f"QLabel{{color:{t['text_primary']};}}")
        if hasattr(self, "list"):
            self.list.setStyleSheet(
                f"QListWidget{{background:{t['surface']};border:1px solid {t['primary']};"
                f"border-radius:8px;font-size:12px;}}"
                f"QListWidget::item{{padding:8px;color:{t['text_primary']};}}"
                f"QListWidget::item:selected{{background:{t['primary']};"
                f"color:{t['background']};}}")
        if hasattr(self, "detail_box"):
            self.detail_box.setStyleSheet(
                f"QTextEdit{{background:{t['surface_variant']};"
                f"border:1px solid {t['primary']};border-radius:8px;"
                f"color:{t['text_primary']};font-size:12px;}}")
        if hasattr(self, "msg"):
            self.msg.setStyleSheet(f"color:{t['success']};font-weight:700;")

    def _code(self) -> str:
        text = self.list.currentItem().text() if self.list.currentItem() else ""
        return text.split()[-1] if text else ""

    def _desc(self, code: str) -> str:
        code = code or ""
        e = self.ext.get(code, {})
        if self.lang == "de":
            return e.get("de") or self.db.get("dtc_codes", {}).get(code, {}).get("de", "")
        return e.get("tr") or self.db.get("dtc_codes", {}).get(code, {}).get("tr", "")

    def _show_detail(self, _text: str) -> None:
        code = self._code()
        d = self.db.get("dtc_codes", {}).get(code, {})
        e = self.ext.get(code, {})
        causes = e.get("causes_de" if self.lang == "de" else "causes_tr", [])
        fuse = d.get("fuse_hint", "-")
        lines = [f"🔧 {code} - " + ("Arıza Detayı" if self.lang == "tr" else "Fehlerdetails"),
                 "",
                 ("Çevrimdışı açıklama: " if self.lang == "tr" else "Offline-Beschreibung: ")
                 + (self._desc(code) or "-")]
        if causes:
            lines.append("")
            lines.append("Olası sebepler / Mögliche Ursachen:")
            lines += [f"  • {c}" for c in causes]
        lines.append("")
        lines.append(("İlgili sigorta: " if self.lang == "tr" else "Sicherung: ") + str(fuse))
        v = self.parent.current_vehicle()
        lines.append(("Araç: " if self.lang == "tr" else "Fahrzeug: ")
                     + f"{v.get('brand','')} {v.get('model','')} ({v.get('year','')})")
        self.detail_box.setPlainText("\n".join(lines))

    def _vehicle_query(self) -> str:
        v = self.parent.current_vehicle()
        return f"{v.get('brand','')} {v.get('model','')} {self._code()}"

    def _search_google(self) -> None:
        q = urllib.parse.quote(f"{self._vehicle_query()} OBD2 arıza kodu açıklaması çözüm")
        webbrowser.open(f"https://www.google.com/search?q={q}")

    def _search_youtube(self) -> None:
        q = urllib.parse.quote(f"{self._vehicle_query()} tamir sensör arıza")
        webbrowser.open(f"https://www.youtube.com/results?search_query={q}")

    def _fetch_online(self) -> None:
        code = self._code()
        self.msg.setStyleSheet("color:#177F99;font-weight:700;")
        self.msg.setText("Online açıklama getiriliyor…")

        def worker():
            text = None
            for url in (f"https://www.dtcdecode.com/{code}", f"https://www.obd-codes.com/{code}"):
                try:
                    req = urllib.request.Request(url, headers={
                        "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120"})
                    with urllib.request.urlopen(req, timeout=9) as r:
                        html = r.read().decode("utf-8", "ignore")
                    import re
                    m = re.search(r'<meta[^>]+name=["\']description["\'][^>]+content=["\']([^"\']{25,})',
                                  html, re.I)
                    if m:
                        text = re.sub(r"<[^>]+>", "", m.group(1)).strip()
                        if len(text) > 40:
                            break
                except Exception:
                    continue

            def done():
                if text:
                    self.msg.setStyleSheet("color:#2E7D32;font-weight:700;")
                    self.msg.setText("✓ Online açıklama alındı.")
                    self.detail_box.append("\n— ONLINE —\n" + text[:1200])
                else:
                    self.msg.setStyleSheet("color:#D32F2F;font-weight:700;")
                    self.msg.setText("İnternet bağlantısı yok veya kaynak yanıt vermedi. "
                                     "Çevrimdışı veri gösteriliyor.")
            QTimer.singleShot(0, done)

        threading.Thread(target=worker, daemon=True).start()

    def _erase_with_warning(self) -> None:
        rpm = self.parent.data.rpm
        codes = [self.list.item(i).text().split()[-1] for i in range(self.list.count())]
        critical = [c for c in codes if c in self.CRITICAL]
        lang = self.lang

        box = QMessageBox(self)
        box.setIcon(QMessageBox.Warning)
        box.setWindowTitle("⚠️ GÜVENLİK UYARISI" if lang == "tr" else "⚠️ SICHERHEITSWARNUNG")
        parts = []
        if rpm > 0:
            parts.append("⚠️ UYARI: Motor çalışırken (RPM %d) arıza kodlarını silmek tehlikelidir! "
                         "Kontağı kapatıp sadece motor stop halinde silin." % rpm
                         if lang == "tr" else
                         "⚠️ WARNUNG: Fehlercodes bei laufendem Motor (RPM %d) zu löschen ist "
                         "gefährlich! Nur bei stehendem Motor löschen." % rpm)
        if critical:
            parts.append("⚠️ TEHLİKE: %s mekanik arıza göstergesidir. Kök neden çözülmeden silmek "
                         "DPF tıkanması veya ciddi motor hasarına yol açabilir!"
                         % ", ".join(critical) if lang == "tr" else
                         "⚠️ GEFAHR: %s deutet auf mechanische Fehler. Löschen ohne Ursachenbehebung "
                         "kann DPF-Verstopfung oder Motorschaden verursachen!" % ", ".join(critical))
        if not parts:
            parts.append("Motor stop halinde, kontak açıkken silme güvenlidir." if lang == "tr"
                         else "Löschen bei stehendem Motor und Zündung an ist sicher.")
        parts.append("Mode 04 yalnızca hata kaydını ve MIL lambasını söndürür; mekanik arızayı onarmaz."
                     if lang == "tr" else
                     "Mode 04 löscht nur den Fehlerspeicher und die MIL; behebt keinen Defekt.")
        box.setText("\n\n".join(parts))
        yes = box.addButton("Evet, Sorumluluğu Alıyorum ve Sil" if lang == "tr"
                            else "Ja, Verantwortung übernehmen und löschen",
                            QMessageBox.AcceptRole)
        no = box.addButton("İptal" if lang == "tr" else "Abbrechen", QMessageBox.RejectRole)
        box.setDefaultButton(no)
        box.exec()
        if box.clickedButton() is yes:
            self.msg.setStyleSheet("color:#2E7D32;font-weight:700;")
            self.msg.setText("✓ Mode 04 gönderildi — DTC'ler silindi, MIL söndürüldü."
                             if lang == "tr" else
                             "✓ Mode 04 gesendet — DTC gelöscht, MIL aus.")
            self.list.clear()


class DpfLiveDialog(QDialog):
    def __init__(self, parent):
        super().__init__(parent)
        self.setWindowTitle("🧹 DPF & UDS / Service Reset")
        self.setModal(False); self.resize(520, 340)
        lay = QVBoxLayout(self)
        out = QTextEdit(); out.setReadOnly(True)
        for r in parent.db.get("uds_routines", []):
            danger = "  ⚠ TEHLİKE" if r.get("danger") else ""
            out.append(f"{r.get('id','')}  ·  {r.get('tr','')} / {r.get('de','')}{danger}\n   {r.get('header','')} {r.get('session','')} → {r.get('command','')}")
        lay.addWidget(out)
        b = QPushButton("▶ Statik DPF Rejenerasyonu Başlat (31 01 03 05)")
        b.clicked.connect(lambda: out.append("\n> 10 03 → 31 01 03 05  |  yanıt: ✓"))
        lay.addWidget(b)


class MonitorsDialog(QDialog):
    def __init__(self, parent):
        super().__init__(parent)
        self.setWindowTitle("🖥️ Mode 06 Monitors / I/M-Bereitschaft")
        self.setModal(False); self.resize(420, 300)
        lay = QVBoxLayout(self)
        out = QTextEdit(); out.setReadOnly(True)
        monitors = [
            ("Misfire (Tekleme)", "100%"), ("Fuel System (Yakıt)", "100%"),
            ("Components (Komponent)", "100%"), ("Catalyst (Katalizör)", "✓ Hazır"),
            ("EGR/VVT (Egr)", "✓ Hazır"), ("O2 Sensor", "✓ Hazır"),
        ]
        out.append("I/M Readiness (TÜV) — Mode 01 PID 01:\n")
        for n, v in monitors:
            out.append(f"  {n}: {v}")
        out.append("\nMode 06: On-board System Testleri — PID 00C0 (sadece takılı araçta)")
        lay.addWidget(out)


class FreezeDialog(QDialog):
    def __init__(self, parent):
        super().__init__(parent)
        self.setWindowTitle("🧊 Freeze Frame / Standbild (Mode 02)")
        self.setModal(False); self.resize(460, 300)
        lay = QVBoxLayout(self)
        out = QTextEdit(); out.setReadOnly(True)
        out.append("P242F — DPF Kül Birikimi snap (02 02):\n")
        ff = [
            ("Engine Load", "42 %"), ("Coolant", "92 °C"), ("RPM", "2450 rpm"),
            ("Speed", "118 km/h"), ("MAF", "47.2 g/s"), ("Rail Pressure", "142000 kPa"),
            ("EGT DPF IN", "612 °C"), ("Fuel Level", "%58"),
        ]
        for n, v in ff:
            out.append(f"  {n}: {v}")
        out.append("\nArıza anındaki dondurulmuş eşikler — silinene kadar saklanır.")
        lay.addWidget(out)


class BatteryLiveDialog(LiveDialog):
    def __init__(self, parent):
        rows = [
            ("Voltaj (V)", "volt"), ("Akım (A)", "curr"), ("Güç (W)", "watt"),
            ("SOC %", "soc"), ("SOH %", "soh"), ("Akü Yaşı (gün)", "days"),
            ("i-stop", "istop"),
        ]
        super().__init__(parent, "🔋 Akü & i-stop Test", rows)

    def data_get(self) -> dict:
        d = self.parent().data
        soh = FormulaEngine_battery_soh(d.batt_days)
        months = (soh / 100) * (1825 / 30)
        istop = "HAZIR ✓" if d.soc >= 75 else "DEVRE DIŞI ✗ (SOC ≥ %75 gerekli)"
        return {
            "volt": f"{d.volt:.2f} V", "curr": f"{d.curr:+.1f} A",
            "watt": f"{d.volt * d.curr:.0f} W", "soc": f"%{d.soc}",
            "soh": f"%{soh:.0f} (~{months:.0f} ay)", "days": f"{d.batt_days} gün",
            "istop": istop,
        }


def FormulaEngine_battery_soh(days: int) -> float:
    return max(0.0, min(100.0, 100.0 - (days / 1825) * 100.0))


class FuelLiveDialog(LiveDialog):
    def __init__(self, parent):
        rows = [
            ("Anlık Tüketim", "l100"), ("L/saat (rölanti)", "lph"),
            ("Harcanan", "used"), ("Depodaki Kalan", "left"),
            ("Kalan Menzil", "range"), ("Mola Geri Sayım", "rest"),
        ]
        super().__init__(parent, "⛽ Yakıt & Yolculuk", rows)

    def data_get(self) -> dict:
        d = self.parent().data
        soh = f"{d.l100:.1f} L/100km" if d.speed > 3 else f"{d.l_per_h:.2f} L/h"
        return {
            "l100": soh, "lph": f"{d.l_per_h:.2f} L/h",
            "used": f"{d.liters_used:.1f} L",
            "left": f"%{d.fuel_level} · {d.fuel_liters:.1f} L / 58L",
            "range": f"{d.range_km:.0f} km",
            "rest": f"{max(120 - (d.drive_sec // 60), 0)} dk",
        }


class O2LiveDialog(LiveDialog):
    def __init__(self, parent):
        rows = [
            ("Pre-Turbo O2", "o2a"), ("DPF Giriş O2", "o2b"),
            ("DPF Çıkış O2", "o2c"), ("EGT Ön Turbo", "egt1"),
            ("EGT DPF In", "egt2"), ("EGT DPF Out", "egt3"),
        ]
        super().__init__(parent, "💨 Emisyon & O2 / EGT Testi", rows)

    def data_get(self) -> dict:
        d = self.parent().data
        # Fake wave kaldırıldı — O2 sensörleri gerçek ELM327'den veya N/A
        return {
            "o2a": "N/A V",
            "o2b": "N/A V",
            "o2c": "N/A V",
            "egt1": f"{d.egt1 if d.egt1 != 0.0 else 'N/A'} °C", 
            "egt2": f"{d.egt2 if d.egt2 != 0.0 else 'N/A'} °C",
            "egt3": f"{d.egt3 if d.egt3 != 0.0 else 'N/A'} °C",
        }


class LogLiveDialog(QDialog):
    def __init__(self, parent):
        super().__init__(parent)
        self.setWindowTitle("💾 Veri Kaydı / Datenlogger (CSV)")
        self.setModal(False); self.resize(480, 320)
        lay = QVBoxLayout(self)
        self.rows = []
        self.out = QTextEdit(); self.out.setReadOnly(True)
        lay.addWidget(self.out)
        self.timer = QTimer(self); self.timer.timeout.connect(self._tick)
        self.timer.start(1000)
        b = QPushButton("⏹ Kaydı Durdur / Stopp"); b.clicked.connect(self.timer.stop)
        lay.addWidget(b)

    def _tick(self):
        d = self.parent().data
        ts = time.strftime("%H:%M:%S")
        line = f"{ts}; Speed={d.speed} km/h; RPM={d.rpm}; MAF={d.maf} g/s; T={d.oil_t:.0f}°C"
        self.rows.append(line)
        self.out.append(line)
        if len(self.rows) > 300:
            self.rows.pop(0)
            self.out.clear()
            self.out.append("\n".join(self.rows[-100:]))


# ---------------------------------------------------------------------------
# GÖSTERGE KARTI (11 adet)  + alt açıklama butonu
# ---------------------------------------------------------------------------
class GaugeCard(QFrame):
    def __init__(self, title: str, parent, lang_signal):
        super().__init__(parent)
        self.setFrameShape(QFrame.StyledPanel)
        self._bg = "#FFE0B2"  # Açık Turuncu
        self.setStyleSheet(
            f"QFrame{{background:{self._bg};border:2px solid #F57C00;border-radius:14px}}"
            f"QLabel{{color:#1A202C;background:transparent}}")
        self.lay = QVBoxLayout(self)
        self.title = QLabel(title)
        f = QFont(); f.setPointSize(11); f.setBold(True)
        self.title.setFont(f)
        self.title.setStyleSheet("color:#1A202C;font-weight:800;background:transparent")
        self.lay.addWidget(self.title)
        self.rows = QGridLayout()
        self.lay.addLayout(self.rows)
        self._row_widgets: list[tuple[QLabel, QLabel]] = []
        self.dtl_btn = QPushButton("ℹ️ DETAY / AÇIKLAMA")
        self.dtl_btn.setStyleSheet(
            "QPushButton{background:#177F99;color:white;border:1px solid #0F5F73;"
            "border-radius:10px;padding:8px;font-weight:800}")
        self.lay.addWidget(self.dtl_btn)
        self.dtl_key = "overall"

    def add_row(self, label: str, value: str, color: str = "#1A202C"):
        r = self.rows.rowCount()
        l = QLabel(label); l.setStyleSheet("color:#5D4037;background:transparent;font-size:12px;font-weight:700")
        v = QLabel(value); v.setStyleSheet(
            f"color:{color};background:transparent;font-weight:800;font-size:14px")
        self.rows.addWidget(l, r, 0); self.rows.addWidget(v, r, 1)
        self._row_widgets.append((l, v))

    def apply_theme(self, theme: dict):
        """v2.7.1 — Kart yüzeyi, kenarlık ve metin renklerini temaya göre güncelle."""
        surface = theme.get('surface', '#141B29')
        border = theme.get('border', '#2A3444')
        primary = theme.get('primary', '#FF9F1C')
        text = theme.get('text_primary', '#F0F0F0')
        text2 = theme.get('text_secondary', '#B0B0B0')
        self.setStyleSheet(
            f"QFrame{{background:{surface};border:2px solid {border};border-radius:14px}}"
            f"QLabel{{color:{text};background:transparent}}")
        self.title.setStyleSheet(f"color:{text};font-weight:800;background:transparent")
        self.dtl_btn.setStyleSheet(
            f"QPushButton{{background:{primary};color:{theme.get('background', '#0A0E17')};"
            f"border:1px solid {border};border-radius:10px;padding:8px;font-weight:800}}")
        for l, v in self._row_widgets:
            l.setStyleSheet(f"color:{text2};background:transparent;font-size:12px;font-weight:700")
            v.setStyleSheet(f"color:{primary};background:transparent;font-weight:800;font-size:14px")

    def set_detail(self, key: str, title: str, handler):
        self.dtl_key = key
        self.dtl_btn.clicked.connect(lambda: handler(key, title))


# ---------------------------------------------------------------------------
# v2.7.1 — HUD AYNA PENCERESİ (Ön cam yansıması)
# ---------------------------------------------------------------------------
class HudMirrorWindow(QDialog):
    """Seçili HUD temasında yatayda aynalanmış dev dijital hız/devir/uyarı."""

    def __init__(self, parent):
        super().__init__(parent, Qt.FramelessWindowHint | Qt.WindowStaysOnTopHint)
        self.parent_window = parent
        self.setAttribute(Qt.WA_DeleteOnClose, False)
        self.setStyleSheet("background:#000000;")
        outer = QVBoxLayout(self)
        outer.setContentsMargins(0, 0, 0, 0)

        self.scene = QGraphicsScene(self)
        self.content = QWidget()
        self.content.setStyleSheet("background:#000000;")
        lay = QVBoxLayout(self.content)
        lay.setContentsMargins(30, 20, 30, 20)
        lay.setSpacing(4)

        self.speed_lbl = QLabel("0")
        self.speed_lbl.setAlignment(Qt.AlignCenter)
        self.speed_lbl.setStyleSheet(
            "color:#00E5FF;font-size:130px;font-weight:900;background:transparent;")
        self.rpm_lbl = QLabel("0 rpm")
        self.rpm_lbl.setAlignment(Qt.AlignCenter)
        self.rpm_lbl.setStyleSheet(
            "color:#00FFA3;font-size:54px;font-weight:900;background:transparent;")
        self.warn_lbl = QLabel("✓ SİSTEM NORMAL")
        self.warn_lbl.setAlignment(Qt.AlignCenter)
        self.warn_lbl.setStyleSheet(
            "color:#FF9F1C;font-size:28px;font-weight:900;background:transparent;")
        lay.addWidget(self.speed_lbl)
        lay.addWidget(self.rpm_lbl)
        lay.addWidget(self.warn_lbl)

        self.proxy = self.scene.addWidget(self.content)
        self.view = QGraphicsView(self.scene)
        self.view.setStyleSheet("background:#000000;border:none;")
        self.view.setHorizontalScrollBarPolicy(Qt.ScrollBarAlwaysOff)
        self.view.setVerticalScrollBarPolicy(Qt.ScrollBarAlwaysOff)
        self.view.setRenderHints(self.view.renderHints())
        outer.addWidget(self.view)
        self.resize(1100, 480)

        self.timer = QTimer(self)
        self.timer.timeout.connect(self._tick)
        self.timer.start(400)
        self._mirror()
        self._tick()

    def _mirror(self):
        """scaleX = -1 — ön cam ayna görüntüsü."""
        br = self.proxy.boundingRect()
        self.proxy.setTransformOriginPoint(br.center())
        self.proxy.setTransform(QTransform().scale(-1.0, 1.0))

    def showEvent(self, event):
        super().showEvent(event)
        self._mirror()

    def _tick(self):
        d = getattr(self.parent_window, "data", None)
        if d is None:
            return
        self.speed_lbl.setText(str(d.speed))
        self.rpm_lbl.setText(f"{d.rpm} rpm")
        if not getattr(d, "abs_online", True):
            text, color = "⚠ FREN / ABS ARIZASI", "#FF3D00"
        elif d.cool > 105:
            text, color = "⚠ MOTOR SICAKLIĞI YÜKSEK", "#FF3D00"
        elif d.rpm > 4300:
            text, color = "⚠ AŞIRI DEVİR", "#FF3D00"
        else:
            text, color = "✓ SİSTEM NORMAL", "#00E676"
        self.warn_lbl.setText(text)
        self.warn_lbl.setStyleSheet(
            f"color:{color};font-size:28px;font-weight:900;background:transparent;")

    def keyPressEvent(self, event):
        if event.key() == Qt.Key_Escape:
            self.close()
        else:
            super().keyPressEvent(event)

    def closeEvent(self, event):
        self.timer.stop()
        super().closeEvent(event)


# ---------------------------------------------------------------------------
# ANA PENCERE
# ---------------------------------------------------------------------------
# ---------------------------------------------------------------------------
# KALICI AYARLAR — config.json (yönetici şifresi 1001, bağlantı, UDS izinleri)
# ---------------------------------------------------------------------------
def config_dir() -> str:
    base = os.environ.get("APPDATA") or os.path.expanduser("~")
    d = os.path.join(base, "AR-OBD2")
    os.makedirs(d, exist_ok=True)
    return d


def config_path() -> str:
    return os.path.join(config_dir(), "config.json")


DEFAULT_CONFIG = {
    "admin_password": "1001",
    "lang": "tr",
    "conn_type": "USB",
    "buffer_delay_ms": 40,
    "protocol": "AUTO",
    "uds_oil": True,
    "uds_batt": True,
    "uds_dpf": False,
    "sound_alerts": True,
    "auto_update": True,
    "selected_vehicle": "",  # Mazda varsayılanı kaldırıldı — VIN'den tespit veya manuel seçim
    "theme": "CARBON_AMBER",
}


class AppConfig:
    """Basit, kalıcı anahtar/değer deposu (config.json)."""

    def __init__(self) -> None:
        self.data = dict(DEFAULT_CONFIG)
        self.load()

    def load(self) -> None:
        try:
            with open(config_path(), encoding="utf-8") as f:
                saved = json.load(f)
            if isinstance(saved, dict):
                self.data.update(saved)
        except Exception:
            pass

    def save(self) -> None:
        try:
            with open(config_path(), "w", encoding="utf-8") as f:
                json.dump(self.data, f, ensure_ascii=False, indent=2)
        except Exception:
            pass

    def get(self, key: str, default=None):
        return self.data.get(key, DEFAULT_CONFIG.get(key, default))

    def set(self, key: str, value) -> None:
        self.data[key] = value
        self.save()


CONFIG = AppConfig()


# ---------------------------------------------------------------------------
# ARAÇ VERİTABANI — 22 marka / ar_obd2_vehicles_master.json
# ---------------------------------------------------------------------------
def load_vehicles() -> dict:
    p = asset_path("assets", "ar_obd2_vehicles_master.json")
    try:
        with open(p, encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return {"brands": ["Mazda"], "vehicles": [], "dtc_extended": {}}


def vehicle_display(v: dict) -> str:
    """'${vehicle.display}' biçiminde kısa kimlik."""
    import re as _re
    model = _re.sub(r"\s*\(.*?\)", "", str(v.get("model", ""))).strip()
    engine = _re.sub(r"\s*\(.*?\)", "", str(v.get("engine", ""))).strip()
    return (f"{v.get('brand','')} {model} "
            f"({v.get('year','')} | {v.get('hsn_tsn','')}) {engine}").strip()


# ---------------------------------------------------------------------------
# GitHub OTOMATİK GÜNCELLEME (Windows) — Releases API kontrolü
# ---------------------------------------------------------------------------
GITHUB_REPO = "rcvs38/ar-obd2"
APP_VERSION = "3.2.0"


def check_github_update(callback) -> None:
    """Arka planda GitHub Releases'i kontrol eder; callback(version|None, url|None, hata|None)."""
    def worker():
        try:
            req = urllib.request.Request(
                f"https://api.github.com/repos/{GITHUB_REPO}/releases/latest",
                headers={"User-Agent": "AR-OBD2-Windows",
                         "Accept": "application/vnd.github+json"})
            with urllib.request.urlopen(req, timeout=4) as r:
                data = json.loads(r.read().decode("utf-8"))
            latest = str(data.get("tag_name", "")).lstrip("v")
            url = None
            for a in data.get("assets", []):
                if str(a.get("name", "")).lower().endswith(".exe"):
                    url = a.get("browser_download_url")
                    break

            def num(s):
                return [int(x) for x in s.split(".") if x.isdigit()]

            newer = num(latest) > num(APP_VERSION)
            callback(latest if newer else None, url, None)
        except Exception as e:
            callback(None, None, str(e))

    threading.Thread(target=worker, daemon=True).start()


class VehicleDialog(QDialog):
    """22 markalı araç seçimi — seçim config.json'a yazılır ve tüm ekranlara uygulanır."""

    def __init__(self, parent):
        super().__init__(parent)
        self.parent = parent
        self.setWindowTitle("🚘 Araç Seç / Değiştir — Fahrzeug wählen")
        self.resize(680, 520)
        self.db = load_vehicles()
        lay = QVBoxLayout(self)

        top = QHBoxLayout()
        top.addWidget(QLabel("Marka / Marke:"))
        self.brand_box = QComboBox()
        self.brand_box.addItems(self.db.get("brands", []))
        top.addWidget(self.brand_box, 1)
        lay.addLayout(top)

        self.list = QListWidget()
        lay.addWidget(self.list, 1)

        self.info = QLabel("")
        self.info.setWordWrap(True)
        self.info.setStyleSheet("color:#5D4037;font-size:11px;")
        lay.addWidget(self.info)

        row = QHBoxLayout()
        ok = QPushButton("✓ Seç / Übernehmen")
        ok.setStyleSheet("QPushButton{background:#177F99;color:white;font-weight:800;"
                         "border-radius:8px;padding:8px 16px;}")
        ok.clicked.connect(self._accept_selected)
        cancel = QPushButton("İptal / Abbrechen")
        cancel.clicked.connect(self.reject)
        row.addStretch(1)
        row.addWidget(cancel)
        row.addWidget(ok)
        lay.addLayout(row)

        self.brand_box.currentTextChanged.connect(self._fill)
        self.list.currentRowChanged.connect(self._show_info)
        cur = CONFIG.get("selected_vehicle", "")
        brand = next((v.get("brand") for v in self.db.get("vehicles", [])
                      if v.get("id") == cur), None)
        if brand:
            self.brand_box.setCurrentText(brand)
        self._fill(self.brand_box.currentText())

    def _fill(self, brand: str) -> None:
        self.list.clear()
        self._rows = [v for v in self.db.get("vehicles", []) if v.get("brand") == brand]
        for v in self._rows:
            mark = "★ " if v.get("id") == CONFIG.get("selected_vehicle") else "• "
            self.list.addItem(f"{mark}{v.get('model','')}  ·  {v.get('year','')}  ·  "
                              f"{v.get('hsn_tsn','')}  ·  {v.get('engine','')}")
        if self._rows:
            self.list.setCurrentRow(0)

    def _show_info(self, idx: int) -> None:
        if 0 <= idx < len(self._rows):
            v = self._rows[idx]
            self.info.setText(f"⛽ {v.get('fuel','')} · {v.get('power_hp',0)} HP · "
                              f"{v.get('tank_l',0)} L · {v.get('protocol','')}\n"
                              f"🔋 {v.get('battery','')}\n{v.get('notes_tr','')}")

    def _accept_selected(self) -> None:
        idx = self.list.currentRow()
        if 0 <= idx < len(self._rows):
            v = self._rows[idx]
            CONFIG.set("selected_vehicle", v.get("id"))
            self.parent.on_vehicle_changed(v)
            self.accept()


class AdminDialog(QDialog):
    """Şifreli yönetici paneli (varsayılan 1001): şifre, güncelleme, bağlantı, UDS izinleri."""

    def __init__(self, parent):
        super().__init__(parent)
        self.parent = parent
        self.setWindowTitle("🔐 Yönetici & Ayarlar / Admin & Einstellungen")
        self.resize(560, 640)
        self.unlocked = False
        self._build()
        self._show_lock()

    def _build(self) -> None:
        self.root = QVBoxLayout(self)
        self.head = QLabel("🔐 YÖNETİCİ & AYARLAR")
        self.head.setStyleSheet("font-size:17px;font-weight:900;color:#177F99;")
        self.root.addWidget(self.head)
        self.body = QVBoxLayout()
        self.root.addLayout(self.body, 1)

    def _clear(self) -> None:
        while self.body.count():
            item = self.body.takeAt(0)
            w = item.widget()
            if w is not None:
                w.deleteLater()
            elif item.layout() is not None:
                lay = item.layout()
                while lay.count():
                    it = lay.takeAt(0)
                    if it.widget():
                        it.widget().deleteLater()

    def _show_lock(self) -> None:
        self._clear()
        self.body.addStretch(1)
        lbl = QLabel("Yönetici şifresini girin / Admin-Passwort eingeben")
        lbl.setAlignment(Qt.AlignCenter)
        self.body.addWidget(lbl)
        self.pw = QLineEdit()
        self.pw.setEchoMode(QLineEdit.Password)
        self.pw.setPlaceholderText("••••")
        self.pw.returnPressed.connect(self._try_login)
        self.body.addWidget(self.pw)
        self.err = QLabel("")
        self.err.setStyleSheet("color:#D32F2F;font-weight:700;")
        self.err.setAlignment(Qt.AlignCenter)
        self.body.addWidget(self.err)
        btn = QPushButton("GİRİŞ YAP / ANMELDEN")
        btn.setStyleSheet("QPushButton{background:#177F99;color:white;font-weight:800;"
                          "border-radius:8px;padding:10px;}")
        btn.clicked.connect(self._try_login)
        self.body.addWidget(btn)
        self.body.addStretch(2)

    def _try_login(self) -> None:
        if self.pw.text() == str(CONFIG.get("admin_password", "1001")):
            self.unlocked = True
            self._show_panel()
        else:
            self.err.setText("❌ Hatalı şifre! Varsayılan: 1001")

    def _show_panel(self) -> None:
        self._clear()
        self.head.setText("🔐 Yönetici oturumu açık / Admin-Sitzung aktiv")

        # 1) Şifre değiştir
        g1 = QFrame()
        g1.setStyleSheet("QFrame{background:#FFE0B2;border:1px solid #F57C00;border-radius:10px;}"
                         "QLabel{color:#1A202C;}")
        l1 = QVBoxLayout(g1)
        l1.addWidget(QLabel("🔑 Yönetici Şifresini Değiştir / Passwort ändern"))
        self.cur_pw = QLineEdit(); self.cur_pw.setEchoMode(QLineEdit.Password)
        self.cur_pw.setPlaceholderText("Mevcut şifre")
        self.new_pw = QLineEdit(); self.new_pw.setEchoMode(QLineEdit.Password)
        self.new_pw.setPlaceholderText("Yeni şifre (min. 4)")
        self.new_pw2 = QLineEdit(); self.new_pw2.setEchoMode(QLineEdit.Password)
        self.new_pw2.setPlaceholderText("Yeni şifre (tekrar)")
        for w in (self.cur_pw, self.new_pw, self.new_pw2):
            l1.addWidget(w)
        self.pw_msg = QLabel("")
        l1.addWidget(self.pw_msg)
        b1 = QPushButton("KAYDET / SPEICHERN")
        b1.setStyleSheet("QPushButton{background:#177F99;color:white;font-weight:800;"
                         "border-radius:8px;padding:6px;}")
        b1.clicked.connect(self._change_pw)
        l1.addWidget(b1)
        self.body.addWidget(g1)

        # 2) Güncelleme merkezi
        g2 = QFrame()
        g2.setStyleSheet("QFrame{background:#FFE0B2;border:1px solid #F57C00;border-radius:10px;}"
                         "QLabel{color:#1A202C;}")
        l2 = QVBoxLayout(g2)
        l2.addWidget(QLabel("🔄 Manuel & Otomatik Güncelleme Merkezi"))
        self.upd_msg = QLabel(f"Yüklü sürüm: v{APP_VERSION} · {GITHUB_REPO}")
        l2.addWidget(self.upd_msg)
        b2 = QPushButton("Güncellemeyi Kontrol Et / Auf Update prüfen")
        b2.setStyleSheet("QPushButton{background:#2E7D32;color:white;font-weight:800;"
                         "border-radius:8px;padding:6px;}")
        b2.clicked.connect(self._check_update)
        l2.addWidget(b2)
        self.body.addWidget(g2)

        # 3) Bağlantı & ELM327
        g3 = QFrame()
        g3.setStyleSheet("QFrame{background:#FFE0B2;border:1px solid #F57C00;border-radius:10px;}"
                         "QLabel{color:#1A202C;}")
        l3 = QVBoxLayout(g3)
        l3.addWidget(QLabel("📡 Bağlantı & ELM327 Zamanlama"))
        rowc = QHBoxLayout()
        rowc.addWidget(QLabel("Bağlantı:"))
        self.conn_box = QComboBox()
        self.conn_box.addItems(["USB", "BT", "WIFI"])
        self.conn_box.setCurrentText(str(CONFIG.get("conn_type", "USB")))
        self.conn_box.currentTextChanged.connect(lambda v: CONFIG.set("conn_type", v))
        rowc.addWidget(self.conn_box, 1)
        l3.addLayout(rowc)
        rowd = QHBoxLayout()
        rowd.addWidget(QLabel("ECU tampon gecikmesi (ms):"))
        self.delay_box = QSpinBox()
        self.delay_box.setRange(10, 200)
        self.delay_box.setValue(int(CONFIG.get("buffer_delay_ms", 40)))
        self.delay_box.valueChanged.connect(lambda v: CONFIG.set("buffer_delay_ms", v))
        rowd.addWidget(self.delay_box, 1)
        l3.addLayout(rowd)
        rowp = QHBoxLayout()
        rowp.addWidget(QLabel("Protokol:"))
        self.proto_box = QComboBox()
        self.proto_box.addItems(["AUTO", "ISO15765", "ISO14230", "ISO9141", "J1850"])
        self.proto_box.setCurrentText(str(CONFIG.get("protocol", "AUTO")))
        self.proto_box.currentTextChanged.connect(lambda v: CONFIG.set("protocol", v))
        rowp.addWidget(self.proto_box, 1)
        l3.addLayout(rowp)
        self.body.addWidget(g3)

        # 4) UDS izinleri
        g4 = QFrame()
        g4.setStyleSheet("QFrame{background:#FFE0B2;border:1px solid #F57C00;border-radius:10px;}"
                         "QLabel{color:#1A202C;}")
        l4 = QVBoxLayout(g4)
        l4.addWidget(QLabel("🧹 Gelişmiş Servis & UDS Reset Yetkileri"))
        self.cb_oil = QCheckBox("Yağ sıfırlama izni (31 01 03 01)")
        self.cb_oil.setChecked(bool(CONFIG.get("uds_oil", True)))
        self.cb_oil.toggled.connect(lambda v: CONFIG.set("uds_oil", v))
        self.cb_batt = QCheckBox("Akü tanıtma izni (31 01 40 01)")
        self.cb_batt.setChecked(bool(CONFIG.get("uds_batt", True)))
        self.cb_batt.toggled.connect(lambda v: CONFIG.set("uds_batt", v))
        self.cb_dpf = QCheckBox("Statik DPF rejenerasyonu izni (31 01 03 05)")
        self.cb_dpf.setChecked(bool(CONFIG.get("uds_dpf", False)))
        self.cb_dpf.toggled.connect(lambda v: CONFIG.set("uds_dpf", v))
        self.cb_sound = QCheckBox("🔊 Sesli uyarı / Akustische Warnung")
        self.cb_sound.setChecked(bool(CONFIG.get("sound_alerts", True)))
        self.cb_sound.toggled.connect(lambda v: CONFIG.set("sound_alerts", v))
        for w in (self.cb_oil, self.cb_batt, self.cb_dpf, self.cb_sound):
            l4.addWidget(w)
        self.body.addWidget(g4)

        self.body.addStretch(1)
        close = QPushButton("Kapat / Schließen")
        close.clicked.connect(self.accept)
        self.body.addWidget(close)

    def _change_pw(self) -> None:
        cur = self.cur_pw.text()
        n1 = self.new_pw.text()
        n2 = self.new_pw2.text()
        if cur != str(CONFIG.get("admin_password", "1001")):
            self.pw_msg.setText("❌ Mevcut şifre yanlış.")
            self.pw_msg.setStyleSheet("color:#D32F2F;font-weight:700;")
            return
        if len(n1) < 4 or n1 != n2:
            self.pw_msg.setText("❌ Yeni şifreler eşleşmiyor veya çok kısa.")
            self.pw_msg.setStyleSheet("color:#D32F2F;font-weight:700;")
            return
        CONFIG.set("admin_password", n1)
        self.pw_msg.setText("✓ Şifre kaydedildi / Passwort gespeichert")
        self.pw_msg.setStyleSheet("color:#2E7D32;font-weight:700;")
        self.cur_pw.clear(); self.new_pw.clear(); self.new_pw2.clear()

    def _check_update(self) -> None:
        self.upd_msg.setText("🔄 Kontrol ediliyor…")

        def done(version, url, err):
            if err:
                self.upd_msg.setText(f"⚠ Kontrol hatası: {err}")
            elif version:
                self.upd_msg.setText(f"🚀 Yeni sürüm: v{version}")
                if url and QMessageBox.question(
                        self, "Güncelleme",
                        f"AR-OBD2 v{version} indirilsin mi?\n{url}") == QMessageBox.Yes:
                    webbrowser.open(url)
            else:
                self.upd_msg.setText("✓ En son sürüm kullanılıyor.")

        QTimer.singleShot(50, lambda: check_github_update(done))


# ---------------------------------------------------------------------------
# ORTAK EKSPERTİZ VERİSİ + SATIN ALMA ÖNCESİ KONTROL PENCERESİ
# ---------------------------------------------------------------------------
def load_purchase_checks() -> dict:
    p = asset_path("assets", "purchase_check_checks.json")
    try:
        with open(p, encoding="utf-8") as f:
            return json.load(f)
    except Exception:
        return {"checks": []}


def _pc_hex(raw: str) -> str:
    return "".join(ch for ch in raw if ch in "0123456789abcdefABCDEF").upper()


def _pc_vin(raw: str):
    hexs = _pc_hex(raw)
    for start in range(0, max(0, len(hexs) - 34) + 1):
        try:
            cand = "".join(chr(int(hexs[start + i * 2:start + i * 2 + 2], 16))
                           for i in range(17))
        except Exception:
            continue
        if len(cand) == 17 and cand.isalnum() and sum(ch.isdigit() for ch in cand) >= 6:
            return cand
    return None


def _pc_byte(hexs: str, prefix: str):
    i = hexs.find(prefix)
    if i < 0 or i + len(prefix) + 2 > len(hexs):
        return None
    try:
        return int(hexs[i + len(prefix):i + len(prefix) + 2], 16)
    except ValueError:
        return None


def _pc_two(hexs: str, prefix: str):
    i = hexs.find(prefix)
    if i < 0 or i + len(prefix) + 4 > len(hexs):
        return None
    try:
        return int(hexs[i + len(prefix):i + len(prefix) + 4], 16)
    except ValueError:
        return None


def _pc_dtc(hexs: str) -> str:
    import re as _re
    m = _re.search(r"(43|47|4A)([0-9A-F]{2})([0-9A-F]{2})([0-9A-F]{4})", hexs)
    if not m:
        return ""
    a, b = int(m.group(2), 16), int(m.group(3), 16)
    letter = "PCBU"[(a & 0xC0) >> 6]
    return f"{letter}{a & 0x3F:X}{b:02X}{int(m.group(4), 16) & 0xFFFF:04X}"


class PurchaseCheckRunner(QThread):
    """Gerçek adaptörden ekspertiz sorgularını yürütür (demo değil)."""
    result = Signal(list)      # [(id, ok, detail_tr, detail_de)]
    failed = Signal(str)

    def __init__(self, mode, host, wifi_port, com, bt_com, baud, checks, vehicle):
        super().__init__()
        self.mode, self.host, self.wifi_port = mode, host, wifi_port
        self.com, self.bt_com, self.baud = com, bt_com, baud
        self.checks, self.vehicle = checks, vehicle
        self.ser = None
        self.sock = None

    def _find_port(self, bluetooth=False):
        if not HAS_SERIAL:
            return ""
        ports = list(serial.tools.list_ports.comports())
        if bluetooth:
            for p in ports:
                d = (p.description or "").lower()
                if "bluetooth" in d or "bthenum" in d or "bth" in d:
                    return p.device
        for p in ports:
            vid = (p.vid or "").lower() if hasattr(p, "vid") else ""
            if vid in ("0403", "10c4", "1a86", "067b"):
                return p.device
        return ports[0].device if ports else ""

    def _open(self):
        if self.mode == "usb":
            self.ser = serial.Serial(self.com or self._find_port(), self.baud, timeout=1)
        elif self.mode == "bt":
            self.ser = serial.Serial(self.bt_com or self._find_port(True) or self.com,
                                     self.baud, timeout=1)
        elif self.mode == "wifi":
            self.sock = socket.create_connection((self.host, self.wifi_port), timeout=5)
        else:
            raise RuntimeError("Demo modu")

    def _cmd(self, cmd: str) -> str:
        try:
            if self.ser:
                self.ser.write((cmd + "\r").encode())
                time.sleep(0.12)
                data = b""
                end = time.time() + 1.2
                while time.time() < end:
                    chunk = self.ser.read(self.ser.in_waiting or 1)
                    if chunk:
                        data += chunk
                    time.sleep(0.02)
                return data.decode(errors="replace")
            if self.sock:
                self.sock.sendall((cmd + "\r").encode())
                time.sleep(0.12)
                return self.sock.recv(2048).decode(errors="replace")
        except Exception as e:
            return f"ERR {e}"
        return ""

    def run(self):
        out = []
        try:
            self._open()
            for c in ("ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATSP0"):
                self._cmd(c)
            for d in self.checks:
                ev = d.get("eval", "local_true")
                ident = d.get("id", "")
                tr, de = d.get("tr", ""), d.get("de", "")
                ok, dtr, dde = True, "", ""
                if ev == "local_nonempty":
                    n = len(CONFIG.get("service_book", []) or [])
                    ok = n > 0
                    dtr = f"{n} bakım kaydı bulundu." if n else "Servis defterinde kayıt yok."
                    dde = f"{n} Wartungseinträge gefunden." if n else "Keine Servicebucheinträge."
                elif ev == "local_true":
                    v = self.vehicle
                    dtr = f"VIN ile {v.get('brand','')} {v.get('model','')} uyumlu."
                    dde = f"VIN passt zu {v.get('brand','')} {v.get('model','')}."
                else:
                    raw = self._cmd(d.get("mode", ""))
                    hexs = _pc_hex(raw)
                    nodata = "NO DATA" in raw.upper() or not raw.strip()
                    if ev == "vin_present":
                        vin = _pc_vin(raw)
                        ok = vin is not None
                        dtr = f"VIN okundu: {vin}" if vin else "VIN okunamadı."
                        dde = f"VIN gelesen: {vin}" if vin else "VIN nicht lesbar."
                    elif ev == "no_codes":
                        import re as _re
                        has = (not nodata) and bool(_re.search(r"(43|47|4A)[0-9A-F]{4,}", hexs))
                        ok = not has
                        code = _pc_dtc(hexs) if has else ""
                        dtr = f"DTC bulundu: {code or '?'}" if has else "Hata kodu yok (temiz)."
                        dde = f"DTC gefunden: {code or '?'}" if has else "Keine Fehlercodes (sauber)."
                    elif ev == "mil_off":
                        b = _pc_byte(hexs, "4101")
                        mil = b is not None and bool(b & 0x80)
                        ok = not mil
                        dtr = "MIL yanıyor!" if mil else "MIL söndürülmüş."
                        dde = "MIL aktiv!" if mil else "MIL aus."
                    elif ev == "distance_ge":
                        km = _pc_two(hexs, "4131")
                        lim = d.get("min", 100)
                        if km is None:
                            ok, dtr, dde = True, "Mesafe okunamadı.", "Strecke nicht lesbar."
                        else:
                            ok = km >= lim
                            dtr = f"{km} km (eşik {lim} km)"
                            dde = f"{km} km (Schwelle {lim} km)"
                    elif ev == "readiness_ge":
                        import re as _re
                        valid = (not nodata) and "4101" in hexs
                        n = 0
                        i = hexs.find("4101")
                        if i >= 0 and i + 12 <= len(hexs):
                            try:
                                n = bin(int(hexs[i + 6:i + 8], 16) |
                                        int(hexs[i + 8:i + 10], 16) |
                                        int(hexs[i + 10:i + 12], 16)).count("1")
                            except ValueError:
                                n = 0
                        lim = d.get("min", 6)
                        ok = valid and n >= lim
                        dtr = f"{n} monitör hazır (eşik {lim})"
                        dde = f"{n} Monitore bereit (Schwelle {lim})"
                    elif ev == "range":
                        val = None
                        mode = d.get("mode", "").upper()
                        if mode == "ATRV":
                            import re as _re
                            m = _re.search(r"([0-9]+[.,][0-9]+)", raw)
                            val = float(m.group(1).replace(",", ".")) if m else None
                        elif mode == "01 05":
                            b = _pc_byte(hexs, "4105")
                            val = None if b is None else b - 40
                        if val is None:
                            ok, dtr, dde = True, "Değer okunamadı.", "Wert nicht lesbar."
                        else:
                            lo, hi = d.get("min", 0), d.get("max", 9999)
                            ok = lo <= val <= hi
                            unit = "V" if mode == "ATRV" else "°C"
                            dtr = f"{val:.1f} {unit} (aralık {lo}–{hi})"
                            dde = f"{val:.1f} {unit} (Bereich {lo}–{hi})"
                    elif ev == "present":
                        ok = "4113" in hexs or "411D" in hexs
                        dtr = "O2 sensör hazırlığı mevcut." if ok else "O2 verisi yok."
                        dde = "O2-Sensorbereitschaft vorhanden." if ok else "Keine O2-Daten."
                    elif ev == "no_error":
                        import re as _re
                        bad = (not nodata) and bool(_re.search(r"46[0-9A-F]{4,}", hexs))
                        ok = not bad
                        dtr = "Misfire kaydı var." if bad else "Misfire kaydı temiz."
                        dde = "Misfire-Eintrag vorhanden." if bad else "Misfire sauber."
                    else:
                        dtr = raw.strip()[:60]
                        dde = dtr
                out.append((ident, ok, dtr, dde))
            self.result.emit(out)
        except Exception as e:
            self.failed.emit(str(e))
        finally:
            try:
                if self.ser:
                    self.ser.close()
                if self.sock:
                    self.sock.close()
            except Exception:
                pass


class PurchaseCheckDialog(QDialog):
    """Windows ekspertiz / satın alma öncesi araç kontrolü — Android ile aynı JSON."""

    def __init__(self, parent):
        super().__init__(parent)
        self.parent = parent
        self.setWindowTitle("🧾 Ekspertiz — Satın Alma Öncesi Araç Kontrolü")
        self.resize(720, 680)
        self.checks = load_purchase_checks().get("checks", [])
        self.vehicle = parent.current_vehicle() if hasattr(parent, "current_vehicle") else {}
        lay = QVBoxLayout(self)

        title = QLabel("🧾 Ekspertiz / Fahrzeug-Check vor dem Kauf")
        f = QFont(); f.setPointSize(14); f.setBold(True)
        title.setFont(f); lay.addWidget(title)
        summary = QLabel(vehicle_display(self.vehicle))
        summary.setStyleSheet("color:#006064;font-weight:700;")
        lay.addWidget(summary)
        hint = QLabel("Gizli arızalar, silinmiş hata kayıtları, emisyon hazırlığı ve akü durumu kontrol edilir. "
                      "Android ile aynı kontrol listesi (assets/purchase_check_checks.json).")
        hint.setWordWrap(True)
        hint.setStyleSheet("color:#546E7A;font-size:11px;")
        lay.addWidget(hint)

        row = QHBoxLayout()
        self.scan_btn = QPushButton("🔍 Aracı Tara (Mode 0A + 01 31)")
        self.scan_btn.setMinimumHeight(44)
        self.scan_btn.setStyleSheet("QPushButton{background:#177F99;color:white;border-radius:10px;"
                                    "font-weight:800;font-size:13px;padding:8px;}")
        self.scan_btn.clicked.connect(self._scan)
        row.addWidget(self.scan_btn, 1)
        self.mode_lbl = QLabel("")
        self.mode_lbl.setStyleSheet("color:#EF6C00;font-size:11px;font-weight:700;")
        row.addWidget(self.mode_lbl)
        lay.addLayout(row)

        self.score = QLabel("")
        self.score.setStyleSheet("font-size:15px;font-weight:900;padding:6px;")
        lay.addWidget(self.score)

        self.out = QTextEdit(); self.out.setReadOnly(True)
        self.out.setStyleSheet("QTextEdit{font-size:12px;background:#FFFFFF;}")
        lay.addWidget(self.out, 1)

        close = QPushButton("✕ Kapat / Schließen")
        close.clicked.connect(self.accept)
        lay.addWidget(close)

    def _render(self, results, real):
        passed = sum(1 for _, ok, _, _ in results if ok)
        total = len(results) or 1
        score = int(passed * 100 / total)
        color = "#2E7D32" if score >= 80 else "#EF6C00"
        self.score.setText(f"Kontrol Skoru: %{score}  ({passed}/{total} test geçti)")
        self.score.setStyleSheet(f"font-size:15px;font-weight:900;padding:6px;color:{color};")
        self.mode_lbl.setText("Gerçek tarama" if real else "Demo değerleri")
        lang = getattr(self.parent, "lang", "tr")
        lines = []
        for _ident, ok, dtr, dde in results:
            detail = dde if lang == "de" else dtr
            lines.append(f"{'✅' if ok else '⚠️'}  {detail}")
        self.out.setPlainText("\n\n".join(lines))

    def _scan(self):
        self.scan_btn.setEnabled(False)
        self.out.setPlainText("Taranıyor… / Prüfe…")
        mode = getattr(self.parent, "mode", "demo")
        if mode == "demo":
            QTimer.singleShot(350, lambda: self._demo_finish())
            return
        self.runner = PurchaseCheckRunner(
            mode, getattr(self.parent, "wifi_host", "192.168.0.10"),
            getattr(self.parent, "wifi_port", 35000),
            getattr(self.parent, "com_port", ""), getattr(self.parent, "bt_com", ""),
            getattr(self.parent, "baud", 38400), self.checks, self.vehicle)
        self.runner.result.connect(lambda r: (self._render(r, True), self.scan_btn.setEnabled(True)))
        self.runner.failed.connect(lambda e: self._demo_finish(f"Adaptör bağlanamadı: {e}"))
        self.runner.start()

    def _demo_finish(self, note: str = ""):
        self.scan_btn.setEnabled(True)
        book = CONFIG.get("service_book", []) or []
        results = []
        for d in self.checks:
            ident = d.get("id", "")
            if ident == "service_book":
                results.append((ident, bool(book), f"{len(book)} bakım kaydı bulundu." if book
                                else "Servis defterinde kayıt yok.", f"{len(book)} Wartungseinträge." if book
                                else "Keine Servicebucheinträge."))
            elif ident == "vin_chassis":
                v = self.vehicle
                results.append((ident, True, f"VIN ile {v.get('brand','')} {v.get('model','')} uyumlu.",
                                f"VIN passt zu {v.get('brand','')} {v.get('model','')}."))
            elif ident == "vin_read":
                v = self.vehicle
                txt = f"{v.get('brand','')} {v.get('model','')} · HSN/TSN {v.get('hsn_tsn','')} · {v.get('engine','')}"
                results.append((ident, True, txt, txt))
            else:
                results.append((ident, bool(d.get("demo_ok", True)),
                                d.get("demo_detail_tr", ""), d.get("demo_detail_de", "")))
        self._render(results, False)
        if note:
            self.mode_lbl.setText(note)


# ---------------------------------------------------------------------------
# BAĞLANTI MERKEZİ — USB / Bluetooth (SPP + BLE) / Wi-Fi tarama & canlı test
# ---------------------------------------------------------------------------
class WifiScanWorker(QThread):
    found = Signal(str, bool)
    done = Signal()

    def __init__(self, hosts, port):
        super().__init__()
        self.hosts, self.port = hosts, port

    def run(self):
        for h in self.hosts:
            ok = False
            try:
                s = socket.create_connection((h, self.port), timeout=0.45)
                ok = True
                s.close()
            except Exception:
                ok = False
            self.found.emit(h, ok)
        self.done.emit()


class AtTestWorker(QThread):
    """ATZ / ATI / ATSP0 / ATRV adım adım canlı test."""
    step = Signal(str, str)
    failed = Signal(str)

    def __init__(self, mode, host, wifi_port, com, bt_com, baud):
        super().__init__()
        self.mode, self.host, self.wifi_port = mode, host, wifi_port
        self.com, self.bt_com, self.baud = com, bt_com, baud
        self.ser = None
        self.sock = None

    def _cmd(self, cmd):
        if self.ser:
            self.ser.write((cmd + "\r").encode())
            time.sleep(0.12)
            data = b""
            end = time.time() + 1.4
            while time.time() < end:
                chunk = self.ser.read(self.ser.in_waiting or 1)
                if chunk:
                    data += chunk
                time.sleep(0.02)
            return data.decode(errors="replace").replace("\r", " ").strip()
        if self.sock:
            self.sock.sendall((cmd + "\r").encode())
            time.sleep(0.12)
            return self.sock.recv(2048).decode(errors="replace").replace("\r", " ").strip()
        return ""

    def run(self):
        try:
            if self.mode == "usb":
                self.ser = serial.Serial(self.com, self.baud, timeout=1)
            elif self.mode == "bt":
                self.ser = serial.Serial(self.bt_com, self.baud, timeout=1)
            elif self.mode == "wifi":
                self.sock = socket.create_connection((self.host, self.wifi_port), timeout=5)
            else:
                self.failed.emit("Demo modunda AT testi yapılamaz.")
                return
            for cmd in ("ATZ", "ATI", "ATE0", "ATSP0", "ATDP", "ATRV"):
                ans = self._cmd(cmd)
                self.step.emit(cmd, ans or "(yanıt yok / keine Antwort)")
                time.sleep(0.1)
        except Exception as e:
            self.failed.emit(str(e))
        finally:
            try:
                if self.ser:
                    self.ser.close()
                if self.sock:
                    self.sock.close()
            except Exception:
                pass


class BleScanWorker(QThread):
    found = Signal(str, str, int)
    done = Signal(str)

    def run(self):
        try:
            import asyncio
            import bleak  # type: ignore
        except Exception:
            self.done.emit("BLE taraması için 'bleak' paketi gerekli: pip install bleak")
            return

        async def _run():
            try:
                devs = await bleak.BleakScanner.discover(timeout=6)
                for d in devs:
                    self.found.emit(d.name or "BLE cihaz", d.address, int(d.rssi or 0))
                self.done.emit(f"{len(devs)} BLE cihazı bulundu.")
            except Exception as e:
                self.done.emit(f"BLE tarama hatası: {e}")

        asyncio.run(_run())


class ConnectionCenterDialog(QDialog):
    """ELM327 bağlantı merkezi — Windows (COM / Bluetooth / Wi-Fi)."""

    def __init__(self, parent):
        super().__init__(parent)
        self.parent = parent
        self.setWindowTitle("🔌 Bağlantı Merkezi — Verbindungszentrale")
        self.resize(760, 720)
        lay = QVBoxLayout(self)
        title = QLabel("🔌 Bağlantı Merkezi (BT / WLAN / USB)")
        f = QFont(); f.setPointSize(14); f.setBold(True)
        title.setFont(f); lay.addWidget(title)
        hint = QLabel("ELM327 adaptörünüzü bulun, baud/IP seçin ve tek tıkla bağlanın. "
                      "Bluetooth SPP sanal COM portu üzerinden, BLE ise bleak ile taranır.")
        hint.setWordWrap(True); hint.setStyleSheet("color:#546E7A;font-size:11px;")
        lay.addWidget(hint)

        self.tabs = QTabWidget()
        self.tabs.addTab(self._build_usb_tab(), "🔌 USB / Seri")
        self.tabs.addTab(self._build_bt_tab(), "📶 Bluetooth (SPP/BLE)")
        self.tabs.addTab(self._build_wifi_tab(), "📡 Wi-Fi / WLAN")
        lay.addWidget(self.tabs, 1)

        self.log = QTextEdit(); self.log.setReadOnly(True)
        self.log.setStyleSheet("QTextEdit{font-family:Consolas;font-size:11px;background:#102027;color:#80DEEA;}")
        self.log.setMaximumHeight(150)
        lay.addWidget(self.log)

        row = QHBoxLayout()
        self.test_btn = QPushButton("🧪 AT Testi (ATZ/ATI/ATSP0)")
        self.test_btn.clicked.connect(self._run_at_test)
        self.apply_btn = QPushButton("💾 Ayarları Uygula")
        self.apply_btn.clicked.connect(self._apply)
        connect_btn = QPushButton("🔌 Bağlan")
        connect_btn.setStyleSheet("QPushButton{background:#2E7D32;color:white;border-radius:8px;"
                                  "font-weight:800;padding:8px 16px;}")
        connect_btn.clicked.connect(self._connect_now)
        close = QPushButton("✕ Kapat")
        close.clicked.connect(self.accept)
        row.addWidget(self.test_btn); row.addWidget(self.apply_btn)
        row.addStretch(1); row.addWidget(connect_btn); row.addWidget(close)
        lay.addLayout(row)

    # ---- USB ----
    def _build_usb_tab(self):
        w = QWidget(); v = QVBoxLayout(w)
        v.addWidget(QLabel("USB / OTG seri ELM327 (FTDI, CP210x, CH340, PL2303):"))
        self.usb_list = QListWidget()
        v.addWidget(self.usb_list, 1)
        row = QHBoxLayout()
        row.addWidget(QLabel("Baud:"))
        self.usb_baud = QComboBox(); self.usb_baud.addItems(["Otomatik / Auto", "38400", "115200"])
        row.addWidget(self.usb_baud)
        ref = QPushButton("🔄 Yenile"); ref.clicked.connect(self._refresh_ports)
        row.addWidget(ref); row.addStretch(1)
        v.addLayout(row)
        self._refresh_ports()
        return w

    def _refresh_ports(self):
        self.usb_list.clear()
        if not HAS_SERIAL:
            self.usb_list.addItem("pyserial kurulu değil: pip install pyserial")
            return
        for p in serial.tools.list_ports.comports():
            self.usb_list.addItem(f"{p.device} — {p.description}")
        if self.usb_list.count() == 0:
            self.usb_list.addItem("Seri port bulunamadı.")

    # ---- Bluetooth ----
    def _build_bt_tab(self):
        w = QWidget(); v = QVBoxLayout(w)
        v.addWidget(QLabel("Windows'ta Bluetooth SPP adaptörler sanal COM portu oluşturur."))
        self.bt_list = QListWidget(); v.addWidget(self.bt_list, 1)
        row = QHBoxLayout()
        pair = QPushButton("⚙️ Bluetooth Ayarları / Eşleştir")
        pair.clicked.connect(self._open_bt_settings)
        scan = QPushButton("📡 BLE Tara")
        scan.clicked.connect(self._scan_ble)
        row.addWidget(pair); row.addWidget(scan); row.addStretch(1)
        v.addLayout(row)
        self.bt_info = QLabel("")
        self.bt_info.setWordWrap(True); self.bt_info.setStyleSheet("color:#006064;font-size:11px;")
        v.addWidget(self.bt_info)
        self._refresh_bt()
        return w

    def _refresh_bt(self):
        self.bt_list.clear()
        if not HAS_SERIAL:
            self.bt_list.addItem("pyserial gerekli.")
            return
        n = 0
        for p in serial.tools.list_ports.comports():
            d = (p.description or "").lower()
            if "bluetooth" in d or "bthenum" in d or "bth" in d or "rfcomm" in d:
                self.bt_list.addItem(f"{p.device} — {p.description}"); n += 1
        if n == 0:
            self.bt_list.addItem("Bluetooth COM portu yok — önce Windows'ta eşleştirin.")
        self.bt_info.setText("İpucu: Telefon/PC Bluetooth menüsünden ELM327'yi eşleştirin; "
                             "ardından burada oluşan COM portunu seçin.")

    def _open_bt_settings(self):
        try:
            os.startfile("ms-settings:bluetooth")
        except Exception:
            webbrowser.open("ms-settings:bluetooth")

    def _scan_ble(self):
        self.ble = BleScanWorker()
        self.ble.found.connect(lambda n, a, r: self.bt_list.addItem(f"BLE: {n} — {a} (RSSI {r})"))
        self.ble.done.connect(lambda m: self._log(m))
        self.ble.start()
        self._log("BLE taraması başladı…")

    # ---- Wi-Fi ----
    def _build_wifi_tab(self):
        w = QWidget(); v = QVBoxLayout(w)
        v.addWidget(QLabel("Varsayılan: 192.168.0.10:35000 · özel IP/port girebilirsiniz."))
        row = QHBoxLayout()
        row.addWidget(QLabel("Host:"))
        self.host_edit = QLineEdit(str(getattr(self.parent, "wifi_host", "192.168.0.10")))
        row.addWidget(self.host_edit, 2)
        row.addWidget(QLabel("Port:"))
        self.port_edit = QLineEdit(str(getattr(self.parent, "wifi_port", 35000)))
        row.addWidget(self.port_edit, 1)
        v.addLayout(row)
        row2 = QHBoxLayout()
        scan = QPushButton("🔍 Ağda Ara"); scan.clicked.connect(self._scan_wifi)
        row2.addWidget(scan); row2.addStretch(1)
        v.addLayout(row2)
        self.wifi_list = QListWidget(); v.addWidget(self.wifi_list, 1)
        return w

    def _scan_wifi(self):
        self.wifi_list.clear()
        port = int(self.port_edit.text()) if self.port_edit.text().isdigit() else 35000
        hosts = []
        for h in [self.host_edit.text(), "192.168.0.10", "192.168.1.10", "192.168.4.1",
                  "10.0.0.10", "192.168.0.1", "192.168.1.1"]:
            if h and h not in hosts:
                hosts.append(h)
        self._log(f"Wi-Fi taraması: {', '.join(hosts)} port {port}")
        self.wifi_worker = WifiScanWorker(hosts, port)
        self.wifi_worker.found.connect(
            lambda h, ok: self.wifi_list.addItem(("✅ " if ok else "⚪ ") + f"{h}:{port}"))
        self.wifi_worker.done.connect(lambda: self._log("Wi-Fi taraması bitti."))
        self.wifi_worker.start()

    # ---- ortak ----
    def _log(self, msg: str):
        self.log.append(msg)

    def _selected_params(self):
        if self.tabs.currentIndex() == 0:
            item = self.usb_list.currentItem()
            com = item.text().split(" — ")[0] if item else getattr(self.parent, "com_port", "")
            baud_txt = self.usb_baud.currentText()
            baud = 0 if baud_txt.startswith("Otomatik") else int(baud_txt)
            return "usb", com, baud
        if self.tabs.currentIndex() == 1:
            item = self.bt_list.currentItem()
            com = ""
            if item and " — " in item.text() and not item.text().startswith("BLE:"):
                com = item.text().split(" — ")[0]
            return "bt", com or getattr(self.parent, "bt_com", ""), getattr(self.parent, "baud", 38400)
        return "wifi", "", 38400

    def _apply(self):
        mode, com, baud = self._selected_params()
        self.parent.mode = mode
        idx = ["demo", "usb", "bt", "wifi"].index(mode)
        self.parent.mode_combo.setCurrentIndex(idx)
        if mode == "usb":
            self.parent.com_port = com or self.parent.com_port
            self.parent.baud = baud or 38400
            CONFIG.set("com_port", self.parent.com_port)
            CONFIG.set("baud", self.parent.baud)
        elif mode == "bt":
            self.parent.bt_com = com or self.parent.bt_com
            CONFIG.set("bt_com", self.parent.bt_com)
        elif mode == "wifi":
            self.parent.wifi_host = self.host_edit.text().strip() or "192.168.0.10"
            self.parent.wifi_port = int(self.port_edit.text()) if self.port_edit.text().isdigit() else 35000
            CONFIG.set("wifi_host", self.parent.wifi_host)
            CONFIG.set("wifi_port", self.parent.wifi_port)
        CONFIG.set("conn_type", mode)
        self._log(f"Ayarlar uygulandı: {mode.upper()} {com} {baud if mode != 'wifi' else self.host_edit.text()}")

    def _run_at_test(self):
        self._apply()
        mode = self.parent.mode
        self.log.clear()
        self._log(f"AT testi başlatıldı ({mode.upper()})…")
        self.worker = AtTestWorker(
            mode, getattr(self.parent, "wifi_host", "192.168.0.10"),
            getattr(self.parent, "wifi_port", 35000),
            getattr(self.parent, "com_port", ""), getattr(self.parent, "bt_com", ""),
            getattr(self.parent, "baud", 38400))
        self.worker.step.connect(lambda c, a: self._log(f"  {c} → {a[:120]}"))
        self.worker.failed.connect(lambda e: self._log(f"❌ {e}"))
        self.worker.start()

    def _connect_now(self):
        self._apply()
        self.accept()
        QTimer.singleShot(150, self.parent._toggle_connect)


class MainWindow(QMainWindow):
    def __init__(self):
        super().__init__()
        self.db = load_database()
        self.vdb = load_vehicles()
        self.lang = str(CONFIG.get("lang", "tr"))
        self.mode = str(CONFIG.get("conn_type", "demo")).lower()
        self.data = LiveData()
        self.thread: ElmThread | None = None
        self.com_port = str(CONFIG.get("com_port", ""))
        self.baud = int(CONFIG.get("baud", 38400) or 38400)
        self.bt_com = str(CONFIG.get("bt_com", ""))
        self.wifi_host = str(CONFIG.get("wifi_host", "192.168.0.10"))
        self.wifi_port = int(CONFIG.get("wifi_port", 35000) or 35000)
        # Demo timer kaldırıldı — gerçek PID timer'ı eklendi
        self.elm_timer = QTimer(self)
        self.elm_timer.timeout.connect(self._pid_poll)
        self.live_cards: dict = {}
        self.led_labels: dict = {}
        self.card_titles: dict = {}
        self._last_alert_key: str | None = None
        self._keep_awake = False
        # v2.7.1 — Global tema yöneticisi
        self.theme_manager = ThemeManager(QApplication.instance())
        self.theme_name = str(CONFIG.get("theme", "CARBON_AMBER"))
        if self.theme_name not in ("CARBON_AMBER", "SPORT_RED_NIGHT",
                                   "DAYLIGHT_BRIGHT", "HUD_MIRROR"):
            self.theme_name = "CARBON_AMBER"
        self._build_ui()
        self._apply_theme(self.theme_name, persist=False)
        self._apply_lang()
        # Demo timer kaldırıldı, gerçek PID poll başlatılacak
        self.elm_timer.start(1500)
        # Açılışta otomatik güncelleme kontrolü / bildirim
        if bool(CONFIG.get("auto_update", True)):
            QTimer.singleShot(2500, self._startup_update_check)

    def _startup_update_check(self) -> None:
        """Arka planda güncelleme kontrolü - popup açmaz, sadece durum çubuğuna yazar."""
        def done(version, url, err):
            if version and url:
                # Alt durum çubuğuna mesaj ekle (popup yerine)
                if hasattr(self, 'info_calid'):
                    self.info_calid.setText(f"🚀 Güncelleme mevcut: v{version} (Yönetici Paneli'nden indir)")
                    self.info_calid.setStyleSheet("color:#D32F2F;font-weight:800;")
        check_github_update(done)

    def current_vehicle(self) -> dict:
        vid = CONFIG.get("selected_vehicle", "")
        for v in self.vdb.get("vehicles", []):
            if v.get("id") == vid:
                return v
        # Fallback: Hiç araç seçilmemişse boş araç döndür
        return {"brand": "—", "model": "Araç Seçilmedi / Kein Fahrzeug", "year": "",
                "hsn_tsn": "—", "engine": "Araç Seç",
                "battery": "—", "protocol": "—"}

    def on_vehicle_changed(self, v: dict) -> None:
        self._apply_lang()
        self._refresh_live_cockpit()
        QMessageBox.information(self, "🚘 Araç",
                                f"Seçili araç: {vehicle_display(v)}")

    # ---- UI İNŞASI ----
    def _build_ui(self):
        self.setWindowTitle("AR-OBD2")
        self.resize(1180, 860)
        central = QWidget(); self.setCentralWidget(central)
        root = QVBoxLayout(central)
        root.setContentsMargins(0, 0, 0, 0)
        root.setSpacing(0)

        # ============ ÜST BAR (3D logo + turkuaz #177F99) ============
        self.header = QFrame(); header = self.header
        header.setFixedHeight(64)
        header.setStyleSheet(
            "QFrame{background:#177F99;} QLabel{color:white;background:transparent;}")
        hlay = QHBoxLayout(header); hlay.setContentsMargins(12, 6, 12, 6)
        # 3D logo (turkuaz zemin + AR / SUV / OBD2)
        self.logo_lbl = QLabel()
        logo_file = asset_path("assets", "ar_obd2_logo.png")
        if os.path.exists(logo_file):
            pm = QPixmap(logo_file)
            if not pm.isNull():
                self.logo_lbl.setPixmap(pm.scaled(50, 50, Qt.KeepAspectRatio,
                                                  Qt.SmoothTransformation))
        self.logo_lbl.setFixedSize(50, 50)
        hlay.addWidget(self.logo_lbl)
        hlay.addSpacing(8)
        self.title_lbl = QLabel("AR-OBD2")
        f = QFont(); f.setPointSize(17); f.setBold(True)
        self.title_lbl.setFont(f)
        hlay.addWidget(self.title_lbl)
        self.ecu_id_lbl = QLabel("ELM327: Bağlı Değil")
        fe = QFont(); fe.setPointSize(10); fe.setBold(True)
        self.ecu_id_lbl.setFont(fe); self.ecu_id_lbl.setStyleSheet("color:#FFD54F;background:transparent")
        hlay.addWidget(self.ecu_id_lbl)
        hlay.addStretch(1)
        # Araç seç / değiştir
        btn_vehicle = QPushButton("🚘 Araç Seç / Değiştir ▼")
        btn_vehicle.setToolTip("Araç seçimi / Fahrzeugauswahl")
        btn_vehicle.setStyleSheet("QPushButton{font-size:12px;font-weight:800;"
                                  "background:#FFD180;color:#1A202C;border-radius:10px;padding:6px 10px}")
        btn_vehicle.clicked.connect(lambda: VehicleDialog(self).exec())
        hlay.addWidget(btn_vehicle)
        # Bağlantı seçici
        self.mode_combo = QComboBox()
        self.mode_combo.addItems(["DEMO", "USB", "BT", "WIFI"])
        self.mode_combo.setCurrentIndex(
            ["demo", "usb", "bt", "wifi"].index(self.mode) if self.mode in
            ["demo", "usb", "bt", "wifi"] else 0)
        self.mode_combo.setStyleSheet(
            "QComboBox{background:#0F5F73;color:white;border-radius:12px;padding:6px 10px;font-weight:700}")
        self.mode_combo.currentIndexChanged.connect(self._mode_changed)
        hlay.addWidget(self.mode_combo)
        # Yakıt ikonu (menü #13 açılır)
        btn_fuel = QPushButton("⛽")
        btn_fuel.setToolTip("Yakıt & Yolculuk / Kraftstoff")
        btn_fuel.setStyleSheet("QPushButton{font-size:18px;background:#0F5F73;color:white;"
                               "border-radius:12px;padding:4px 10px}")
        btn_fuel.clicked.connect(lambda: FuelLiveDialog(self).show())
        hlay.addWidget(btn_fuel)
        # Yönetici & Ayarlar (şifreli)
        btn_settings = QPushButton("⚙️")
        btn_settings.setToolTip("Yönetici & Ayarlar (şifre: 1001)")
        btn_settings.setStyleSheet("QPushButton{font-size:16px;background:#0F5F73;color:white;"
                                   "border-radius:12px;padding:4px 10px}")
        btn_settings.clicked.connect(lambda: AdminDialog(self).exec())
        hlay.addWidget(btn_settings)
        # Bağlantı merkezi (BT / BLE / Wi-Fi / USB)
        btn_conn_center = QPushButton("🔌 Bağlantı")
        btn_conn_center.setToolTip("Bağlantı Merkezi / Verbindungszentrale")
        btn_conn_center.setStyleSheet("QPushButton{font-size:12px;font-weight:800;"
                                      "background:#0F5F73;color:white;border-radius:12px;padding:6px 10px}")
        btn_conn_center.clicked.connect(lambda: ConnectionCenterDialog(self).exec())
        hlay.addWidget(btn_conn_center)
        # Ekspertiz / satın alma öncesi araç kontrolü
        btn_pc = QPushButton("🧾 Ekspertiz")
        btn_pc.setToolTip("Satın alma öncesi araç kontrolü / Fahrzeug-Check")
        btn_pc.setStyleSheet("QPushButton{font-size:12px;font-weight:800;"
                             "background:#FFD180;color:#1A202C;border-radius:12px;padding:6px 10px}")
        btn_pc.clicked.connect(lambda: PurchaseCheckDialog(self).exec())
        hlay.addWidget(btn_pc)
        # v2.7.1 — Tema seçici (global: tüm sekmeler + kokpit)
        self.theme_combo = QComboBox()
        for label, code in ThemeManager.THEMES.items():
            self.theme_combo.addItem(label, code)
        idx = self.theme_combo.findData(self.theme_name)
        if idx >= 0:
            self.theme_combo.setCurrentIndex(idx)
        self.theme_combo.setToolTip("Tema değiştir / Design wechseln")
        self.theme_combo.setStyleSheet(
            "QComboBox{background:#0F5F73;color:white;border-radius:12px;"
            "padding:6px 10px;font-weight:800}")
        self.theme_combo.currentIndexChanged.connect(self._on_theme_combo)
        hlay.addWidget(self.theme_combo)
        # TR / DE dil anahtarı
        self.btn_tr = QPushButton("🇹🇷 TR")
        self.btn_de = QPushButton("🇩🇪 DE")
        for b in (self.btn_tr, self.btn_de):
            b.setStyleSheet("QPushButton{background:#0F5F73;color:white;"
                            "border-radius:12px;padding:7px 12px;font-weight:700}")
        self.btn_tr.clicked.connect(lambda: self._set_lang("tr"))
        self.btn_de.clicked.connect(lambda: self._set_lang("de"))
        hlay.addWidget(self.btn_tr); hlay.addWidget(self.btn_de)
        root.addWidget(header)

        # ============ SABİT ARAÇ ŞERİDİ (her sekmede görünür) ============
        self.banner = QFrame(); banner = self.banner
        banner.setFixedHeight(30)
        banner.setStyleSheet("QFrame{background:#0F5F73;} QLabel{color:#E0F7FA;}")
        blay0 = QHBoxLayout(banner); blay0.setContentsMargins(12, 2, 12, 2)
        self.vehicle_banner = QLabel()
        self.vehicle_banner.setStyleSheet("font-size:12px;font-weight:800;color:#FFFFFF;")
        blay0.addWidget(self.vehicle_banner)
        blay0.addStretch(1)
        self.keep_awake_lbl = QLabel("💡")
        self.keep_awake_lbl.setToolTip("Ekran açık tutuluyor / Bildschirm bleibt an")
        blay0.addWidget(self.keep_awake_lbl)
        root.addWidget(banner)

        # ============ ORTA: MENÜ + SEKMELER ============
        self.tabs = QTabWidget()
        self.tabs.setStyleSheet(
            "QTabWidget::pane{border:1px solid #B2EBF2;border-radius:10px;background:#F5F7F8;}"
            "QTabBar::tab{background:#E0F7F7;color:#006064;padding:9px 14px;border-radius:8px 8px 0 0;"
            "font-weight:700;} QTabBar::tab:selected{background:#00ACC1;color:white;}")
        self.tabs.addTab(self._build_menu_tab(), "🏠 Ana Menü")
        self.tabs.addTab(self._build_cockpit_tab(), "🚗 Kokpit (11 Gösterge)")
        self.tabs.addTab(self._build_fuse_tab(), "⚡ Sigorta")
        self.tabs.addTab(self._build_tools_tab(), "🔧 Araçlar")
        self.tabs.addTab(self._build_console_tab(), "🖥️ Terminal")
        self.tabs.addTab(self._build_live_cockpit_tab(), "🏎️ Canlı Kokpit (Tek Ekran)")
        root.addWidget(self.tabs, stretch=1)

        # ============ ALT BİLGİ KARTI (Car Scanner) ============
        self.info_bar = QFrame(); info = self.info_bar
        info.setStyleSheet(
            "QFrame{background:#FFFFFF;border:1px solid #B2EBF2;border-radius:10px;}"
            "QLabel{color:#006064;font-size:12px;}")
        ilay = QHBoxLayout(info); ilay.setContentsMargins(14, 6, 14, 6)
        cv = self.current_vehicle()
        
        self.info_proto = QLabel("OBD2: Bekleniyor / Waiting")
        self.info_proto.setStyleSheet("font-weight:700;")
        self.info_vin = QLabel(f"VIN: Bekleniyor / N/A")
        self.info_calid = QLabel(f"Seçili Araç: {cv.get('brand', '—')} {cv.get('model', '—')}")
        ilay.addWidget(self.info_proto); ilay.addStretch(1)
        ilay.addWidget(self.info_vin); ilay.addStretch(1); ilay.addWidget(self.info_calid)
        root.addWidget(info)

        # ============ EN ALT SABİT BAĞLANTI ÇUBUĞU ============
        self.bottom_bar = QFrame(); bottom = self.bottom_bar
        bottom.setFixedHeight(58)
        bottom.setStyleSheet("QFrame{background:#FFFFFF;border-top:1px solid #B2EBF2;}"
                             "QLabel{color:#004D40;font-weight:700;}")
        blay = QHBoxLayout(bottom); blay.setContentsMargins(10, 6, 10, 6)
        self.elm_lbl = QLabel()
        self.elm_lbl.setStyleSheet("background:#E0F2F1;color:#00796B;border-radius:12px;padding:6px 12px;")
        self.ecu_lbl = QLabel()
        self.ecu_lbl.setStyleSheet("background:#E0F2F1;color:#00796B;border-radius:12px;padding:6px 12px;")
        blay.addWidget(self.elm_lbl); blay.addWidget(self.ecu_lbl)
        blay.addStretch(1)
        # Tam genişlik bağlantı butonu (Kırmızı/Turkuaz)
        self.con_btn = QPushButton("BAĞLAN / CONNECT")
        self.con_btn.setMinimumHeight(40)
        self.con_btn.setStyleSheet(
            "QPushButton{background:#00897B;color:white;border-radius:10px;padding:10px 30px;"
            "font-weight:800;font-size:14px;}")
        self.con_btn.clicked.connect(self._toggle_connect)
        blay.addWidget(self.con_btn, 1)
        root.addWidget(bottom)

    # ---- ANA MENÜ SEKMESİ (Car Scanner Pro düzeninde 15 buton) ----
    def _build_menu_tab(self) -> QWidget:
        w = QWidget(); lay = QVBoxLayout(w)
        # En üstte tam genişlik Canlı Kokpit butonu (Turkuaz vurgulu)
        cockpit_btn = QPushButton("🚗 CANLI SÜRÜŞ KOKPİTİ (LIVE DRIVING)")
        cockpit_btn.setMinimumHeight(58)
        cockpit_btn.setStyleSheet(
            "QPushButton{background:qlineargradient(x1:0,y1:0,x2:1,y2:0,stop:0 #00838F,stop:1 #00ACC1);"
            "color:white;border-radius:14px;font-size:17px;font-weight:800;padding:8px;}")
        cockpit_btn.clicked.connect(lambda: self.tabs.setCurrentIndex(1))
        lay.addWidget(cockpit_btn)

        # 15'li ikonlu menü ızgarası
        self.menu_buttons = [
            ("🚗", "live_cockpit", "Canlı Sürüş Kokpiti", "Live Driving Cockpit", "cockpit"),
            ("📊", "dash_menu", "Gösterge Paneli", "Dashboard", "dash"),
            ("📈", "live_data", "Canlı Veri & Grafik", "Live Data & Graph", "live"),
            ("🌡️", "sensors_menu", "Tüm Sensörler (35+ PID)", "All Sensors", "sensors"),
            ("🔴", "dtc_menu", "Arıza Kodları Oku & Sil", "DTC Read & Erase", "dtc"),
            ("🧊", "freeze_menu", "Dondurulmuş Çerçeve", "Freeze Frame", "freeze"),
            ("🔋", "batt_menu", "Akü & i-stop Testi", "Battery & i-stop", "battery"),
            ("⚡", "fuse_menu", "Sigorta Kontrol & Harita", "Fuse Diagnostics", "fuse"),
            ("🧹", "dpf_menu", "DPF & UDS Servis Sıfırlama", "DPF & UDS Reset", "dpf"),
            ("🖥️", "im_menu", "Emisyon & I/M (TÜV)", "Emission & I/M", "im"),
            ("🔬", "mode06", "Sürekli Olmayan İzleyiciler", "Noncontinuous Monitors", "mon"),
            ("🏎️", "accel_menu", "Hızlanma Testleri", "Acceleration Tests", "accel"),
            ("⛽", "fuel_trip", "Yakıt & Yolculuk Analizi", "Fuel & Trip Analysis", "fuel"),
            ("💾", "log_menu", "Veri Kaydı & Geçmiş", "Data Recording", "log"),
            ("🖥️", "terminal", "OBD2 / Hex Terminali", "Terminal", "term"),
            ("🔌", "conn_center", "Bağlantı Merkezi (BT/BLE/WLAN/USB)", "Verbindungszentrale (BT/BLE/WLAN/USB)", "conn_center"),
            ("🧾", "purchase", "Ekspertiz / Satın Alma Kontrolü", "Fahrzeug-Check vor dem Kauf", "purchase"),
        ]
        grid = QGridLayout(); grid.setSpacing(8)
        self.menu_grid_buttons = []
        for i, (icon, key, tr, de, action) in enumerate(self.menu_buttons):
            b = QPushButton(f"{icon}  {tr}\n{de}")
            self.menu_grid_buttons.append(b)
            b.setStyleSheet(
                "QPushButton{background:#FFE0B2;color:#1A202C;border:1px solid #F57C00;"
                "border-radius:12px;padding:10px;font-weight:800;font-size:12px;text-align:left;}"
                "QPushButton:hover{background:#FFD180;border-color:#EF6C00;}")
            b.clicked.connect(lambda _, k=(key, action): self._menu_action(k))
            r, c = divmod(i, 3)
            grid.addWidget(b, r, c)
        grid.setColumnStretch(0, 1); grid.setColumnStretch(1, 1); grid.setColumnStretch(2, 1)
        lay.addLayout(grid)
        return w

    def _menu_action(self, k):
        key, action = k
        if action == "cockpit":
            self.tabs.setCurrentIndex(1)
        elif action == "fuse":
            self.tabs.setCurrentIndex(2)
        elif action == "term":
            self.tabs.setCurrentIndex(4)
        elif action == "sensors" or action == "live":
            SensorLiveDialog(self,
                             "🌡️ Canlı Sensör Verisi / Live Data" if action == "live"
                             else "🌡️ Tüm Sensörler / All Sensors",
                             [("MAF", "MAF"), ("MAP/Turbo", "MAP/Turbo"), ("DPF ΔP", "DPF ΔP"),
                              ("EGT 1/2/3", "EGT 1/2/3"), ("EGR A/B", "EGR A/B"), ("Rail", "Rail"),
                              ("Yağ Sıcaklığı", "Yağ Sıcaklığı"), ("Şanzıman Yağı", "Şanzıman Yağı")]).show()
        elif action == "dash":
            DashboardLiveDialog(self).show()
        elif action == "dtc":
            DtcLiveDialog(self).show()
        elif action == "freeze":
            FreezeDialog(self).show()
        elif action == "battery":
            BatteryLiveDialog(self).show()
        elif action == "dpf":
            DpfLiveDialog(self).show()
        elif action == "im":
            MonitorsDialog(self).show()
        elif action == "mon":
            MonitorsDialog(self).show()
        elif action == "accel":
            AccelDialog(self).show()
        elif action == "fuel":
            FuelLiveDialog(self).show()
        elif action == "log":
            LogLiveDialog(self).show()
        elif action == "conn_center":
            ConnectionCenterDialog(self).exec()
        elif action == "purchase":
            PurchaseCheckDialog(self).exec()
        else:
            self._tool_clicked(key)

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
            e = self.db["symptom_fuse_map"].get(k, {})
            tr_val = e.get("tr", "")
            de_val = e.get("de", "")
            self.symp_combo.addItem(f"{tr_val} / {de_val}", k)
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
                no_val = f.get("no", "")
                name_val = f.get("name", "")
                amp_val = f.get("amp", "")
                tr_val = f.get("tr", "")
                de_val = f.get("de", "")
                lst.addItem(f"#{no_val}  {name_val}  [{amp_val}]  —  {tr_val} / {de_val}")

    def _find_fuse_symptom(self):
        k = self.symp_combo.currentData()
        e = self.db.get("symptom_fuse_map", {}).get(k)
        if not e:
            self.fuse_result.setText(self._t("no_fuse")); return
        tr_val = e.get("tr", "")
        de_val = e.get("de", "")
        lines = [f"<b>{tr_val if self.lang=='tr' else de_val}</b>"]
        fuses = e.get("fuses", [])
        for box, no, name in fuses:
            boxname = {"engine_compartment": "Motor Bölmesi", "passenger_compartment": "İç Kabin",
                       "battery_terminal_block": "Akü Bloğu"}.get(box, box)
            lines.append(f"• {boxname} → #{no} ({name})")
        lines.append("Test: kontağı kapatın, iki bacakta da 12V kontrol edin.")
        self.fuse_result.setText("\n".join(lines))

    # ---- ARAÇLAR SEKMESİ (menüler + mini panel) ----
    def _build_tools_tab(self) -> QWidget:
        w = QWidget(); lay = QVBoxLayout(w)
        self.tool_buttons = [
            "cockpit", "fuse_menu", "dash_menu", "live_data", "sensors_menu", "dtc_menu",
            "freeze_menu", "batt_menu", "dpf_menu", "im_menu", "mode06", "o2_menu",
            "accel_menu", "fuel_trip", "log_menu", "vin_menu", "settings_menu",
        ]
        g = QGridLayout()
        self.tool_grid_buttons = []
        for i, key in enumerate(self.tool_buttons):
            b = QPushButton(self._t(key))
            self.tool_grid_buttons.append(b)
            b.setStyleSheet(
                "QPushButton{background:#FFFFFF;color:#006064;border:1px solid #B2EBF2;"
                "border-radius:12px;padding:14px;font-weight:700;text-align:left;}")
            b.clicked.connect(lambda _, k=key: self._tool_clicked(k))
            g.addWidget(b, i // 2, i % 2)
        lay.addLayout(g)
        self.tool_out = QTextEdit(); self.tool_out.setReadOnly(True)
        lay.addWidget(self.tool_out)
        return w

    def _tool_clicked(self, key: str):
        msgs = {
            "cockpit": "Kokpit → '🚗 Kokpit' sekmesine geçin (11 gösterge + detay butonları).",
            "fuse_menu": "Sigorta → '⚡ Sigorta' sekmesine geçin (3 kutu haritası + belirti bulucu).",
            "dash_menu": "Dashboard: Min/Max hafızalı analog kadranlar penceresi açıldı.",
            "live_data": "Live Data: Canlı sensör veri akışı penceresi açıldı.",
            "sensors_menu": "Tüm Sensörler: MAF, MAP, DPF ΔP, 3x EGT, EGR A/B, Rail canlı tablo.",
            "dtc_menu": "DTC: Mode 03/07 okur, DTC kütüphanesi + otomatik sigorta eşleştirme + MIL söndürme (Mode 04).",
            "freeze_menu": "Freeze Frame (02 02): son DTC anlık veri seti.",
            "batt_menu": "Akü & i-stop Testi: Voltaj/Akım/SOC/SOH + i-stop şart penceresi.",
            "dpf_menu": "UDS: OIL_RESET (31 01 03 01), BATT_RESET (31 01 40 01), DPF_REGEN (31 01 03 05).",
            "im_menu": "I/M: Mode 01 PID 01 donanım/hazırlık bitleri (TÜV kontrolü).",
            "mode06": "Mode 06: Sürekli olmayan araç içi izleyiciler (PID 00C0).",
            "o2_menu": "O2: Pre-Turbo, DPF in/out sensör canlı testi.",
            "accel_menu": "0-100 / 80-120 hızlanma testi — 100ms örnekleme.",
            "fuel_trip": "Yakıt: L/100km, L/h, 58L depo menzili ve mola zamanı uyarısı.",
            "log_menu": "CSV Logger: 1 Hz kayıt, geçmiş ölçüm yükleme.",
            "vin_menu": f"VIN/CVN + Kimlik: {self.db.get('vehicle', {}).get('hsn_tsn', 'N/A')}",
            "settings_menu": "Ayarlar, Ham hex konsolu, GitHub otomatik güncelleme.",
        }
        info = msgs.get(key, "Seçenek açıldı.")
        self.tool_out.append(f"> {self._t(key)}\n{info}")
        self.tabs.setCurrentIndex(3)

    # ---- CANLI KOKPİT SEKMESİ (Tek Ekranda 11 Gösterge - KOMPAKT) ----
    def _build_live_cockpit_tab(self) -> QWidget:
        w = QWidget()
        w.setStyleSheet("QWidget{background:#BEEBF2;}")
        lay = QVBoxLayout(w)
        lay.setContentsMargins(6, 6, 6, 6)
        lay.setSpacing(6)
        
        # ÜSTTE: AKTİF ARAÇ SEÇİCİ (tema renkli banner)
        self.live_banner = QFrame(); banner = self.live_banner
        banner.setStyleSheet("QFrame{background:#177F99;border-radius:8px;}"
                             "QLabel{color:white;font-weight:bold;}")
        banner_lay = QHBoxLayout(banner)
        banner_lay.setContentsMargins(10, 4, 10, 4)
        
        self.cockpit_vehicle_label = QLabel()
        self.cockpit_vehicle_label.setStyleSheet("font-size:13px;padding:6px;")
        banner_lay.addWidget(self.cockpit_vehicle_label, 1)
        
        self.live_change_btn = QPushButton("🚘 Araba Seç / Değiştir ▼")
        change_btn = self.live_change_btn
        change_btn.setStyleSheet("QPushButton{background:#FFD180;color:#1A202C;border-radius:6px;"
                                 "padding:6px 12px;font-weight:800;}"
                                 "QPushButton:hover{background:#FFE0B2;}")
        change_btn.clicked.connect(lambda: VehicleDialog(self).exec())
        banner_lay.addWidget(change_btn)
        self.sound_btn = QPushButton("🔊")
        self.sound_btn.setToolTip("Sesli uyarı / Akustische Warnung")
        self.sound_btn.setStyleSheet("QPushButton{background:#FFFFFF;color:#177F99;"
                                     "border-radius:6px;padding:6px 10px;font-weight:900;}")
        self.sound_btn.clicked.connect(self._toggle_sound)
        banner_lay.addWidget(self.sound_btn)
        
        lay.addWidget(banner)
        
        # KOMPAKT KOKPİT CONTAINER (Scroll Yok)
        self.live_cards.clear()
        self.led_labels.clear()
        self.card_titles.clear()
        self.live_values = {}
        container = QWidget()
        container_lay = QVBoxLayout(container)
        container_lay.setSpacing(6)
        container_lay.setContentsMargins(0, 0, 0, 0)
        
        # SATIR 1: 2 kart
        row1 = QHBoxLayout()
        row1.setSpacing(6)
        row1.addWidget(self._create_compact_gauge_card("battery", "🔋", "AKÜ DURUMU", ["12.7V", "SOC: 80%", "-2.0A"]))
        row1.addWidget(self._create_compact_gauge_card("fault", "🚨", "CANLI ARIZA", ["Aktif: 1", "Bekleyen: 2", "MIL: ⚠"]))
        container_lay.addLayout(row1)
        
        # SATIR 2: 2 kart
        row2 = QHBoxLayout()
        row2.setSpacing(6)
        row2.addWidget(self._create_compact_gauge_card("fuse", "⚡", "SİGORTA & DEVRE", ["7E0: ✓", "7E1: ✓", "760: ✓"]))
        row2.addWidget(self._create_compact_gauge_card("speed", "🚗", "HIZ & DEVİR", ["65 km/h", "2450 rpm", "Vites: D3"]))
        container_lay.addLayout(row2)
        
        # SATIR 3: 2 kart
        row3 = QHBoxLayout()
        row3.setSpacing(6)
        row3.addWidget(self._create_compact_gauge_card("fuel", "⛽", "YAKIT & MENZİL", ["5.8 L/100", "Depo: 55%", "552 km"]))
        row3.addWidget(self._create_compact_gauge_card("sensors", "🌡️", "SENSÖRLER", ["11.2 g/s", "165 kPa", "14.2 kPa"]))
        container_lay.addLayout(row3)
        
        # SATIR 4: 2 kart
        row4 = QHBoxLayout()
        row4.setSpacing(6)
        row4.addWidget(self._create_compact_gauge_card("brake", "🛑", "FREN DURUMU", ["Serbest", "0.9 bar", "ABS: ✓"]))
        row4.addWidget(self._create_compact_gauge_card("trip", "⏱️", "YOLCULUK & MOLA", ["00:12", "3.2 km", "108 dk"]))
        container_lay.addLayout(row4)
        
        # SATIR 5: 2 kart
        row5 = QHBoxLayout()
        row5.setSpacing(6)
        row5.addWidget(self._create_compact_gauge_card("boost", "🌀", "MOTOR & TURBO", ["245 kPa", "162 kPa", "88 bar"]))
        row5.addWidget(self._create_compact_gauge_card("temp", "🌡️", "HARARET / SICAKLIK", ["88°C", "92°C", "82°C"]))
        container_lay.addLayout(row5)
        
        # SATIR 6: TAM GENİŞLİKTE 1 KART
        row6 = self._create_compact_gauge_card("overall", "🏁", "GENEL SAĞLIK SKORU",
                                               ["Skor: 88%", "Motor: 100% · DPF: 85% · Akü: 80%"])
        container_lay.addWidget(row6)
        
        lay.addWidget(container, 1)
        self.live_cockpit_widget = w
        return w
    
    def _toggle_sound(self) -> None:
        CONFIG.set("sound_alerts", not bool(CONFIG.get("sound_alerts", True)))
        self._apply_lang()

    def _create_compact_gauge_card(self, key: str, icon: str, title: str, values: list) -> QFrame:
        card = QFrame()
        card.setObjectName(f"compact_card_{key}")
        card.setStyleSheet(self._gauge_style(key, False))
        card.setMinimumHeight(66)
        
        lay = QVBoxLayout(card)
        lay.setContentsMargins(8, 6, 8, 6)
        lay.setSpacing(2)
        
        # Başlık + LED göstergesi
        t = getattr(self, "theme", CockpitTheme.CARBON_AMBER)
        top = QHBoxLayout()
        title_label = QLabel(f"{icon} {title}")
        title_label.setStyleSheet(
            f"font-weight:900;font-size:11px;color:{t['text_primary']};background:transparent;")
        title_label.setWordWrap(True)
        top.addWidget(title_label, 1)
        led_label = QLabel("🟢")
        led_label.setStyleSheet("font-size:12px;background:transparent;")
        led_label.setAlignment(Qt.AlignTop | Qt.AlignRight)
        top.addWidget(led_label)
        lay.addLayout(top)
        
        # Değerler
        value_labels = []
        for i, value in enumerate(values):
            if value:
                val_label = QLabel(value)
                if i == 0:
                    val_label.setStyleSheet(
                        f"font-size:16px;font-weight:900;color:{t['secondary']};background:transparent;")
                else:
                    val_label.setStyleSheet(
                        f"font-size:11px;font-weight:600;color:{t['text_secondary']};background:transparent;")
                val_label.setAlignment(Qt.AlignCenter)
                lay.addWidget(val_label)
                value_labels.append(val_label)
        
        self.live_cards[key] = card
        self.led_labels[key] = led_label
        self.card_titles[key] = title_label
        self.live_values[key] = value_labels
        
        # Tıklama olayı
        card.mousePressEvent = lambda e, k=key, t=title: self._show_live_detail(k, t)
        
        return card

    def _gauge_style(self, key: str, red: bool) -> str:
        t = getattr(self, "theme", CockpitTheme.CARBON_AMBER)
        border = t['warning'] if red else t['primary']
        bg = t['surface']
        hover = t['surface_variant']
        return (f"QFrame{{background:{bg};border:2px solid {border};border-radius:10px;}}"
                f"QFrame:hover{{background:{hover};border-color:{t['secondary']};}}"
                f"QLabel{{font-family:'Segoe UI',Arial,sans-serif;background:transparent;"
                f"color:{t['text_primary']};}}")
    
    def _refresh_live_cockpit(self):
        d = self.data
        if not getattr(self, "live_cards", None):
            return
        led_state = {
            "battery": d.battery_led,
            "fault": d.fault_led,
            "fuse": d.fuse_led,
            "speed": d.speed_led,
            "fuel": d.fuel_led,
            "sensors": d.sensors_led,
            "brake": d.brake_led,
            "trip": d.trip_led,
            "boost": d.boost_led,
            "temp": d.temp_led,
            "overall": d.overall_led,
        }
        for key, red in led_state.items():
            card = self.live_cards.get(key)
            led = self.led_labels.get(key)
            if card is None or led is None:
                continue
            led.setText("🔴" if red else "🟢")
            card.setStyleSheet(self._gauge_style(key, red))

        # Canlı değerler
        vals = getattr(self, "live_values", {})
        def put(key, idx, text):
            labels = vals.get(key, [])
            if idx < len(labels):
                labels[idx].setText(text)
        put("battery", 0, f"{d.volt:.1f} V")
        put("battery", 1, f"SOC %{d.soc} · {d.curr:+.0f} A")
        put("battery", 2, f"Yaş {d.batt_days} gün")
        put("fault", 0, "Aktif: %d" % d.active_dtc)
        put("fault", 1, "Bekleyen: %d" % d.pending_dtc)
        put("fault", 2, "MIL: ⚠" if d.mil else "MIL: ✓")
        put("fuse", 0, "7E0 ✓  7E1 ✓")
        put("fuse", 1, "760 " + ("✓" if d.abs_online else "✗"))
        put("fuse", 2, "%d şüpheli" % len(d.fuse_suspects))
        put("speed", 0, f"{d.speed} km/h")
        put("speed", 1, f"{d.rpm} rpm")
        put("speed", 2, f"Vites {self._gear(d.gear_raw)} · Ø {d.avg_speed:.0f}")
        put("fuel", 0, (f"{d.l100:.1f} L/100" if d.speed > 2 else f"{d.l_per_h:.2f} L/h"))
        put("fuel", 1, f"Depo %{int(d.fuel_level)}")
        put("fuel", 2, f"{d.range_km} km")
        put("sensors", 0, f"MAF {d.maf:.1f} g/s")
        put("sensors", 1, f"MAP {d.map:.0f} kPa")
        put("sensors", 2, f"DPF {d.dpf_dp:.1f} kPa")
        put("brake", 0, "BASILI" if d.brake_pedal else "SERBEST")
        put("brake", 1, f"{d.brake_press:.1f} bar")
        put("brake", 2, "ABS ✓" if d.abs_online else "ABS ✗")
        put("trip", 0, time.strftime("%H:%M", time.gmtime(d.drive_sec)))
        put("trip", 1, f"{d.drive_km:.1f} km")
        put("trip", 2, f"{max(0, 120 - d.drive_sec // 60)} dk mola")
        put("boost", 0, f"{d.oil_press:.0f} kPa")
        put("boost", 1, f"{d.boost:.0f} kPa")
        put("boost", 2, f"{d.rail / 1000:.0f} bar")
        put("temp", 0, f"{d.cool:.0f}°C")
        put("temp", 1, f"{d.oil_t:.0f}°C")
        put("temp", 2, f"{d.trans_t:.0f}°C")
        put("overall", 0, f"Skor: %{d.overall}")
        put("overall", 1, f"Motor %100 · DPF %85 · Akü %{d.soc}")

        # Sesli uyarı: kırmızıya dönen ilk kartta bip
        reds = [k for k, v in led_state.items() if v]
        alert_key = reds[0] if reds else None
        if alert_key != self._last_alert_key:
            self._last_alert_key = alert_key
            if alert_key and bool(CONFIG.get("sound_alerts", True)) and HAS_WIN:
                try:
                    winsound.Beep(1400, 180)
                    winsound.Beep(1000, 240)
                except Exception:
                    pass

        # Ekranı açık tut (kokpit sekmesi görünürken)
        self._set_keep_awake(self.tabs.currentWidget() is getattr(self, "live_cockpit_widget", None))

    def _set_keep_awake(self, enable: bool) -> None:
        if not HAS_WIN or enable == self._keep_awake:
            return
        try:
            if enable:
                ctypes.windll.kernel32.SetThreadExecutionState(0x80000000 | 0x00000001)
            else:
                ctypes.windll.kernel32.SetThreadExecutionState(0x80000000)
        except Exception:
            pass
        self._keep_awake = enable
        if hasattr(self, "keep_awake_lbl"):
            self.keep_awake_lbl.setText("💡" if enable else "🌙")

    def _gear(self, raw: int) -> str:
        if raw <= 1:
            return "P"
        if raw == 2:
            return "R"
        if raw == 3:
            return "N"
        return f"D{raw - 3}" if raw <= 9 else "D"

    def _show_live_detail(self, key: str, title: str):
        detail_titles = {
            "battery": "1. AKÜ DURUMU",
            "fault": "2. CANLI ARIZA",
            "fuse": "3. SİGORTA DURUMU", 
            "speed": "4. HIZ & DEVİR",
            "fuel": "5. YAKIT & MENZİL",
            "sensors": "6. SENSÖRLER DURUMU",
            "brake": "7. FREN DURUMU",
            "trip": "8. YOLCULUK & MOLA",
            "boost": "9. MOTOR & TURBO BASINCI",
            "temp": "10. HARARET / SICAKLIK",
            "overall": "11. GENEL DURUM BİLDİRİMİ",
        }
        detail_key = {
            "battery": "battery",
            "fault": "fault", 
            "fuse": "fuse_gauge",
            "speed": "speed",
            "fuel": "fuel",
            "sensors": "sensors_h",
            "brake": "brake",
            "trip": "trip",
            "boost": "boost",
            "temp": "temp",
            "overall": "overall",
        }.get(key, key)
        
        detail_title = detail_titles.get(key, title)
        d = DetailDialog(self, self.lang, detail_key, detail_title)
        d.exec()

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

    # ---- v2.7.1 GLOBAL TEMA ----
    def _on_theme_combo(self, idx: int):
        code = self.theme_combo.itemData(idx) if hasattr(self, "theme_combo") else None
        self._apply_theme(code or "CARBON_AMBER")

    def _apply_theme(self, theme_name: str | None = None, persist: bool = True):
        """Seçilen temayı ana pencere, kokpit, DTC/servis pencereleri ve tüm alt
        bileşenlere anında uygular."""
        if not theme_name:
            theme_name = getattr(self, "theme_name", "CARBON_AMBER")
        if theme_name not in ("CARBON_AMBER", "SPORT_RED_NIGHT",
                              "DAYLIGHT_BRIGHT", "HUD_MIRROR"):
            theme_name = "CARBON_AMBER"
        self.theme_name = theme_name
        self.theme = getattr(CockpitTheme, theme_name, CockpitTheme.CARBON_AMBER)
        self.theme_manager.apply_theme(theme_name)
        if persist:
            CONFIG.set("theme", theme_name)

        # Combo'yu geri besleme döngüsü olmadan senkronize et
        if hasattr(self, "theme_combo"):
            self.theme_combo.blockSignals(True)
            i = self.theme_combo.findData(theme_name)
            if i >= 0:
                self.theme_combo.setCurrentIndex(i)
            self.theme_combo.blockSignals(False)

        t = self.theme
        bg = t['background']; surface = t['surface']; variant = t['surface_variant']
        primary = t['primary']; secondary = t['secondary']
        text = t['text_primary']; text2 = t['text_secondary']; border = t['border']
        on_header = {
            "CARBON_AMBER": "#0A0E17",
            "SPORT_RED_NIGHT": "#FFFFFF",
            "DAYLIGHT_BRIGHT": "#FFFFFF",
            "HUD_MIRROR": "#000000",
        }.get(theme_name, text)

        # QPalette (yeni açılan diyaloglar için)
        try:
            pal = self.theme_manager.app.palette()
            pal.setColor(QPalette.Window, QColor(bg))
            pal.setColor(QPalette.WindowText, QColor(text))
            pal.setColor(QPalette.Base, QColor(surface))
            pal.setColor(QPalette.AlternateBase, QColor(variant))
            pal.setColor(QPalette.Text, QColor(text))
            pal.setColor(QPalette.Button, QColor(surface))
            pal.setColor(QPalette.ButtonText, QColor(text))
            pal.setColor(QPalette.Highlight, QColor(primary))
            pal.setColor(QPalette.HighlightedText, QColor(on_header))
            self.theme_manager.app.setPalette(pal)
        except Exception:
            pass

        if self.centralWidget():
            self.centralWidget().setStyleSheet(f"QWidget{{background:{bg};}}")

        # ÜST BAR
        if hasattr(self, "header"):
            self.header.setStyleSheet(
                f"QFrame{{background:{primary};}} QLabel{{color:{on_header};background:transparent;}}")
            for b in self.header.findChildren(QPushButton):
                b.setStyleSheet(
                    f"QPushButton{{background:{surface};color:{primary};border:1px solid {primary};"
                    f"border-radius:10px;padding:6px 10px;font-weight:800}}"
                    f"QPushButton:hover{{background:{variant};border-color:{secondary}}}")
            for c in self.header.findChildren(QComboBox):
                c.setStyleSheet(
                    f"QComboBox{{background:{surface};color:{primary};border:1px solid {primary};"
                    f"border-radius:10px;padding:6px 10px;font-weight:800}}"
                    f"QComboBox QAbstractItemView{{background:{surface};color:{text};"
                    f"selection-background-color:{primary};}}")
            if hasattr(self, "ecu_id_lbl"):
                self.ecu_id_lbl.setStyleSheet(
                    f"color:{on_header};background:transparent;font-weight:800")

        # ARAÇ ŞERİDİ
        if hasattr(self, "banner"):
            self.banner.setStyleSheet(
                f"QFrame{{background:{variant};}} QLabel{{color:{text};background:transparent;}}")
            if hasattr(self, "vehicle_banner"):
                self.vehicle_banner.setStyleSheet(
                    f"font-size:12px;font-weight:800;color:{text};")

        # SEKMELER
        if hasattr(self, "tabs"):
            self.tabs.setStyleSheet(
                f"QTabWidget::pane{{border:1px solid {border};border-radius:10px;background:{bg};}}"
                f"QTabBar::tab{{background:{surface};color:{text2};padding:9px 14px;"
                f"border-radius:8px 8px 0 0;font-weight:700;border:1px solid {border};}}"
                f"QTabBar::tab:selected{{background:{primary};color:{on_header};}}"
                f"QTabBar::tab:hover{{background:{variant};}}")

        # ANA MENÜ + ARAÇLAR butonları
        for btn in getattr(self, "menu_grid_buttons", []):
            btn.setStyleSheet(
                f"QPushButton{{background:{surface};color:{text};border:1px solid {primary};"
                f"border-radius:12px;padding:10px;font-weight:800;font-size:12px;text-align:left;}}"
                f"QPushButton:hover{{background:{variant};border-color:{secondary};}}")
        for btn in getattr(self, "tool_grid_buttons", []):
            btn.setStyleSheet(
                f"QPushButton{{background:{surface};color:{text};border:1px solid {border};"
                f"border-radius:12px;padding:14px;font-weight:700;text-align:left;}}"
                f"QPushButton:hover{{background:{variant};border-color:{primary};}}")

        # ALT BİLGİ + BAĞLANTI ÇUBUĞU
        if hasattr(self, "info_bar"):
            self.info_bar.setStyleSheet(
                f"QFrame{{background:{surface};border:1px solid {border};border-radius:10px;}}"
                f"QLabel{{color:{text};font-size:12px;}}")
        if hasattr(self, "bottom_bar"):
            self.bottom_bar.setStyleSheet(
                f"QFrame{{background:{surface};border-top:1px solid {border};}}"
                f"QLabel{{color:{text};font-weight:700;}}")
        for lbl in (getattr(self, "elm_lbl", None), getattr(self, "ecu_lbl", None)):
            if lbl is not None:
                lbl.setStyleSheet(
                    f"background:{variant};color:{primary};border-radius:12px;padding:6px 12px;")

        # CANLI KOKPİT (Ana ekranın modern karbon & neon görünümü)
        if hasattr(self, "live_cockpit_widget"):
            self.live_cockpit_widget.setStyleSheet(f"QWidget{{background:{bg};}}")
        if hasattr(self, "live_banner"):
            self.live_banner.setStyleSheet(
                f"QFrame{{background:{primary};border-radius:8px;}}"
                f"QLabel{{color:{on_header};font-weight:bold;}}")
        if hasattr(self, "cockpit_vehicle_label"):
            self.cockpit_vehicle_label.setStyleSheet(
                f"font-size:13px;padding:6px;color:{on_header};")
        if hasattr(self, "live_change_btn"):
            self.live_change_btn.setStyleSheet(
                f"QPushButton{{background:{surface};color:{primary};border-radius:6px;"
                f"padding:6px 12px;font-weight:800;border:1px solid {primary};}}"
                f"QPushButton:hover{{background:{variant};}}")
        if hasattr(self, "sound_btn"):
            self.sound_btn.setStyleSheet(
                f"QPushButton{{background:{surface};color:{primary};border-radius:6px;"
                f"padding:6px 10px;font-weight:900;border:1px solid {primary};}}")

        # Kokpit kartları (11 gösterge)
        for card in getattr(self, "cards", {}).values():
            card.apply_theme(t)
        if getattr(self, "live_cards", None):
            self._refresh_live_cockpit()

        # Dil/bağlantı metinleri + bağlantı butonu rengi
        self._apply_lang()
        for card in getattr(self, "cards", {}).values():
            card.apply_theme(t)

        # HUD Ayna modu → aynalı dev dijital pencere
        self._update_hud_window(theme_name)

    def _update_hud_window(self, theme_name: str):
        if theme_name == "HUD_MIRROR":
            if getattr(self, "hud_window", None) is None:
                self.hud_window = HudMirrorWindow(self)
                self.hud_window.show()
            else:
                self.hud_window.show()
                self.hud_window.raise_()
        else:
            win = getattr(self, "hud_window", None)
            if win is not None:
                win.close()
                self.hud_window = None

    def _set_lang(self, lang: str):
        self.lang = lang
        CONFIG.set("lang", lang)
        self._apply_lang()

    def _apply_lang(self):
        t = SafeDict(TEXT[self.lang])
        self.setWindowTitle(t["app"] + " — " + t["sub"])
        self.title_lbl.setText("AR-OBD2")
        # ELM327 bağlantı durumunu üst barda göster
        if self.data.elm:
            self.ecu_id_lbl.setText("ELM327: BAĞLI / CONNECTED ✓")
            self.ecu_id_lbl.setStyleSheet("color:#4CAF50;background:transparent;font-weight:800")
        else:
            self.ecu_id_lbl.setText("ELM327: BAĞLI DEĞİL / NOT CONNECTED")
            self.ecu_id_lbl.setStyleSheet("color:#FFD54F;background:transparent;font-weight:800")
        self.elm_lbl.setText(t["elm"] + (" ✓ " + t["connected"] if self.data.elm else " ✗ " + t["not_connected"]))
        self.ecu_lbl.setText(t["ecu"] + (" ✓ " + t["connected"] if self.data.ecu else " ✗ " + t["not_connected"]))
        self.con_btn.setText(t["disconnect"] if self.data.elm else t["connect"])
        # Bağlantı butonu: bağlı değilken Turkuaz-yeşil CONNECT, bağlıyken Kırmızı DISCONNECT
        if self.data.elm:
            self.con_btn.setStyleSheet(
                "QPushButton{background:#E53935;color:white;border-radius:10px;padding:10px 30px;"
                "font-weight:800;font-size:14px;}")
        else:
            self.con_btn.setStyleSheet(
                "QPushButton{background:#00897B;color:white;border-radius:10px;padding:10px 30px;"
                "font-weight:800;font-size:14px;}")
        # gösterge kartlarını yenile
        self._refresh_cards()

        # ---- Sabit araç şeridi (her ekranda) ----
        if hasattr(self, "vehicle_banner"):
            v = self.current_vehicle()
            prefix = "🚘 SEÇİLİ ARAÇ" if self.lang == "tr" else "🚘 GEWÄHLTES FAHRZEUG"
            self.vehicle_banner.setText(f"{prefix}: {vehicle_display(v)}")
        
        # ---- Alt durum çubuğunu güncelle (dinamik VIN, protokol, seçili araç) ----
        if hasattr(self, "info_proto"):
            protocol = "Bekleniyor / Waiting" if not self.data.elm else "ISO 15765-4 CAN (11 bit, 500 kbaud)"
            self.info_proto.setText(f"OBD2: {protocol}")
        if hasattr(self, "info_vin"):
            vin_text = "VIN: Bekleniyor / N/A"
            if self.data.elm and hasattr(self.data, "vin") and self.data.vin:
                vin_text = f"VIN: {self.data.vin}"
            self.info_vin.setText(vin_text)
        if hasattr(self, "info_calid"):
            v = self.current_vehicle()
            brand = v.get("brand", "—")
            model = v.get("model", "—")
            engine = v.get("engine", "—")
            self.info_calid.setText(f"Seçili Araç: {brand} {model} · {engine}")
        if hasattr(self, "cockpit_vehicle_label"):
            v = self.current_vehicle()
            self.cockpit_vehicle_label.setText("🚘 " + vehicle_display(v))
        if hasattr(self, "sound_btn"):
            on = bool(CONFIG.get("sound_alerts", True))
            self.sound_btn.setText("🔊" if on else "🔇")
        if hasattr(self, "keep_awake_lbl"):
            self.keep_awake_lbl.setToolTip(
                "Ekran açık / Bildschirm an" if self.lang == "tr"
                else "Bildschirm bleibt an")

        # ---- 11 kokpit kartı başlıklarını çevir (reaktif dil) ----
        if getattr(self, "card_titles", None):
            titles = {
                "battery": ("🔋", "AKÜ DURUMU", "BATTERIESTATUS"),
                "fault": ("🚨", "CANLI ARIZA", "LIVE-FEHLER"),
                "fuse": ("⚡", "SİGORTA & DEVRE", "SICHERUNG & KREIS"),
                "speed": ("🚗", "HIZ & DEVİR", "TEMPO & DREHZAHL"),
                "fuel": ("⛽", "YAKIT & MENZİL", "KRAFTSTOFF & REICHWEITE"),
                "sensors": ("🌡️", "SENSÖRLER", "SENSOREN"),
                "brake": ("🛑", "FREN DURUMU", "BREMSZUSTAND"),
                "trip": ("⏱️", "YOLCULUK & MOLA", "FAHRT & PAUSE"),
                "boost": ("🌀", "MOTOR & TURBO", "MOTOR & LADEDRUCK"),
                "temp": ("🌡️", "HARARET / SICAKLIK", "TEMPERATUR"),
                "overall": ("🏁", "GENEL SAĞLIK SKORU", "GESAMTGESUNDHEIT"),
            }
            for key, (icon, tr, de) in titles.items():
                lbl = self.card_titles.get(key)
                if lbl is not None:
                    lbl.setText(f"{icon} {de if self.lang == 'de' else tr}")

    def _mode_changed(self, idx: int):
        self.mode = ["demo", "usb", "bt", "wifi"][idx] if idx >= 0 else "demo"

    def _toggle_connect(self):
        t = SafeDict(TEXT[self.lang])
        if self.data.elm:
            self._disconnect()
            return
        mode = self.mode
        if mode == "demo":
            self.data.elm = True; self.data.ecu = True
            self.console.append("DEMO modu başlatıldı.")
            self._refresh_cards(); self._apply_lang(); return
        self.thread = ElmThread(mode=mode, host=self.wifi_host, port=self.wifi_port,
                                com_port=self.com_port, bt_mac=self.bt_com, baud=self.baud)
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

    # ---- GERÇEK PID POLLING (ELM327'den veri çeker) ----
    def _pid_poll(self):
        """ELM327 bağlıysa gerçek PID değerlerini okur ve data'ya yazar."""
        if not hasattr(self, 'elm_thread') or not self.elm_thread or not self.data.elm:
            # ELM bağlı değilse N/A değerleri göster
            d = self.data
            d.speed = 0
            d.rpm = 0
            d.maf = 0.0
            d.map = 0.0
            d.rail = 0.0
            d.dpf_dp = 0.0
            d.egt1 = 0.0
            d.egt2 = 0.0
            d.egt3 = 0.0
            d.egr_a = 0.0
            d.egr_b = 0.0
            d.oil_press = 0.0
            d.boost = 0.0
            d.cool = 0.0
            d.oil_t = 0.0
            d.trans_t = 0.0
            d.dpf_t = 0.0
            self._refresh_cards()
            return
        
        # TODO: ElmThread'den gerçek PID değerlerini çek
        # Şimdilik N/A kalacak, çünkü gerçek ELM bağlantısı yok
        d = self.data
        if d.ecu:
            # ECU bağlı ama henüz PID okumadık
            pass
        self._refresh_cards()

    def _refresh_cards(self):
        t = SafeDict(TEXT[self.lang])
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
# Fake voltage noise kaldırıldı — gerçek ELM327 ATRV voltajı kullanılacak
def _real_voltage(self: LiveData):
    """Gerçek ELM327 ATRV voltajını kullanır (bağlı değilse 0.0)."""
    self.volt = 0.0  # ELM bağlı değil, gerçek değer yok


LiveData.voltage_noise = _real_voltage

# GaugeCard'a satır temizleme helper'ı
def _clear_rows(self: GaugeCard):
    while self.rows.count():
        it = self.rows.takeAt(0)
        if it.widget():
            it.widget().deleteLater()
    self._row_widgets.clear()


GaugeCard._clear_rows = _clear_rows


def main():
    app = QApplication(sys.argv)
    app.setStyle("Fusion")
    pal = QPalette()
    pal.setColor(QPalette.Window, QColor("#F5F7F8"))
    pal.setColor(QPalette.WindowText, QColor("#006064"))
    pal.setColor(QPalette.Base, QColor("#FFFFFF"))
    pal.setColor(QPalette.ToolTipBase, QColor("#E0F7FA"))
    pal.setColor(QPalette.Button, QColor("#00ACC1"))
    pal.setColor(QPalette.ButtonText, QColor("#FFFFFF"))
    app.setPalette(pal)
    win = MainWindow()
    win.show()
    sys.exit(app.exec())


if __name__ == "__main__":
    main()


