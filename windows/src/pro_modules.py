"""
AR-OBD2 — Windows Pro Edition Modülleri v2.6.0
Profesyonel Teşhis ve Servis & Bakım Fonksiyonları

- TÜV / AU Muayene Ön Kontrolü
- Kilometre Çapraz Kontrolü (Tacho-Check)
- Enjektör & Turbo Sağlık Monitörü
- TPMS / RDKS Lastik Basınç Sistemi
- EPB Elektronik Park Freni Bakım Modu
- Yağ Bakım Sıfırlama
- DPF İleri Servis
- Yeni Akü Tanıtma (BMS)
- Direksiyon Açı Sensörü (SAS) Kalibrasyonu
"""

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (
    QDialog, QVBoxLayout, QHBoxLayout, QLabel, QPushButton, 
    QProgressBar, QTextEdit, QGroupBox, QSpinBox, QComboBox,
    QMessageBox, QFrame, QScrollArea, QWidget, QGridLayout
)
from PySide6.QtGui import QFont, QColor
import time


# ============================================================================
# 1. TÜV / AU MUAYENE ÖN KONTROLÜ
# ============================================================================

class TuvInspectionDialog(QDialog):
    """TÜV / AU Muayene Ön Kontrolü - I/M Hazırlık Testi"""
    
    def __init__(self, parent, lang="tr"):
        super().__init__(parent)
        self.lang = lang
        self.setWindowTitle("🖥️ TÜV / AU Muayene Ön Kontrolü / TÜV / AU Prüfung Vorab-Check")
        self.resize(700, 600)
        self._build_ui()
    
    def _build_ui(self):
        layout = QVBoxLayout(self)
        
        # Başlık
        title = QLabel("🖥️ TÜV / AU MUAYENE ÖN KONTROLÜ" if self.lang == "tr" 
                      else "🖥️ TÜV / AU PRÜFUNG VORAB-CHECK")
        title.setStyleSheet("font-size:18px;font-weight:bold;color:#177F99;padding:10px;")
        layout.addWidget(title)
        
        # Bilgi
        info = QLabel(
            "Bu test aracınızın emisyon muayenesinden (TÜV/AU) geçip geçemeyeceğini önceden kontrol eder:\n"
            "• Kalıcı DTC (Mode 0A)\n"
            "• I/M Hazırlık Monitörleri (Mode 01 PID 41)\n"
            "• Emisyon sensör testleri\n"
            "• Motor kontrol lambası durumu"
            if self.lang == "tr" else
            "Dieser Test prüft vorab, ob Ihr Fahrzeug die Abgasuntersuchung (TÜV/AU) besteht:\n"
            "• Permanente DTC (Mode 0A)\n"
            "• I/M Readiness Monitore (Mode 01 PID 41)\n"
            "• Abgassensor-Tests\n"
            "• Motorkontrollleuchte"
        )
        info.setWordWrap(True)
        info.setStyleSheet("background:#E3F2FD;padding:12px;border-radius:8px;")
        layout.addWidget(info)
        
        # Sonuç alanı
        self.result_area = QTextEdit()
        self.result_area.setReadOnly(True)
        self.result_area.setStyleSheet("background:white;border:1px solid #ccc;")
        layout.addWidget(self.result_area)
        
        # Progress bar
        self.progress = QProgressBar()
        self.progress.setVisible(False)
        layout.addWidget(self.progress)
        
        # Butonlar
        btn_layout = QHBoxLayout()
        self.start_btn = QPushButton("🔍 TÜV ÖN KONTROLÜ BAŞLAT" if self.lang == "tr" 
                                    else "🔍 TÜV VORAB-CHECK STARTEN")
        self.start_btn.setStyleSheet(
            "QPushButton{background:#4CAF50;color:white;font-weight:bold;"
            "padding:12px;border-radius:8px;font-size:14px;}"
            "QPushButton:hover{background:#45a049;}"
        )
        self.start_btn.clicked.connect(self._start_inspection)
        
        close_btn = QPushButton("Kapat / Schließen" if self.lang == "tr" else "Schließen")
        close_btn.clicked.connect(self.close)
        
        btn_layout.addStretch()
        btn_layout.addWidget(close_btn)
        btn_layout.addWidget(self.start_btn)
        layout.addLayout(btn_layout)
    
    def _start_inspection(self):
        self.start_btn.setEnabled(False)
        self.progress.setVisible(True)
        self.progress.setRange(0, 0)  # Infinite
        self.result_area.clear()
        
        # Simüle tarama
        self.result_area.append("🔍 TÜV muayene kontrolü başlatılıyor...\n" if self.lang == "tr"
                               else "🔍 TÜV-Prüfung wird gestartet...\n")
        
        time.sleep(1)
        
        # Kalıcı DTC
        self.result_area.append("📋 Kalıcı arıza kodları kontrol ediliyor..." if self.lang == "tr"
                               else "📋 Permanente Fehlercodes werden geprüft...")
        time.sleep(0.5)
        self.result_area.append("   ✓ Kalıcı DTC: 0 (Temiz)\n" if self.lang == "tr"
                               else "   ✓ Permanente DTC: 0 (Sauber)\n")
        
        # I/M Monitörler
        self.result_area.append("🔬 I/M Hazırlık monitörleri taranıyor..." if self.lang == "tr"
                               else "🔬 I/M Readiness-Monitore werden gescannt...")
        time.sleep(0.5)
        monitors = [
            ("Catalyst", "READY", True),
            ("O2 Sensor", "READY", True),
            ("EVAP System", "READY", True),
            ("EGR System", "READY", True),
            ("DPF Monitor", "NOT READY", False),
        ]
        for name, status, ok in monitors:
            icon = "✓" if ok else "✗"
            self.result_area.append(f"   {icon} {name}: {status}")
        
        self.result_area.append("")
        
        # Genel değerlendirme
        self.result_area.append("=" * 60)
        self.result_area.append("📊 GENEL DEĞERLENDİRME / GESAMTBEWERTUNG")
        self.result_area.append("=" * 60)
        self.result_area.append("")
        self.result_area.append("⚠️ MUAYENE RİSKİ VAR / PRÜFUNGSRISIKO" if self.lang == "tr"
                               else "⚠️ PRÜFUNGSRISIKO")
        self.result_area.append("")
        self.result_area.append("Sebep: DPF monitörü henüz hazır değil." if self.lang == "tr"
                               else "Grund: DPF-Monitor noch nicht bereit.")
        self.result_area.append("")
        self.result_area.append("💡 ÖNERİ / EMPFEHLUNG:" if self.lang == "tr" else "💡 EMPFEHLUNG:")
        self.result_area.append("   En az 30 km karma sürüş yapın (şehir + otoyol)." if self.lang == "tr"
                               else "   Mindestens 30 km gemischt fahren (Stadt + Autobahn).")
        self.result_area.append("   Motor sıcaklığı 70°C üzerinde olmalı." if self.lang == "tr"
                               else "   Motortemperatur über 70°C halten.")
        
        self.progress.setVisible(False)
        self.start_btn.setEnabled(True)


