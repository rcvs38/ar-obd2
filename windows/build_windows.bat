@echo off
REM ============================================================================
REM AR-OBD2 — Windows Derleme Betiği (PyInstaller -> AR-OBD2.exe)
REM Kullanim:
REM   1) Python 3.10+ kurulu olmali
REM   2) pip install pyside6 pyserial pyinstaller
REM   3) build_windows.bat  ->  dist\AR-OBD2.exe uretilir
REM
REM Sonra Inno Setup ile AR-OBD2_Setup.iss (AR-OBD2_Setup.exe) derlenir.
REM ============================================================================
setlocal
cd /d "%~dp0.."

echo =============================================
echo  AR-OBD2 Windows Build (PyInstaller)
echo =============================================

where python >nul 2>nul
if errorlevel 1 (
    echo [HATA] Python bulunamadi. Python 3.10+ kurun ve PATH'e ekleyin.
    pause
    exit /b 1
)

echo [1/4] Bagimliliklar kontrol...
python -c "import PySide6"     2>nul || (echo   -> PySide6 kuruluyor: & pip install PySide6)
python -c "import serial"      2>nul || (echo   -> pyserial kuruluyor: & pip install pyserial)
python -c "import PyInstaller" 2>nul || (echo   -> pyinstaller kuruluyor: & pip install pyinstaller)

echo [2/4] Eski dist/temizleme...
if exist build\AROB rmdir /s /q build\AROB
if exist dist\AR-OBD2.exe del /q dist\AR-OBD2.exe

echo [3/4] PyInstaller derleniyor (varlik dosyalari gomuluyor)...
python -m PyInstaller --noconfirm --clean ^
    --name "AR-OBD2" ^
    --onefile ^
    --windowed ^
    --icon "assets\ar_obd2_icon.ico" ^
    --add-data "assets;assets" ^
    --hidden-import "serial.tools.list_ports" ^
    --hidden-import "PySide6.QtPrintSupport" ^
    --paths "windows\src" ^
    "windows\src\main.py"
if errorlevel 1 (
    echo [HATA] PyInstaller basarisiz.
    pause
    exit /b 1
)

echo [4/4] Bitti.
echo   Cikti: dist\AR-OBD2.exe
echo.
echo  Inno Setup kurulum paketi icin AR-OBD2_Setup.iss dosyasini
echo  Inno Setup 6 ile acin ve "Compile" tiklatin -> Output\AR-OBD2_Setup.exe
echo.
pause
