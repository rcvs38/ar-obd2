"""
AR-OBD2 v3.0.0 "Carbon & Copper Pro Cockpit Edition"
Windows PySide6 Tema Sistemi

4 Profesyonel Tema:
1. Carbon & Copper Pro (Varsayılan)
2. Spor Kırmızı Gece Modu
3. Gündüz Güneş Işığı Modu
4. Ön Cam HUD (Head-Up Display)
"""

from PySide6.QtGui import QColor, QPalette
from PySide6.QtWidgets import QApplication

class CockpitTheme:
    """Tema renk paleti"""
    
    # CARBON & AMBER (Eski uyumluluk için)
    CARBON_AMBER = {
        'background': '#0A0E17',
        'surface': '#141B29',
        'surface_variant': '#1A2332',
        'primary': '#D97724',
        'secondary': '#00E5FF',
        'accent': '#F59E0B',
        'text_primary': '#F8FAFC',
        'text_secondary': '#94A3B8',
        'warning': '#EF4444',
        'success': '#10B981',
        'border': '#334155',
        'border_glow': 'rgba(217, 119, 36, 0.25)',
        'copper_gradient_start': '#B85D19',
        'copper_gradient_mid': '#F59E0B',
        'copper_gradient_end': '#78350F'
    }
    
    # CARBON & COPPER PRO (Varsayılan)
    CARBON_COPPER_PRO = {
        'background': '#0A0E17',
        'surface': '#141B29',
        'surface_variant': '#1A2332',
        'primary': '#D97724',
        'secondary': '#00E5FF',
        'accent': '#F59E0B',
        'text_primary': '#F8FAFC',
        'text_secondary': '#94A3B8',
        'warning': '#EF4444',
        'success': '#10B981',
        'border': '#334155',
        'border_glow': 'rgba(217, 119, 36, 0.25)',
        'copper_gradient_start': '#B85D19',
        'copper_gradient_mid': '#F59E0B',
        'copper_gradient_end': '#78350F'
    }
    
    # SPOR KIRMIZI GECE MODU
    SPORT_RED_NIGHT = {
        'background': '#000000',
        'surface': '#0D0D0D',
        'surface_variant': '#1A1A1A',
        'primary': '#FF2A55',
        'secondary': '#FF6B9D',
        'accent': '#FF1744',
        'text_primary': '#FAFAFA',
        'text_secondary': '#BDBDBD',
        'warning': '#FF5252',
        'success': '#69F0AE',
        'border': '#2A2A2A',
        'border_glow': 'rgba(255, 42, 85, 0.25)'
    }
    
    # GÜNDÜZ GÜNEŞ IŞIĞI MODU
    DAYLIGHT_BRIGHT = {
        'background': '#F1F5F9',
        'surface': '#FFFFFF',
        'surface_variant': '#E2E8F0',
        'primary': '#1976D2',
        'secondary': '#0288D1',
        'accent': '#00BCD4',
        'text_primary': '#0F172A',
        'text_secondary': '#475569',
        'warning': '#E53935',
        'success': '#43A047',
        'border': '#CBD5E1',
        'border_glow': 'rgba(25, 118, 210, 0.25)'
    }
    
    # ÖN CAM HUD (Ayna Görüntüsü)
    HUD_MIRROR = {
        'background': '#000000',
        'surface': 'rgba(255, 255, 255, 0.12)',
        'surface_variant': 'rgba(255, 255, 255, 0.19)',
        'primary': '#00E5FF',
        'secondary': '#00FFA3',
        'accent': '#FF9F1C',
        'text_primary': '#FFFFFF',
        'text_secondary': 'rgba(255, 255, 255, 0.80)',
        'warning': '#FF3D00',
        'success': '#00E676',
        'border': 'rgba(255, 255, 255, 0.25)',
        'border_glow': 'rgba(0, 229, 255, 0.38)'
    }
    
    @staticmethod
    def get_qss_stylesheet(theme_name='CARBON_COPPER_PRO'):
        """QSS stylesheet oluştur"""
        theme = getattr(CockpitTheme, theme_name, CockpitTheme.CARBON_COPPER_PRO)
        
        return f"""
        /* AR-OBD2 v2.7.0 Ultimate Cockpit - {theme_name} */
        
        QMainWindow {{
            background-color: {theme['background']};
        }}
        
        QWidget {{
            background-color: {theme['background']};
            color: {theme['text_primary']};
            font-family: "Segoe UI", Arial, sans-serif;
        }}
        
        QPushButton {{
            background-color: {theme['surface']};
            color: {theme['text_primary']};
            border: 2px solid {theme['border']};
            border-radius: 8px;
            padding: 10px 16px;
            font-weight: bold;
            font-size: 11pt;
        }}
        
        QPushButton:hover {{
            background-color: {theme['surface_variant']};
            border-color: {theme['primary']};
        }}
        
        QPushButton:pressed {{
            background-color: {theme['primary']};
            color: {theme['background']};
        }}
        
        QLabel {{
            color: {theme['text_primary']};
            background-color: transparent;
        }}
        
        QFrame {{
            background-color: {theme['surface']};
            border: 1px solid {theme['border']};
            border-radius: 12px;
        }}
        
        QLineEdit, QTextEdit {{
            background-color: {theme['surface']};
            color: {theme['text_primary']};
            border: 2px solid {theme['border']};
            border-radius: 6px;
            padding: 6px;
        }}
        
        QLineEdit:focus, QTextEdit:focus {{
            border-color: {theme['primary']};
        }}
        
        QComboBox {{
            background-color: {theme['surface']};
            color: {theme['text_primary']};
            border: 2px solid {theme['border']};
            border-radius: 6px;
            padding: 6px;
        }}
        
        QComboBox:hover {{
            border-color: {theme['primary']};
        }}
        
        QComboBox::drop-down {{
            border: none;
        }}
        
        QComboBox QAbstractItemView {{
            background-color: {theme['surface']};
            color: {theme['text_primary']};
            selection-background-color: {theme['primary']};
            border: 1px solid {theme['border']};
        }}
        
        QProgressBar {{
            background-color: {theme['surface']};
            border: 2px solid {theme['border']};
            border-radius: 8px;
            text-align: center;
            color: {theme['text_primary']};
        }}
        
        QProgressBar::chunk {{
            background-color: {theme['primary']};
            border-radius: 6px;
        }}
        
        QScrollBar:vertical {{
            background-color: {theme['surface']};
            width: 14px;
            border-radius: 7px;
        }}
        
        QScrollBar::handle:vertical {{
            background-color: {theme['border']};
            border-radius: 7px;
            min-height: 30px;
        }}
        
        QScrollBar::handle:vertical:hover {{
            background-color: {theme['primary']};
        }}
        
        QTabWidget::pane {{
            border: 2px solid {theme['border']};
            border-radius: 8px;
            background-color: {theme['surface']};
        }}
        
        QTabBar::tab {{
            background-color: {theme['surface']};
            color: {theme['text_secondary']};
            border: 2px solid {theme['border']};
            border-bottom: none;
            border-top-left-radius: 6px;
            border-top-right-radius: 6px;
            padding: 8px 16px;
            margin-right: 2px;
        }}
        
        QTabBar::tab:selected {{
            background-color: {theme['primary']};
            color: {theme['background']};
        }}
        
        QTabBar::tab:hover {{
            background-color: {theme['surface_variant']};
        }}
        
        /* Özel Gauge Kartları */
        .GaugeCard {{
            background-color: {theme['surface']};
            border: 2px solid {theme['border']};
            border-radius: 16px;
        }}
        
        .GaugeCard:hover {{
            border-color: {theme['primary']};
            box-shadow: 0 0 20px {theme['border_glow']};
        }}
        
        /* Uyarı renkleri */
        .Warning {{
            color: {theme['warning']};
        }}
        
        .Success {{
            color: {theme['success']};
        }}
        
        .Primary {{
            color: {theme['primary']};
        }}
        """

