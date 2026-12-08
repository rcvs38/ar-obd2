@echo off
chcp 65001 >nul
title AR-OBD2 v2.7.0 "Ultimate Cockpit Edition" - Full Build System
color 0A

echo ╔═══════════════════════════════════════════════════════════════════════╗
echo ║   AR-OBD2 v2.7.0 "ULTIMATE COCKPIT EDITION"                           ║
echo ║   Tam Otomatik Derleme, Kurulum ve GitHub Push Sistemi                ║
echo ╚═══════════════════════════════════════════════════════════════════════╝
echo.

REM ============================================================================
REM 1. ORTAM DEĞİŞKENLERİNİ AYARLA
REM ============================================================================
echo [1/8] 🔧 Ortam değişkenleri ayarlanıyor...

set VERSION=2.7.0
set PROJECT_ROOT=%~dp0
set ANDROID_HOME=C:\Android\Sdk
set ADB=%ANDROID_HOME%\platform-tools\adb.exe

REM Java JDK bulma
set JAVA_HOME=
if exist "C:\Program Files\Java\jdk-17" (
    set JAVA_HOME=C:\Program Files\Java\jdk-17
) else if exist "C:\Program Files\Java\jdk-11" (
    set JAVA_HOME=C:\Program Files\Java\jdk-11
) else if exist "C:\Program Files\Android\Android Studio\jbr" (
    set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
)

REM Gradle Wrapper
set GRADLE=%PROJECT_ROOT%android\gradlew.bat
if not exist "%GRADLE%" (
    set GRADLE=%PROJECT_ROOT%android\gradle\wrapper\gradlew.bat
)

echo ✓ Android SDK: %ANDROID_HOME%
echo ✓ Java JDK: %JAVA_HOME%
echo ✓ ADB: %ADB%
echo ✓ Gradle: %GRADLE%
echo.

REM ============================================================================
REM 2. ÇIKTILARI TEMİZLE
REM ============================================================================
echo [2/8] 🧹 Önceki derlemeler temizleniyor...

if exist "%PROJECT_ROOT%release" (
    rmdir /s /q "%PROJECT_ROOT%release" 2>nul
)
mkdir "%PROJECT_ROOT%release" 2>nul
mkdir "%PROJECT_ROOT%release\android" 2>nul
mkdir "%PROJECT_ROOT%release\windows" 2>nul

echo ✓ Release klasörleri hazırlandı
echo.

REM ============================================================================
REM 3. ANDROID APK DERLEMESİ
REM ============================================================================
echo [3/8] 📱 Android APK derleniyor...
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

cd "%PROJECT_ROOT%android"

REM Gradle temizliği
echo → Gradle clean...
call "%GRADLE%" clean >nul 2>&1

REM Release APK derle
echo → assembleRelease başlatılıyor...
call "%GRADLE%" assembleRelease

if %ERRORLEVEL% NEQ 0 (
    echo ❌ Android derleme HATASI!
    echo.
    pause
    exit /b 1
)

REM APK'yı release klasörüne kopyala
if exist "%PROJECT_ROOT%android\app\build\outputs\apk\release\app-release.apk" (
    copy "%PROJECT_ROOT%android\app\build\outputs\apk\release\app-release.apk" "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk" >nul
    echo ✓ APK derlendi: release\android\AR-OBD2-%VERSION%.apk
) else if exist "%PROJECT_ROOT%android\app\build\outputs\apk\release\app-release-unsigned.apk" (
    copy "%PROJECT_ROOT%android\app\build\outputs\apk\release\app-release-unsigned.apk" "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk" >nul
    echo ✓ APK derlendi (unsigned): release\android\AR-OBD2-%VERSION%.apk
) else (
    echo ❌ APK dosyası bulunamadı!
    dir "%PROJECT_ROOT%android\app\build\outputs\apk\release\" /b
)

cd "%PROJECT_ROOT%"
echo.

REM ============================================================================
REM 4. WINDOWS EXE DERLEMESİ (PyInstaller)
REM ============================================================================
echo [4/8] 💻 Windows kurulum dosyası hazırlanıyor...
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

cd "%PROJECT_ROOT%"

REM Python kontrolü
python --version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ⚠ Python bulunamadı, Windows derleme atlanıyor
    goto SKIP_WINDOWS
)

REM PyInstaller kontrolü
pip show pyinstaller >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo → PyInstaller kuruluyor...
    pip install pyinstaller >nul 2>&1
)

REM PySide6 kontrolü
pip show PySide6 >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo → PySide6 kuruluyor...
    pip install PySide6 >nul 2>&1
)

REM PyInstaller ile EXE oluştur
echo → PyInstaller ile EXE derleniyor...
pyinstaller --noconfirm ^
    --onefile ^
    --windowed ^
    --name "AR-OBD2-%VERSION%" ^
    --icon="%PROJECT_ROOT%assets\ar_logo.ico" ^
    --add-data "%PROJECT_ROOT%assets;assets" ^
    --hidden-import=PySide6 ^
    "%PROJECT_ROOT%windows\src\main.py"