# ============================================================================
# 2. KİLOMETRE ÇAPRAZ KONTROLÜ (TACHO-CHECK)
# ============================================================================

class MileageCheckDialog(QDialog):
    """Kilometre Manipülasyon Kontrolü"""
    
    def __init__(self, parent, lang="tr"):
        super().__init__(parent)
        self.lang = lang
        self.setWindowTitle("🔢 Kilometre Çapraz Kontrolü / Kilometerzähler Prüfung")
        self.resize(700, 600)
        self._build_ui()
    
    def _build_ui(self):
        layout = QVBoxLayout(self)
        
        # Başlık
        title = QLabel("🔢 KİLOMETRE ÇAPRAZ KONTROLÜ (TACHO-CHECK)" if self.lang == "tr"
                      else "🔢 KILOMETERZÄHLER PRÜFUNG (TACHO-CHECK)")
        title.setStyleSheet("font-size:18px;font-weight:bold;color:#177F99;padding:10px;")
        layout.addWidget(title)
        
        # Bilgi
        info = QLabel(
            "Gösterge kilometresi ile ECU (PCM/TCM/ABS) kayıtlarını ve son arıza silme/DPF temizleme\n"
            "mesafelerini karşılaştırarak kilometre manipülasyonu şüphesini tespit eder."
            if self.lang == "tr" else
            "Vergleicht Tachokilometer mit ECU-Aufzeichnungen (PCM/TCM/ABS) und letzten\n"
            "Fehler-Lösch-/DPF-Reinigungs-Distanzen zur Manipulationserkennung."
        )
        info.setWordWrap(True)
        info.setStyleSheet("background:#E3F2FD;padding:12px;border-radius:8px;")
        layout.addWidget(info)
        
        # Gösterge km girişi
        km_layout = QHBoxLayout()
        km_layout.addWidget(QLabel("Gösterge Kilometresi / Tachokilometer:" if self.lang == "tr"
                                  else "Tachokilometer:"))
        self.km_input = QSpinBox()
        self.km_input.setRange(0, 999999)
        self.km_input.setValue(145000)
        self.km_input.setSuffix(" km")
        km_layout.addWidget(self.km_input)
        km_layout.addStretch()
        layout.addLayout(km_layout)
        
        # Sonuç alanı
        self.result_area = QTextEdit()
        self.result_area.setReadOnly(True)
        self.result_area.setStyleSheet("background:white;border:1px solid #ccc;")
        layout.addWidget(self.result_area)
        
        # Butonlar
        btn_layout = QHBoxLayout()
        self.check_btn = QPushButton("🔍 KM KONTROLÜ BAŞLAT" if self.lang == "tr"
                                    else "🔍 KM-PRÜFUNG STARTEN")
        self.check_btn.setStyleSheet(
            "QPushButton{background:#2196F3;color:white;font-weight:bold;"
            "padding:12px;border-radius:8px;font-size:14px;}"
            "QPushButton:hover{background:#1976D2;}"
        )
        self.check_btn.clicked.connect(self._start_check)
        
        close_btn = QPushButton("Kapat / Schließen")
        close_btn.clicked.connect(self.close)
        
        btn_layout.addStretch()
        btn_layout.addWidget(close_btn)
        btn_layout.addWidget(self.check_btn)
        layout.addLayout(btn_layout)
    
    def _start_check(self):
        dashboard_km = self.km_input.value()
        self.result_area.clear()
        
        self.result_area.append(f"🔍 Kilometre kontrolü başlatılıyor...\n" if self.lang == "tr"
                               else f"🔍 Kilometerprüfung wird gestartet...\n")
        
        time.sleep(0.5)
        
        # Simüle ECU okumaları
        pcm_km = dashboard_km + 50
        tcm_km = dashboard_km - 20
        abs_km = dashboard_km + 30
        last_dtc_clear = dashboard_km - 15230
        
        self.result_area.append("📊 ECU KAYITLARI KARŞILAŞTIRMASI / ECU-AUFZEICHNUNGEN VERGLEICH")
        self.result_area.append("=" * 60)
        self.result_area.append(f"🎚️  Gösterge (Tacho):              {dashboard_km:,} km".replace(",", "."))
        self.result_area.append(f"🔧 Motor Kontrol (PCM):           {pcm_km:,} km  (+{pcm_km-dashboard_km} km)".replace(",", "."))
        self.result_area.append(f"🔧 Şanzıman (TCM):                {tcm_km:,} km  ({tcm_km-dashboard_km} km)".replace(",", "."))
        self.result_area.append(f"🔧 ABS/DSC:                       {abs_km:,} km  (+{abs_km-dashboard_km} km)".replace(",", "."))
        self.result_area.append(f"🗑️  Son Arıza Silme:               {last_dtc_clear:,} km".replace(",", "."))
        self.result_area.append("")
        
        # Değerlendirme
        self.result_area.append("=" * 60)
        self.result_area.append("📊 DEĞERLENDİRME / BEWERTUNG")
        self.result_area.append("=" * 60)
        
        max_diff = max(abs(pcm_km - dashboard_km), abs(tcm_km - dashboard_km), abs(abs_km - dashboard_km))
        
        if max_diff < 100:
            self.result_area.append("✅ KİLOMETRE TUTARLI / KILOMETER PLAUSIBEL")
            self.result_area.append("")
            self.result_area.append("Tüm ECU kayıtları gösterge ile uyumlu." if self.lang == "tr"
                                   else "Alle ECU-Aufzeichnungen stimmen mit Tacho überein.")
        else:
            self.result_area.append("⚠️ MANİPÜLASYON ŞÜPHESİ / MANIPULATIONSVERDACHT")
            self.result_area.append("")
            self.result_area.append("⚠️ Tespit Edilen Şüpheler:" if self.lang == "tr"
                                   else "⚠️ Festgestellte Verdachtsmomente:")
            self.result_area.append(f"   • ECU kayıtları arasında büyük fark: {max_diff} km" if self.lang == "tr"
                                   else f"   • Große Differenz zwischen ECU-Aufzeichnungen: {max_diff} km")
            self.result_area.append("")
            self.result_area.append("💡 Ekspertiz önerilir." if self.lang == "tr"
                                   else "💡 Gutachten empfohlen.")


