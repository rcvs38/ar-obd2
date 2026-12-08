@echo off
echo ========================================================================
echo   AR-OBD2 v2.7.0 Status Check
echo ========================================================================
echo.

set PROJECT_ROOT=%~dp0

echo [1] Checking Android APK...
if exist "%PROJECT_ROOT%release\android\AR-OBD2-2.7.0.apk" (
    echo   OK - APK exists: release\android\AR-OBD2-2.7.0.apk
    for %%F in ("%PROJECT_ROOT%release\android\AR-OBD2-2.7.0.apk") do echo   Size: %%~zF bytes
) else (
    echo   WARNING - APK not found
)
echo.

echo [2] Checking Windows EXE...
if exist "%PROJECT_ROOT%release\windows\AR-OBD2-2.7.0.exe" (
    echo   OK - EXE exists: release\windows\AR-OBD2-2.7.0.exe
    for %%F in ("%PROJECT_ROOT%release\windows\AR-OBD2-2.7.0.exe") do echo   Size: %%~zF bytes
) else (
    echo   WARNING - EXE not found
)
echo.

echo [3] Checking Documentation...
set DOC_COUNT=0
if exist "%PROJECT_ROOT%CHANGELOG.md" set /a DOC_COUNT+=1
if exist "%PROJECT_ROOT%README.md" set /a DOC_COUNT+=1
if exist "%PROJECT_ROOT%v2.7.0_ULTIMATE_COCKPIT_SUMMARY.md" set /a DOC_COUNT+=1
if exist "%PROJECT_ROOT%DEPLOYMENT_STATUS_v2.7.0.md" set /a DOC_COUNT+=1
if exist "%PROJECT_ROOT%QUICK_START_v2.7.0.md" set /a DOC_COUNT+=1
if exist "%PROJECT_ROOT%v2.7.0_RELEASE_NOTES.md" set /a DOC_COUNT+=1
if exist "%PROJECT_ROOT%FINAL_DEPLOYMENT_REPORT_v2.7.0.md" set /a DOC_COUNT+=1
echo   OK - %DOC_COUNT%/7 documentation files exist
echo.

echo [4] Checking Source Code...
set CODE_COUNT=0
if exist "%PROJECT_ROOT%android\app\src\main\java\com\arobd2\app\UltimateCockpitTheme.kt" set /a CODE_COUNT+=1
if exist "%PROJECT_ROOT%android\app\src\main\java\com\arobd2\app\VoiceAssistant.kt" set /a CODE_COUNT+=1
if exist "%PROJECT_ROOT%android\app\src\main\java\com\arobd2\app\DrivingSummary.kt" set /a CODE_COUNT+=1
if exist "%PROJECT_ROOT%windows\src\ultimate_theme.py" set /a CODE_COUNT+=1
if exist "%PROJECT_ROOT%windows\src\voice_assistant.py" set /a CODE_COUNT+=1
echo   OK - %CODE_COUNT%/5 source code files exist
echo.

echo [5] Checking Git Status...
where git >nul 2>&1
if %ERRORLEVEL% EQU 0 (
    git rev-parse --verify v2.7.0 >nul 2>&1
    if %ERRORLEVEL% EQU 0 (
        echo   OK - Git tag v2.7.0 exists
    ) else (
        echo   WARNING - Git tag v2.7.0 not found
    )
) else (
    echo   WARNING - Git not installed
)
echo.

echo ========================================================================
echo   Status Check Complete
echo ========================================================================
pause