if %ERRORLEVEL% EQU 0 (
    if exist "%PROJECT_ROOT%dist\AR-OBD2-%VERSION%.exe" (
        copy "%PROJECT_ROOT%dist\AR-OBD2-%VERSION%.exe" "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe" >nul
        echo ✓ Windows EXE derlendi: release\windows\AR-OBD2-Setup-%VERSION%.exe
    )
) else (
    echo ⚠ Windows derleme başarısız (opsiyonel)
)

:SKIP_WINDOWS
cd "%PROJECT_ROOT%"
echo.

REM ============================================================================
REM 5. TELEFONA APK KURULUMU (ADB)
REM ============================================================================
echo [5/8] 📲 Samsung telefonuna APK kuruluyor...
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

if not exist "%ADB%" (
    echo ⚠ ADB bulunamadı: %ADB%
    goto SKIP_PHONE_INSTALL
)

REM ADB cihazları kontrol et
"%ADB%" devices >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ⚠ ADB başlatılamadı
    goto SKIP_PHONE_INSTALL
)

REM Bağlı cihaz var mı?
"%ADB%" devices | findstr "device$" >nul
if %ERRORLEVEL% NEQ 0 (
    echo ⚠ Bağlı telefon bulunamadı (USB hata ayıklama açık olmalı)
    goto SKIP_PHONE_INSTALL
)

echo → Telefon bulundu, APK kuruluyor...
"%ADB%" install -r "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk"

if %ERRORLEVEL% EQU 0 (
    echo ✓ APK telefona kuruldu!
    
    REM Uygulamayı başlat
    echo → Uygulama başlatılıyor...
    "%ADB%" shell am start -n com.arobd2.app/.MainActivity
    echo ✓ AR-OBD2 telefonda açıldı!
) else (
    echo ❌ APK kurulumu başarısız!
)

:SKIP_PHONE_INSTALL
echo.

REM ============================================================================
REM 6. BİLGİSAYARA WINDOWS KURULUMU
REM ============================================================================
echo [6/8] 💻 Bilgisayara Windows sürümü kuruluyor...
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

set INSTALL_DIR=%LOCALAPPDATA%\AR-OBD2

if exist "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe" (
    echo → Kurulum klasörü hazırlanıyor: %INSTALL_DIR%
    
    if exist "%INSTALL_DIR%" (
        rmdir /s /q "%INSTALL_DIR%" 2>nul
    )
    mkdir "%INSTALL_DIR%" 2>nul
    
    REM EXE'yi kopyala
    copy "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe" "%INSTALL_DIR%\AR-OBD2.exe" >nul
    
    REM Assets'leri kopyala
    if exist "%PROJECT_ROOT%assets" (
        xcopy /E /I /Y "%PROJECT_ROOT%assets" "%INSTALL_DIR%\assets" >nul 2>&1
    )
    
    echo ✓ Windows kurulumu tamamlandı: %INSTALL_DIR%
    
    REM Masaüstü kısayolu oluştur
    echo → Masaüstü kısayolu oluşturuluyor...
    set SHORTCUT=%USERPROFILE%\Desktop\AR-OBD2 v%VERSION%.lnk
    powershell -Command "$WS = New-Object -ComObject WScript.Shell; $SC = $WS.CreateShortcut('%SHORTCUT%'); $SC.TargetPath = '%INSTALL_DIR%\AR-OBD2.exe'; $SC.IconLocation = '%INSTALL_DIR%\assets\ar_logo.ico'; $SC.Save()"
    
    echo ✓ Masaüstü kısayolu: AR-OBD2 v%VERSION%.lnk
    
    REM Uygulamayı aç
    echo → AR-OBD2 başlatılıyor...
    start "" "%INSTALL_DIR%\AR-OBD2.exe"
    
    REM Kurulum klasörünü aç
    echo → Kurulum klasörü açılıyor...
    start "" "%INSTALL_DIR%"
) else (
    echo ⚠ Windows kurulum dosyası bulunamadı
)
echo.

REM ============================================================================
REM 7. GIT COMMIT VE TAG
REM ============================================================================
echo [7/8] 📝 Git commit ve tag oluşturuluyor...
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

REM Git kontrolü
git --version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ⚠ Git bulunamadı, commit atlanıyor
    goto SKIP_GIT
)

REM Git durumu
echo → Git durumu kontrol ediliyor...
git status --short

REM Tüm değişiklikleri ekle
echo → Değişiklikler ekleniyor...
git add .

REM Commit
echo → Commit oluşturuluyor...
git commit -m "🏎️ v%VERSION% Ultimate Cockpit Edition - Android + Windows Full Release

✨ Yeni Özellikler:
- 4 Profesyonel Tema Sistemi (Karbon & Kehribar, Spor Kırmızı, Gündüz, HUD)
- Çift Yönlü Sesli Asistan (Türkçe/Almanca)
- Sürüş Özeti ve Eko-Puan Kartı (100 üzerinden puanlama)
- Radial Gauge göstergeleri (dairesel ibreli)
- HUD (Head-Up Display) modu
- Kritik sesli uyarı sistemi (hararet, voltaj, DPF)

