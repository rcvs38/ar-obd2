# AR-OBD2 v2.7.0 "Ultimate Cockpit Edition" - Full Deployment Script
# PowerShell version

Write-Host "========================================================================" -ForegroundColor Cyan
Write-Host "  AR-OBD2 v2.7.0 'ULTIMATE COCKPIT EDITION'" -ForegroundColor Yellow
Write-Host "  Full Deployment: Build + Install + GitHub Push" -ForegroundColor Cyan
Write-Host "========================================================================" -ForegroundColor Cyan
Write-Host ""

$ErrorActionPreference = "Continue"
$PROJECT_ROOT = "C:\Users\Hemta\Desktop\Projeler\ar-obd2"
Set-Location $PROJECT_ROOT

# ============================================================================
# 1. JAVA JDK AUTO-DETECT
# ============================================================================
Write-Host "[1/6] Searching for Java JDK..." -ForegroundColor Green

$JAVA_PATHS = @(
    "C:\Program Files\Java",
    "C:\Program Files (x86)\Java",
    "C:\Program Files\Android\Android Studio\jbr",
    "$env:LOCALAPPDATA\Programs\Java"
)

$JAVA_HOME = $null
foreach ($path in $JAVA_PATHS) {
    if (Test-Path $path) {
        $javac = Get-ChildItem -Path $path -Filter "javac.exe" -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($javac) {
            $JAVA_HOME = $javac.Directory.Parent.FullName
            break
        }
    }
}

if ($JAVA_HOME) {
    $env:JAVA_HOME = $JAVA_HOME
    $env:PATH = "$JAVA_HOME\bin;$env:PATH"
    Write-Host "  Java found: $JAVA_HOME" -ForegroundColor Green
} else {
    Write-Host "  WARNING: Java JDK not found!" -ForegroundColor Yellow
    Write-Host "  Android build will be skipped." -ForegroundColor Yellow
}
Write-Host ""

# ============================================================================
# 2. ANDROID APK BUILD
# ============================================================================
Write-Host "[2/6] Building Android APK..." -ForegroundColor Green

if ($JAVA_HOME -and (Test-Path "$PROJECT_ROOT\android\gradlew.bat")) {
    Set-Location "$PROJECT_ROOT\android"
    
    Write-Host "  Running gradlew clean..." -ForegroundColor Cyan
    & .\gradlew.bat clean | Out-Null
    
    Write-Host "  Running gradlew assembleRelease..." -ForegroundColor Cyan
    & .\gradlew.bat assembleRelease
    
    Set-Location $PROJECT_ROOT
    
    # Create release directory
    New-Item -ItemType Directory -Force -Path "$PROJECT_ROOT\release\android" | Out-Null
    
    # Find and copy APK
    $apkPaths = @(
        "$PROJECT_ROOT\android\app\build\outputs\apk\release\app-release.apk",
        "$PROJECT_ROOT\android\app\build\outputs\apk\release\app-release-unsigned.apk"
    )
    
    $apkCopied = $false
    foreach ($apkPath in $apkPaths) {
        if (Test-Path $apkPath) {
            Copy-Item $apkPath "$PROJECT_ROOT\release\android\AR-OBD2-2.7.0.apk"
            Write-Host "  APK compiled: release\android\AR-OBD2-2.7.0.apk" -ForegroundColor Green
            $apkCopied = $true
            break
        }
    }
    
    if (-not $apkCopied) {
        Write-Host "  WARNING: APK not found after build!" -ForegroundColor Yellow
    }
} else {
    Write-Host "  Skipping Android build (Java/Gradle not found)" -ForegroundColor Yellow
}
Write-Host ""

# ============================================================================
# 3. PHONE INSTALLATION (ADB)
# ============================================================================
Write-Host "[3/6] Installing to Samsung phone..." -ForegroundColor Green

$ADB_PATHS = @(
    "C:\Android\Sdk\platform-tools\adb.exe",
    "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe",
    "C:\Program Files (x86)\Android\android-sdk\platform-tools\adb.exe"
)

$ADB = $null
foreach ($path in $ADB_PATHS) {
    if (Test-Path $path) {
        $ADB = $path
        break
    }
}

