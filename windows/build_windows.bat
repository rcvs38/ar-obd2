@echo off
REM ============================================================================
REM AR-OBD2 v3.0.0 - Windows Derleme Betigi (PyInstaller -> AR-OBD2.exe)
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

set "PY=python"
where python >nul 2>nul
if errorlevel 1 goto :find_python
python -c "import sys" >nul 2>nul
if errorlevel 1 goto :find_python
goto :python_ready

:find_python
REM Python PATH'te yoksa (Microsoft Store alias) bilinen kurulum yollarini dene
if exist "%LOCALAPPDATA%\Programs\Python\Python312\python.exe" set "PY=%LOCALAPPDATA%\Programs\Python\Python312\python.exe"
if exist "%LOCALAPPDATA%\Programs\Python\Python311\python.exe" set "PY=%LOCALAPPDATA%\Programs\Python\Python311\python.exe"
if exist "%LOCALAPPDATA%\Programs\Python\Python310\python.exe" set "PY=%LOCALAPPDATA%\Programs\Python\Python310\python.exe"
if exist "%ProgramFiles%\Python312\python.exe" set "PY=%ProgramFiles%\Python312\python.exe"
if exist "%ProgramFiles%\Python311\python.exe" set "PY=%ProgramFiles%\Python311\python.exe"
"%PY%" -c "import sys" >nul 2>nul
if errorlevel 1 (
    echo [HATA] Python bulunamadi. Python 3.10+ kurun veya PATH'e ekleyin.
    pause
    exit /b 1
)
echo   Python: %PY%

:python_ready

echo [1/4] Bagimliliklar kontrol...
"%PY%" -c "import PySide6"     2>nul || (echo   -> PySide6 kuruluyor: & "%PY%" -m pip install PySide6)
"%PY%" -c "import serial"      2>nul || (echo   -> pyserial kuruluyor: & "%PY%" -m pip install pyserial)
"%PY%" -c "import PyInstaller" 2>nul || (echo   -> pyinstaller kuruluyor: & "%PY%" -m pip install pyinstaller)
"%PY%" -c "import bleak"       2>nul || (echo   -> bleak kuruluyor: & "%PY%" -m pip install bleak)

echo [2/4] Eski dist/temizleme...
if exist build\AROB rmdir /s /q build\AROB
if exist dist\AR-OBD2.exe del /q dist\AR-OBD2.exe

echo [3/4] PyInstaller derleniyor (varlik dosyalari gomuluyor)...
"%PY%" -m PyInstaller --noconfirm --clean ^
    --name "AR-OBD2" ^
    --onefile ^
    --windowed ^
    --icon "assets\ar_obd2_icon.ico" ^
    --add-data "assets;assets" ^
    --hidden-import "serial.tools.list_ports" ^
    --hidden-import "PySide6.QtPrintSupport" ^
    --collect-submodules "bleak" ^
    --collect-submodules "winrt" ^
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
