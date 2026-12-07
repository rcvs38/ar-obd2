#!/usr/bin/env python3
import sys
import os

# Hata ayıklama modunda çalıştır
os.environ['PYTHONUNBUFFERED'] = '1'
os.environ['QT_DEBUG_PLUGINS'] = '1'

print("AR-OBD2 Windows uygulamasi hata ayiklamasi...")
print(f"Python yolu: {sys.executable}")
print(f"Calisma dizini: {os.getcwd()}")
print(f"PySide6 mevcut: {'PySide6' in sys.modules}")

try:
    # Ana uygulamayı çalıştır
    import subprocess
    import signal
    
    # main.py'yi çalıştır
    cmd = [sys.executable, "windows/src/main.py"]
    
    print(f"\nKomut: {' '.join(cmd)}")
    print("=" * 60)
    
    # stdout ve stderr'i yakala
    result = subprocess.run(
        cmd,
        capture_output=True,
        text=True,
        timeout=10  # 10 saniye timeout
    )
    
    print("STDOUT:")
    print(result.stdout)
    print("\nSTDERR:")
    print(result.stderr)
    print(f"\nExit code: {result.returncode}")
    
except subprocess.TimeoutExpired:
    print("\n[UYARI] Uygulama 10 saniye icinde sonlanmadi (GUI calisiyor olabilir)")
except Exception as e:
    print(f"\n[HATA] {type(e).__name__}: {e}")
    import traceback
    traceback.print_exc()