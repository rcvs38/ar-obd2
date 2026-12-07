@echo off
REM ============================================================================
REM AR-OBD2 — BUILD_ALL.bat  (Tek tik ile yerel derleme + GitHub yukleme)
REM ----------------------------------------------------------------------------
REM 1) Windows EXE  : PyInstaller (windows\build_windows.bat)
REM 2) Android APK  : Gradle assembleDebug  (android\gradlew)
REM 3) GitHub push  : git add/commit/push + tag v<version> + CI yayini
REM ============================================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"
if not exist ".\windows\src\main.py" cd /d "%~dp0AR-OBD2" 2>nul
if not exist ".\windows\src\main.py" (
    echo [HATA] windows\src\main.py bulunamadi. Bat dosyasini AR-OBD2 klasorune koyun.
    pause
    exit /b 1
)

echo ============================================================
echo   AR-OBD2 — BUILD ALL  (Windows EXE + Android APK + GitHub)
echo ============================================================

set VERSION=2.2.2

echo.
echo [1/4] Windows EXE derleniyor...
call windows\build_windows.bat
if errorlevel 1 ( echo [HATA] Windows build basarisiz & pause & exit /b 1 )

echo.
echo [2/4] Android APK derleniyor (gradlew)...
if exist android\gradlew.bat (
    pushd android
    call gradlew.bat assembleDebug --no-daemon
    popd
) else (
    echo   gradlew bulunamadi; yerel Android SDK/gradle ile derleyin:
    echo   cd android ^&^& gradle assembleDebug
)
if not exist android\app\build\outputs\apk\debug\*.apk (
    echo   [UYARI] APK uretilemedi (Android SDK gerekli). EXE tamam.
)

echo.
echo [3/4] Cikti dosyalari toplaniyor...
mkdir "%~dp0release" 2>nul
if exist android\app\build\outputs\apk\debug\app-debug.apk (
    copy /y android\app\build\outputs\apk\debug\app-debug.apk "%~dp0release\AR-OBD2.apk" >nul
    copy /y android\app\build\outputs\apk\debug\app-debug.apk "%~dp0release\AR-OBD2-!VERSION!.apk" >nul
    echo   -> release\AR-OBD2.apk
)
if exist windows\dist\AR-OBD2.exe (
    if exist windows\Output\*.exe (
        copy /y windows\Output\*.exe "%~dp0release\" >nul
        echo   -> release\AR-OBD2_Setup-!VERSION!.exe
    ) else (
        copy /y windows\dist\AR-OBD2.exe "%~dp0release\AR-OBD2_Setup-!VERSION!.exe" >nul
        echo   -> release\AR-OBD2_Setup-!VERSION!.exe  (Inno Setup ile kurulum paketine donusturun)
    )
)

echo.
echo [4/4] GitHub'a push ve tag (opsiyonel — GITHUB_REPO_HAZIRSA)...
set /p YAYINLA=GitHub release olusturulsun mu? (E/H): 
if /i "!YAYINLA!"=="E" (
    git add -A
    git commit -m "v!VERSION! - AR-OBD2"
    git push origin main
    git tag v!VERSION!
    git push origin v!VERSION!
    echo   CI basladi. GitHub Actions -> Releases sayfasini izleyin.
)

echo.
echo ============================================================
echo   Bitti. Cikti: release\ klasoru + GitHub Releases
echo   CI varliklari: AR-OBD2.apk / AR-OBD2-<v>.apk / AR-OBD2_Setup-<v>.exe
echo ============================================================
pause
