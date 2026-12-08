@echo off
setlocal enabledelayedexpansion

echo ========================================================================
echo   AR-OBD2 v2.7.0 "ULTIMATE COCKPIT EDITION"
echo   Full Build System
echo ========================================================================
echo.

set VERSION=2.7.0
set PROJECT_ROOT=%~dp0
set ANDROID_HOME=C:\Android\Sdk
set ADB=%ANDROID_HOME%\platform-tools\adb.exe

echo [1/8] Setting up environment...

REM Find Java JDK
set JAVA_HOME=
if exist "C:\Program Files\Java\jdk-17" (
    set JAVA_HOME=C:\Program Files\Java\jdk-17
) else if exist "C:\Program Files\Java\jdk-11" (
    set JAVA_HOME=C:\Program Files\Java\jdk-11
) else if exist "C:\Program Files\Android\Android Studio\jbr" (
    set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
)

echo   Android SDK: %ANDROID_HOME%
echo   Java JDK: %JAVA_HOME%
echo.

echo [2/8] Cleaning previous builds...
if exist "%PROJECT_ROOT%release" rmdir /s /q "%PROJECT_ROOT%release" 2>nul
mkdir "%PROJECT_ROOT%release" 2>nul
mkdir "%PROJECT_ROOT%release\android" 2>nul
mkdir "%PROJECT_ROOT%release\windows" 2>nul
echo   Done.
echo.

echo [3/8] Building Android APK...
cd "%PROJECT_ROOT%android"

if exist "gradlew.bat" (
    echo   Running gradlew clean...
    call gradlew.bat clean
    
    echo   Running gradlew assembleRelease...
    call gradlew.bat assembleRelease
    
    if exist "app\build\outputs\apk\release\app-release.apk" (
        copy "app\build\outputs\apk\release\app-release.apk" "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk"
        echo   APK compiled: release\android\AR-OBD2-%VERSION%.apk
    ) else if exist "app\build\outputs\apk\release\app-release-unsigned.apk" (
        copy "app\build\outputs\apk\release\app-release-unsigned.apk" "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk"
        echo   APK compiled (unsigned): release\android\AR-OBD2-%VERSION%.apk
    ) else (
        echo   ERROR: APK not found!
    )
) else (
    echo   ERROR: gradlew.bat not found!
)

cd "%PROJECT_ROOT%"
echo.

echo [4/8] Building Windows executable...
python --version >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    pip show pyinstaller >nul 2>&1
    if %ERRORLEVEL% NEQ 0 (
        echo   Installing PyInstaller...
        pip install pyinstaller
    )
    
    echo   Creating Windows EXE...
    pyinstaller --noconfirm --onefile --windowed --name "AR-OBD2-%VERSION%" --add-data "%PROJECT_ROOT%assets;assets" "%PROJECT_ROOT%windows\src\main.py"
    
    if exist "%PROJECT_ROOT%dist\AR-OBD2-%VERSION%.exe" (
        copy "%PROJECT_ROOT%dist\AR-OBD2-%VERSION%.exe" "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe"
        echo   Windows EXE created: release\windows\AR-OBD2-Setup-%VERSION%.exe
    )
) else (
    echo   WARNING: Python not found, skipping Windows build
)
echo.

echo [5/8] Installing APK to phone...
if exist "%ADB%" (
    "%ADB%" devices | findstr "device$" >nul
    if %ERRORLEVEL% EQU 0 (
        echo   Phone found, installing APK...
        "%ADB%" install -r "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk"
        
        echo   Starting app...
        "%ADB%" shell am start -n com.arobd2.app/.MainActivity
        echo   Done!
    ) else (
        echo   WARNING: No phone connected (USB debugging must be enabled)
    )
) else (
    echo   WARNING: ADB not found at %ADB%
)
echo.

echo [6/8] Installing Windows version...
set INSTALL_DIR=%LOCALAPPDATA%\AR-OBD2

if exist "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe" (
    echo   Creating installation directory: %INSTALL_DIR%
    
    if exist "%INSTALL_DIR%" rmdir /s /q "%INSTALL_DIR%" 2>nul
    mkdir "%INSTALL_DIR%" 2>nul
    
    copy "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe" "%INSTALL_DIR%\AR-OBD2.exe"
    
    if exist "%PROJECT_ROOT%assets" (
        xcopy /E /I /Y "%PROJECT_ROOT%assets" "%INSTALL_DIR%\assets" >nul 2>&1
    )
    
    echo   Installation completed: %INSTALL_DIR%
    
    echo   Creating desktop shortcut...
    powershell -Command "$WS = New-Object -ComObject WScript.Shell; $SC = $WS.CreateShortcut('%USERPROFILE%\Desktop\AR-OBD2 v%VERSION%.lnk'); $SC.TargetPath = '%INSTALL_DIR%\AR-OBD2.exe'; $SC.Save()"
    
    echo   Starting application...
    start "" "%INSTALL_DIR%\AR-OBD2.exe"
    
    echo   Opening installation folder...
    start "" "%INSTALL_DIR%"
) else (
    echo   WARNING: Windows installer not found
)
echo.

echo [7/8] Creating Git commit and tag...
git --version >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo   Adding changes...
    git add .
    
    echo   Creating commit...
    git commit -m "v%VERSION% Ultimate Cockpit Edition - Android + Windows Full Release"
    
    echo   Creating tag...
    git tag -a "v%VERSION%" -m "AR-OBD2 v%VERSION% - Ultimate Cockpit Edition"
    
    echo   Done!
) else (
    echo   WARNING: Git not found, skipping commit
)
echo.

echo [8/8] Pushing to GitHub...
git --version >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    git remote -v | findstr "rcvs38/ar-obd2" >nul
    if %ERRORLEVEL% NEQ 0 (
        echo   Adding remote...
        git remote add origin https://github.com/rcvs38/ar-obd2.git 2>nul
    )
    
    echo   Pushing commit and tag...
    git push origin main
    git push origin v%VERSION%
    
    echo   Done!
    echo   Repository: https://github.com/rcvs38/ar-obd2
    echo   Release: https://github.com/rcvs38/ar-obd2/releases/tag/v%VERSION%
) else (
    echo   WARNING: Git not found, skipping push
)
echo.

echo ========================================================================
echo   BUILD COMPLETED!
echo ========================================================================
echo.
echo Outputs:
if exist "%PROJECT_ROOT%release\android\AR-OBD2-%VERSION%.apk" (
    echo   Android APK: release\android\AR-OBD2-%VERSION%.apk
)
if exist "%PROJECT_ROOT%release\windows\AR-OBD2-Setup-%VERSION%.exe" (
    echo   Windows Setup: release\windows\AR-OBD2-Setup-%VERSION%.exe
)
echo.
echo Phone Installation:
"%ADB%" devices 2>nul | findstr "device$" >nul
if %ERRORLEVEL% EQU 0 (
    echo   APK installed and started on phone
) else (
    echo   No phone connected
)
echo.
echo Computer Installation:
if exist "%INSTALL_DIR%\AR-OBD2.exe" (
    echo   Windows: %INSTALL_DIR%
    echo   Desktop shortcut created
    echo   Application started
)
echo.
echo GitHub:
git --version >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    echo   Commit and tag created
    echo   Push: https://github.com/rcvs38/ar-obd2
)
echo.
echo AR-OBD2 v%VERSION% Ultimate Cockpit Edition is ready!
echo.
pause
