#!/usr/bin/env python3
import sys
import os

# Windows src dizinine ekleyelim
sys.path.insert(0, os.path.join(os.path.dirname(__file__), 'windows', 'src'))

try:
    print("Import test ediliyor...")
    import main
    print("[OK] Import basarili!")
    
    # Basit bir test
    print("\nVeri yapilari test ediliyor...")
    from dataclasses import field
    from main import LiveData
    
    test_data = LiveData()
    print(f"[OK] LiveData olusturuldu: volt={test_data.volt}, dtcs={test_data.dtcs}")
    
    print("\nTum testler basarili!")
    
except Exception as e:
    print(f"\n[HATA] {type(e).__name__}: {e}")
    import traceback
    traceback.print_exc()
    sys.exit(1)