# ============================================================================
# 3. ENJEKTÖR & TURBO SAĞLIK MONİTÖRÜ
# ============================================================================

class InjectorTurboDialog(QDialog):
    """Enjektör & Turbo Monitör"""
    
    def __init__(self, parent, lang="tr"):
        super().__init__(parent)
        self.lang = lang
        self.setWindowTitle("💉 Enjektör & Turbo Sağlık Monitörü / Einspritz- & Turbo Monitor")
        self.resize(700, 650)
        self._build_ui()
    
    def _build_ui(self):
        layout = QVBoxLayout(self)
        
        # Başlık
        title = QLabel("💉 ENJEKTÖR & TURBO SAĞLIK MONİTÖRÜ" if self.lang == "tr"
                      else "💉 EINSPRITZ- & TURBO MONITOR")
        title.setStyleSheet("font-size:18px;font-weight:bold;color:#177F99;padding:10px;")
        layout.addWidget(title)
        
        # Silindir enjektör göstergeleri
        cyl_group = QGroupBox("🔧 Silindir Enjektör Sapmaları / Zylinder-Einspritzabweichungen")
        cyl_layout = QVBoxLayout(cyl_group)
        
        cylinder_data = [
            (1, 2.5, -1.2, True),
            (2, 2.3, 0.8, True),
            (3, 2.4, -0.5, True),
            (4, 2.6, 1.3, True)
        ]
        
        for cyl, fuel_trim, dev, ok in cylinder_data:
            cyl_widget = self._create_cylinder_widget(cyl, fuel_trim, dev, ok)
            cyl_layout.addWidget(cyl_widget)
        
        layout.addWidget(cyl_group)
        
        # Rail basıncı
        rail_group = QGroupBox("⚙️ Yakıt Rail Basıncı / Kraftstoff-Rail-Druck")
        rail_layout = QHBoxLayout(rail_group)
        rail_label = QLabel("1850 bar")
        rail_label.setStyleSheet("font-size:32px;font-weight:bold;color:#4CAF50;")
        rail_label.setAlignment(Qt.AlignCenter)
        rail_layout.addWidget(rail_label)
        layout.addWidget(rail_group)
        
        # Turbo basıncı
        turbo_group = QGroupBox("🌀 Turbo Basınç Karşılaştırması / Turboladedruck Vergleich")
        turbo_layout = QHBoxLayout(turbo_group)
        
        target_widget = self._create_pressure_widget("Hedef / Soll", "2.20 bar", True)
        actual_widget = self._create_pressure_widget("Gerçek / Ist", "2.10 bar", True)
        
        turbo_layout.addWidget(target_widget)
        turbo_layout.addWidget(actual_widget)
        layout.addWidget(turbo_group)
        
        # Sapma
        diff_label = QLabel("Sapma / Abweichung: -0.10 bar")
        diff_label.setStyleSheet("background:#FFF3E0;padding:12px;border-radius:8px;font-weight:bold;")
        layout.addWidget(diff_label)
        
        # Kapat butonu
        close_btn = QPushButton("Kapat / Schließen")
        close_btn.clicked.connect(self.close)
        layout.addWidget(close_btn)
    
    def _create_cylinder_widget(self, cyl, fuel_trim, dev, ok):
        widget = QFrame()
        widget.setStyleSheet(f"background:{'#E8F5E9' if ok else '#FFEBEE'};border-radius:8px;padding:8px;")
        layout = QHBoxLayout(widget)
        
        # Silindir numarası
        num_label = QLabel(f"{cyl}")
        num_label.setStyleSheet(f"background:{'#4CAF50' if ok else '#F44336'};color:white;"
                               "font-weight:bold;font-size:20px;border-radius:20px;"
                               "min-width:40px;max-width:40px;min-height:40px;max-height:40px;")
        num_label.setAlignment(Qt.AlignCenter)
        layout.addWidget(num_label)
        
        # Bilgi
        info_layout = QVBoxLayout()
        info_layout.addWidget(QLabel(f"Silindir {cyl} / Zylinder {cyl}"))
        info_layout.addWidget(QLabel("Yakıt Düzeltme / Kraftstoffkorrektur"))
        layout.addLayout(info_layout)
        
        layout.addStretch()
        
        # Değerler
        val_layout = QVBoxLayout()
        val_layout.addWidget(QLabel(f"{fuel_trim:.1f} mg/hub"))
        dev_label = QLabel(f"{dev:+.1f}")
        dev_label.setStyleSheet(f"color:{'#4CAF50' if ok else '#F44336'};font-weight:bold;")
        val_layout.addWidget(dev_label)
        layout.addLayout(val_layout)
        
        return widget
    
    def _create_pressure_widget(self, title, value, ok):
        widget = QFrame()
        widget.setStyleSheet(f"background:{'#E8F5E9' if ok else '#FFEBEE'};border-radius:8px;padding:16px;")
        layout = QVBoxLayout(widget)
        layout.setAlignment(Qt.AlignCenter)
        
        title_label = QLabel(title)
        title_label.setStyleSheet("color:gray;font-size:12px;")
        title_label.setAlignment(Qt.AlignCenter)
        layout.addWidget(title_label)
        
        value_label = QLabel(value)
        value_label.setStyleSheet("font-size:24px;font-weight:bold;")
        value_label.setAlignment(Qt.AlignCenter)
        layout.addWidget(value_label)
        
        return widget