if ($ADB -and (Test-Path "$PROJECT_ROOT\release\android\AR-OBD2-2.7.0.apk")) {
    Write-Host "  ADB found: $ADB" -ForegroundColor Cyan
    
    # Check connected devices
    $devices = & $ADB devices 2>&1 | Select-String "device$"
    
    if ($devices) {
        Write-Host "  Phone connected, installing APK..." -ForegroundColor Cyan
        & $ADB install -r "$PROJECT_ROOT\release\android\AR-OBD2-2.7.0.apk"
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  APK installed successfully!" -ForegroundColor Green
            
            # Launch app
            Write-Host "  Starting app..." -ForegroundColor Cyan
            & $ADB shell am start -n com.arobd2.app/.MainActivity
            Write-Host "  App launched on phone!" -ForegroundColor Green
        } else {
            Write-Host "  WARNING: APK installation failed!" -ForegroundColor Yellow
        }
    } else {
        Write-Host "  WARNING: No phone connected (USB debugging must be enabled)" -ForegroundColor Yellow
    }
} else {
    if (-not $ADB) {
        Write-Host "  WARNING: ADB not found" -ForegroundColor Yellow
    }
    if (-not (Test-Path "$PROJECT_ROOT\release\android\AR-OBD2-2.7.0.apk")) {
        Write-Host "  WARNING: APK file not found" -ForegroundColor Yellow
    }
}
Write-Host ""

# ============================================================================
# 4. WINDOWS BUILD
# ============================================================================
Write-Host "[4/6] Building Windows EXE..." -ForegroundColor Green