class ThemeManager:
    """Tema yöneticisi"""
    
    THEMES = {
        '🚗 Carbon & Copper Pro': 'CARBON_COPPER_PRO',
        '🟠 Carbon & Amber': 'CARBON_AMBER',
        '🔴 Spor Kırmızı': 'SPORT_RED_NIGHT',
        '☀️ Gündüz Modu': 'DAYLIGHT_BRIGHT',
        '🎯 HUD Ayna': 'HUD_MIRROR'
    }
    
    def __init__(self, app: QApplication):
        self.app = app
        self.current_theme = 'CARBON_COPPER_PRO'
    
    def apply_theme(self, theme_name: str):
        """Temayı uygula"""
        # Eski tema isimlerini yeni isimlere eşle (geriye uyumluluk)
        theme_mapping = {
            'CARBON_AMBER': 'CARBON_AMBER',
            'CARBON_COPPER_PRO': 'CARBON_COPPER_PRO',
            'SPORT_RED_NIGHT': 'SPORT_RED_NIGHT',
            'DAYLIGHT_BRIGHT': 'DAYLIGHT_BRIGHT',
            'HUD_MIRROR': 'HUD_MIRROR'
        }
        theme_name = theme_mapping.get(theme_name, 'CARBON_COPPER_PRO')
        
        self.current_theme = theme_name
        stylesheet = CockpitTheme.get_qss_stylesheet(theme_name)
        self.app.setStyleSheet(stylesheet)
    
    def get_theme_colors(self):
        """Aktif tema renklerini al"""
        return getattr(CockpitTheme, self.current_theme, CockpitTheme.CARBON_COPPER_PRO)