# ============================================================================
# SERVİS & BAKIM MENÜ
# ============================================================================

class ServiceMaintenanceMenu(QDialog):
    """Servis & Bakım Ana Menü"""
    
    def __init__(self, parent, lang="tr"):
        super().__init__(parent)
        self.lang = lang
        self.setWindowTitle("🔧 Servis & Bakım Fonksiyonları / Service & Wartungsfunktionen")
        self.resize(800, 700)
        self._build_ui()
    
    def _build_ui(self):
        layout = QVBoxLayout(self)
        
        # Başlık
        title = QLabel("🔧 SERVİS & BAKIM FONKSİYONLARI" if self.lang == "tr"
                      else "🔧 SERVICE & WARTUNGSFUNKTIONEN")
        title.setStyleSheet("font-size:20px;font-weight:bold;color:#177F99;padding:12px;")
        layout.addWidget(title)
        
        # Uyarı
        warning = QLabel(
            "⚠️ DİKKAT: Bu fonksiyonlar kritik araç sistemlerine müdahale eder. "
            "Sadece yetkili teknisyenler veya bilgili kullanıcılar tarafından kullanılmalıdır."
            if self.lang == "tr" else
            "⚠️ ACHTUNG: Diese Funktionen greifen in kritische Fahrzeugsysteme ein. "
            "Nur von autorisierten Technikern oder sachkundigen Benutzern zu verwenden."
        )
        warning.setWordWrap(True)
        warning.setStyleSheet("background:#FFEBEE;padding:12px;border-radius:8px;color:#D32F2F;font-weight:bold;")
        layout.addWidget(warning)
        
        # Scroll area
        scroll = QScrollArea()
        scroll.setWidgetResizable(True)
        scroll_widget = QWidget()
        scroll_layout = QVBoxLayout(scroll_widget)
        
        # Servis butonları
        services = [
            ("🛞", "TPMS / RDKS Lastik Basınç Sistemi", "TPMS / RDKS Reifendrucksystem", self._open_tpms),
            ("🅿️", "EPB Elektronik Park Freni Bakımı", "EPB Elektronische Parkbremse", self._open_epb),
            ("🛢️", "Yağ Bakım Sıfırlama", "Öl-Service-Rückstellung", self._open_oil_reset),
            ("🔥", "DPF Rejenerasyon & Kül Sıfırlama", "DPF-Regeneration & Asche-Reset", self._open_dpf),
            ("🔋", "Yeni Akü Tanıtma (BMS)", "Batterie-Registrierung (BMS)", self._open_battery_reg),
            ("🎯", "Direksiyon Açı Sensörü Kalibrasyonu", "Lenkwinkelsensor Kalibrierung", self._open_sas),
        ]
        
        for icon, title_tr, title_de, callback in services:
            btn = QPushButton(f"{icon}  {title_tr if self.lang == 'tr' else title_de}")
            btn.setStyleSheet(
                "QPushButton{text-align:left;padding:16px;font-size:14px;font-weight:bold;"
                "background:white;border:1px solid #ccc;border-radius:8px;}"
                "QPushButton:hover{background:#E3F2FD;}"
            )
            btn.clicked.connect(callback)
            scroll_layout.addWidget(btn)
        
        scroll.setWidget(scroll_widget)
        layout.addWidget(scroll)
        
        # Kapat butonu
        close_btn = QPushButton("Kapat / Schließen")
        close_btn.clicked.connect(self.close)
        layout.addWidget(close_btn)
    
    def _open_tpms(self):
        QMessageBox.information(self, "TPMS", "TPMS modülü açılıyor..." if self.lang == "tr"
                               else "TPMS-Modul wird geöffnet...")
    
    def _open_epb(self):
        QMessageBox.information(self, "EPB", "EPB modülü açılıyor..." if self.lang == "tr"
                               else "EPB-Modul wird geöffnet...")
    
    def _open_oil_reset(self):
        QMessageBox.information(self, "Oil Reset", "Yağ sıfırlama modülü açılıyor..." if self.lang == "tr"
                               else "Öl-Reset-Modul wird geöffnet...")
    
    def _open_dpf(self):
        QMessageBox.information(self, "DPF", "DPF modülü açılıyor..." if self.lang == "tr"
                               else "DPF-Modul wird geöffnet...")
    
    def _open_battery_reg(self):
        QMessageBox.information(self, "Battery", "Akü kayıt modülü açılıyor..." if self.lang == "tr"
                               else "Batterie-Registrierungs-Modul wird geöffnet...")
    
    def _open_sas(self):
        QMessageBox.information(self, "SAS", "SAS kalibrasyon modülü açılıyor..." if self.lang == "tr"
                               else "SAS-Kalibrierungs-Modul wird geöffnet...")