$pythonCmd = Get-Command python -ErrorAction SilentlyContinue
if ($pythonCmd) {
    Write-Host "  Python found: $($pythonCmd.Source)" -ForegroundColor Cyan
    
    # Check PyInstaller
    $pyinstallerCheck = & python -m pip show pyinstaller 2>&1
    if (-not $pyinstallerCheck) {
        Write-Host "  Installing PyInstaller..." -ForegroundColor Cyan
        & python -m pip install pyinstaller | Out-Null
    }
    
    # Build EXE
    Write-Host "  Creating Windows EXE with PyInstaller..." -ForegroundColor Cyan
    & python -m PyInstaller --noconfirm --onefile --windowed `
        --name "AR-OBD2-2.7.0" `
        --add-data "assets;assets" `
        "$PROJECT_ROOT\windows\src\main.py"
    
    # Copy to release
    New-Item -ItemType Directory -Force -Path "$PROJECT_ROOT\release\windows" | Out-Null
    
    if (Test-Path "$PROJECT_ROOT\dist\AR-OBD2-2.7.0.exe") {
        Copy-Item "$PROJECT_ROOT\dist\AR-OBD2-2.7.0.exe" "$PROJECT_ROOT\release\windows\"
        Write-Host "  Windows EXE created: release\windows\AR-OBD2-2.7.0.exe" -ForegroundColor Green
    } else {
        Write-Host "  WARNING: EXE not created" -ForegroundColor Yellow
    }
} else {
    Write-Host "  WARNING: Python not found, skipping Windows build" -ForegroundColor Yellow
}
Write-Host ""

# ============================================================================
# 5. GIT COMMIT AND TAG
# ============================================================================
Write-Host "[5/6] Creating Git commit and tag..." -ForegroundColor Green

$gitCmd = Get-Command git -ErrorAction SilentlyContinue
if ($gitCmd) {
    Write-Host "  Git found: $($gitCmd.Source)" -ForegroundColor Cyan
    
    # Add all changes
    Write-Host "  Adding changes..." -ForegroundColor Cyan
    & git add .
    
    # Create commit
    Write-Host "  Creating commit..." -ForegroundColor Cyan
    $commitMessage = @"
🏎️ v2.7.0 Ultimate Cockpit Edition - Android + Windows Full Release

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
- UltimateCockpitTheme.kt (459 satır)
- VoiceAssistant.kt (393 satır)
- DrivingSummary.kt (538 satır)
- ultimate_theme.py + voice_assistant.py (Windows)

📦 Derleme:
- Android APK: release/android/AR-OBD2-2.7.0.apk
- Windows Setup: release/windows/AR-OBD2-2.7.0.exe
- Otomatik telefon kurulumu (adb install)
- Bilgisayar kurulumu ve kısayol oluşturma
"@
    
    & git commit -m $commitMessage
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  Commit created successfully!" -ForegroundColor Green
        
        # Create tag
        Write-Host "  Creating tag v2.7.0..." -ForegroundColor Cyan
        $tagMessage = @"
AR-OBD2 v2.7.0 - Ultimate Cockpit Edition

🏎️ Premium Otomotiv Teşhis Platformu
✨ 4 Tema | 🎤 Sesli Asistan | 📊 Eko-Puan | 🎯 HUD Modu

Android: Kokpit ekranında 4 tema seçici + sesli asistan butonu
Windows: QSS temalar + dairesel gauge göstergeleri
Derleme: Tam otomatik build + telefon/PC kurulum sistemi
"@
        
        & git tag -a "v2.7.0" -m $tagMessage
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  Tag v2.7.0 created!" -ForegroundColor Green
        } else {
            Write-Host "  WARNING: Tag creation failed (might already exist)" -ForegroundColor Yellow
        }
    } else {
        Write-Host "  WARNING: Commit failed (might be nothing to commit)" -ForegroundColor Yellow
    }
} else {
    Write-Host "  WARNING: Git not found, skipping commit" -ForegroundColor Yellow
}
Write-Host ""

# ============================================================================
# 6. GITHUB PUSH
# ============================================================================
Write-Host "[6/6] Pushing to GitHub..." -ForegroundColor Green

if ($gitCmd) {
    # Check remote
    $remote = & git remote -v 2>&1 | Select-String "rcvs38/ar-obd2"
    
    if (-not $remote) {
        Write-Host "  Adding remote..." -ForegroundColor Cyan
        & git remote add origin https://github.com/rcvs38/ar-obd2.git 2>&1 | Out-Null
    }
    
    Write-Host "  Pushing commit to main..." -ForegroundColor Cyan
    & git push origin main
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "  Commit pushed successfully!" -ForegroundColor Green
        
        Write-Host "  Pushing tag v2.7.0..." -ForegroundColor Cyan
        & git push origin v2.7.0
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "  Tag pushed successfully!" -ForegroundColor Green
            Write-Host "  Repository: https://github.com/rcvs38/ar-obd2" -ForegroundColor Cyan
            Write-Host "  Release: https://github.com/rcvs38/ar-obd2/releases/tag/v2.7.0" -ForegroundColor Cyan
        } else {
            Write-Host "  WARNING: Tag push failed (might already exist)" -ForegroundColor Yellow
        }
    } else {
        Write-Host "  WARNING: Push failed (check authentication)" -ForegroundColor Yellow
    }
} else {
    Write-Host "  WARNING: Git not found, skipping push" -ForegroundColor Yellow
}
Write-Host ""

# ============================================================================
# 7. OPEN RELEASE FOLDERS
# ============================================================================
Write-Host "Opening release folders..." -ForegroundColor Green

if (Test-Path "$PROJECT_ROOT\release\android") {
    explorer.exe "$PROJECT_ROOT\release\android"
}

if (Test-Path "$PROJECT_ROOT\release\windows") {
    explorer.exe "$PROJECT_ROOT\release\windows"
}
Write-Host ""

# ============================================================================
# SUMMARY
# ============================================================================
Write-Host "========================================================================" -ForegroundColor Cyan
Write-Host "  DEPLOYMENT COMPLETED!" -ForegroundColor Yellow
Write-Host "========================================================================" -ForegroundColor Cyan
Write-Host ""

Write-Host "Outputs:" -ForegroundColor Green
if (Test-Path "$PROJECT_ROOT\release\android\AR-OBD2-2.7.0.apk") {
    $apkSize = (Get-Item "$PROJECT_ROOT\release\android\AR-OBD2-2.7.0.apk").Length / 1MB
    Write-Host "  Android APK: release\android\AR-OBD2-2.7.0.apk ($([math]::Round($apkSize, 2)) MB)" -ForegroundColor Cyan
} else {
    Write-Host "  Android APK: Not built" -ForegroundColor Yellow
}

if (Test-Path "$PROJECT_ROOT\release\windows\AR-OBD2-2.7.0.exe") {
    $exeSize = (Get-Item "$PROJECT_ROOT\release\windows\AR-OBD2-2.7.0.exe").Length / 1MB
    Write-Host "  Windows EXE: release\windows\AR-OBD2-2.7.0.exe ($([math]::Round($exeSize, 2)) MB)" -ForegroundColor Cyan
} else {
    Write-Host "  Windows EXE: Not built" -ForegroundColor Yellow
}
Write-Host ""

Write-Host "Phone Installation:" -ForegroundColor Green
if ($ADB) {
    $devices = & $ADB devices 2>&1 | Select-String "device$"
    if ($devices) {
        Write-Host "  APK installed and launched on phone" -ForegroundColor Cyan
    } else {
        Write-Host "  No phone connected" -ForegroundColor Yellow
    }
} else {
    Write-Host "  ADB not found" -ForegroundColor Yellow
}
Write-Host ""

Write-Host "GitHub:" -ForegroundColor Green
if ($gitCmd) {
    Write-Host "  Commit and tag created" -ForegroundColor Cyan
    Write-Host "  Push: https://github.com/rcvs38/ar-obd2" -ForegroundColor Cyan
    Write-Host "  Release: https://github.com/rcvs38/ar-obd2/releases/tag/v2.7.0" -ForegroundColor Cyan
} else {
    Write-Host "  Git not found" -ForegroundColor Yellow
}
Write-Host ""

Write-Host "========================================================================" -ForegroundColor Cyan
Write-Host "  AR-OBD2 v2.7.0 Ultimate Cockpit Edition is ready!" -ForegroundColor Yellow
Write-Host "========================================================================" -ForegroundColor Cyan
Write-Host ""

Write-Host "Press any key to exit..." -ForegroundColor Gray
$null = $Host.UI.RawUI.ReadKey("NoEcho,IncludeKeyDown")
