# 📤 GitHub'a Yükleme & Otomatik .apk / .exe Derleme Rehberi

Bu rehber, AR-OBD2 kaynak kodlarını GitHub'a yükleyip **ilk kurulum paketlerini tek tıkla üretmenizi** sağlar.

## Adım 1 — GitHub deposu oluştur
1. [github.com/new](https://github.com/new) adresinde yeni bir repo açın, ör. `ar-obd2`.
2. Repo'yu yerel klasörle bağlayın:

```powershell
cd "AR-OBD2"
git init
git add .
git commit -m "v1.0.1 - AR-OBD2 ilk yukleme (TR/DE, 11 gosterge, sigorta, CI/CD)"
git branch -M main
git remote add origin https://github.com/<KULLANICI-ADI>/ar-obd2.git
```

> Not: Üst dizin (KAYTOM) ayrı bir repo ise `AR-OBD2` alt klasörünü bağımsız repo yapın veya KAYTOM'a alt klasör olarak ekleyin (AGENTS.md kuralları KAYTOM repo'suna uygulanır; AR-OBD2 kendi repo/varlıklarını üretir).

## Adım 2 — GitHubActions'a izin ver
Ayarlar → **Actions → General → Workflow permissions → "Read and write permissions"** seçin (Release oluşturabilmesi için).

## Adım 3 — tag at ve push et (CI'yi tetikler)
```powershell
git tag v1.0.1
git push origin main
git push origin v1.0.1
```

## Adım 4 — CI'yi izle
1. GitHub → **Actions** sekmesi → `build-and-release` çalışması.
2. Üç iş paralel çalışır: `build-android`, `build-windows`, ardından `release`.
3. `v1.0.1` tag'ı geldiğinde `release` işi otomatik olarak **GitHub Releases** sayfasına şu varlıkları yükler:
   - `AR-OBD2.apk`
   - `AR-OBD2-1.0.1.apk`
   - `AR-OBD2_Setup-1.0.1.exe`
   - `KAYTOM-GUNCEL.apk`

## Adım 5 — Manuel yükleme (CI gerekmezse)
```powershell
npm install -g @softprops/gh-oauth  # gerek yok
# gh CLI ile:
$env:GH_TOKEN = "ghp_XXX"
node scripts/gh-upload.mjs v1.0.1 release/AR-OBD2.apk release/AR-OBD2_Setup-1.0.1.exe
```
veya doğrudan:
```powershell
gh release create v1.0.1 --repo <kullanici>/ar-obd2 --generate-notes
gh release upload v1.0.1 release/*.apk release/*.exe --repo <kullanici>/ar-obd2
```

## Adım 6 — Uygulama içi otomatik güncelleme
- Android (`GitHubAutoUpdater.kt`): `repo` değişkenini `<kullanici>/ar-obd2` yapın. Her açılışta en son release'i kontrol eder, yeni sürüm varsa APK'yı indirip kurulumu başlatır.
- Windows (`main.py`): Ayarlar ekranından kontrol; release sayfası tarayıcıda açılır.

## Versiyon artırma
- `android/app/build.gradle.kts` → `versionCode +1`, `versionName` güncelle
- `windows/AR-OBD2_Setup.iss` → `MyAppVersion`
- `BUILD_ALL.bat` ve CI'deki `VERSION` değişkeni
- Push + yeni tag: `git tag v1.0.2 && git push origin v1.0.2`