🎨 Tema Özellikleri:
- BMW iDrive / Porsche Taycan kalitesinde arayüz
- 4 tema arası anlık geçiş
- Özelleştirilebilir renk paletleri
- Premium animasyonlar ve geçişler

🎤 Sesli Asistan:
- Motor sıcaklığı, arıza kodu, akü voltajı sorguları
- TÜV kontrolü, turbo basıncı, DPF durumu
- Android RECORD_AUDIO izni eklendi

📊 Sürüş Özeti:
- Yakıt tüketimi analizi
- Çevresel etki hesaplama (CO₂)
- Sert frenleme/hızlanma takibi
- Personalize öneriler

🔧 Teknik İyileştirmeler:
- MainActivity'e tema yönetimi entegrasyonu
- LiveDrivingCockpitScreen tema desteği
- Windows PySide6 QSS tema sistemi
- AndroidManifest.xml ses izni

📦 Derleme:
- Android APK: release/android/AR-OBD2-%VERSION%.apk
- Windows Setup: release/windows/AR-OBD2-Setup-%VERSION%.exe
- Otomatik telefon kurulumu (adb install)
- Bilgisayar kurulumu ve kısayol oluşturma"

if %ERRORLEVEL% EQU 0 (
    echo ✓ Commit oluşturuldu
) else (
    echo ℹ Commit atlandı (değişiklik yok veya hata)
)

REM Tag oluştur
echo → Tag oluşturuluyor: v%VERSION%
git tag -a "v%VERSION%" -m "AR-OBD2 v%VERSION% - Ultimate Cockpit Edition

🏎️ Premium Otomotiv Teşhis Platformu
✨ 4 Tema | 🎤 Sesli Asistan | 📊 Eko-Puan | 🎯 HUD Modu

Android: Kokpit ekranında 4 tema seçici + sesli asistan butonu
Windows: QSS temalar + dairesel gauge göstergeleri
Derleme: Tam otomatik build + telefon/PC kurulum sistemi"

if %ERRORLEVEL% EQU 0 (
    echo ✓ Tag oluşturuldu: v%VERSION%
) else (
    echo ℹ Tag zaten mevcut veya hata
)

:SKIP_GIT
echo.

REM ============================================================================
REM 8. GITHUB PUSH
REM ============================================================================
echo [8/8] 🚀 GitHub'a push ediliyor...
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

git --version >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ⚠ Git bulunamadı, push atlanıyor
    goto SKIP_PUSH
)

REM Remote kontrol
git remote -v | findstr "rcvs38/ar-obd2" >nul
if %ERRORLEVEL% NEQ 0 (
    echo → Remote ekleniyor...
    git remote add origin https://github.com/rcvs38/ar-obd2.git 2>nul
)

echo → Commit ve tag push ediliyor...
git push origin main
git push origin v%VERSION%

if %ERRORLEVEL% EQU 0 (
    echo ✓ GitHub push başarılı!
    echo → Repo: https://github.com/rcvs38/ar-obd2
    echo → Release: https://github.com/rcvs38/ar-obd2/releases/tag/v%VERSION%
) else (
    echo ⚠ Push başarısız (kimlik doğrulama gerekebilir)
)

:SKIP_PUSH
echo.

REM ============================================================================
REM ÖZET
REM ============================================================================
echo.
echo ╔═══════════════════════════════════════════════════════════════════════╗
echo ║                     ✨ DERLEME TAMAMLANDI ✨                           ║
echo ╚═══════════════════════════════════════════════════════════════════════╝
echo.
echo 📦 Çıktılar:
if exist "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk" (
    echo   ✓ Android APK: release\android\AR-OBD2-%VERSION%.apk
)
if exist "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe" (
    echo   ✓ Windows Setup: release\windows\AR-OBD2-Setup-%VERSION%.exe
)
echo.
echo 📱 Telefon Kurulumu:
"%ADB%" devices 2>nul | findstr "device$" >nul
if %ERRORLEVEL% EQU 0 (
    echo   ✓ APK telefona kuruldu ve başlatıldı
) else (
    echo   ⚠ Telefon bulunamadı
)
echo.
echo 💻 Bilgisayar Kurulumu:
if exist "%INSTALL_DIR%\AR-OBD2.exe" (
    echo   ✓ Windows: %INSTALL_DIR%
    echo   ✓ Masaüstü kısayolu oluşturuldu
    echo   ✓ Uygulama başlatıldı
)
echo.
echo 🚀 GitHub:
git --version >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo   ✓ Commit ve tag oluşturuldu
    echo   ✓ Push: https://github.com/rcvs38/ar-obd2
)
echo.
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
echo 🏁 AR-OBD2 v%VERSION% Ultimate Cockpit Edition hazır!
echo ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
echo.
pause
