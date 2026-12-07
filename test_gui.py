#!/usr/bin/env python3
import sys
import os
sys.path.insert(0, os.path.join(os.path.dirname(__file__), 'windows', 'src'))

try:
    print("GUI test baslatiliyor...")
    
    # PySide6 import kontrolü
    from PySide6.QtWidgets import QApplication, QLabel, QWidget, QVBoxLayout
    from PySide6.QtCore import Qt
    
    print("PySide6 import basarili!")
    
    # Basit GUI testi
    app = QApplication(sys.argv)
    
    window = QWidget()
    window.setWindowTitle("AR-OBD2 Test")
    window.setGeometry(100, 100, 400, 200)
    
    layout = QVBoxLayout()
    label = QLabel("AR-OBD2 v2.1.0 - GUI Test\n\n[OK] PySide6 calisiyor\n[OK] QtWidgets calisiyor")
    label.setAlignment(Qt.AlignmentFlag.AlignCenter)
    layout.addWidget(label)
    
    window.setLayout(layout)
    window.show()
    
    print("\nGUI penceresi acildi. 3 saniye sonra kapanacak...")
    
    # 3 saniye bekle ve çık
    from PySide6.QtCore import QTimer
    QTimer.singleShot(3000, app.quit)
    
    exit_code = app.exec()
    print(f"\nGUI test tamamlandi. Exit code: {exit_code}")
    
    if exit_code == 0:
        print("[TEST BASARILI] Windows uygulamasi calisiyor!")
    else:
        print("[TEST BASARISIZ] GUI hatasi!")
        
except Exception as e:
    print(f"\n[HATA] {type(e).__name__}: {e}")
    import traceback
    traceback.print_exc()
    sys.exit(1)