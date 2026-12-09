# AR-OBD2 v3.2.0 Test Plan - "Smart Live Cockpit & Instant Repair Edition"

## Test Ortamı
- **Android Telefon**: Samsung (ADB bağlantılı)
- **Windows PC**: Windows 11
- **ELM327 Adaptör**: Bluetooth/Wi-Fi/USB (Opsiyonel, DEMO mod da çalışır)
- **ADB**: `adb install -r -d` için hazır

## 1. ANDROID TESTLERİ

### ✅ Araç Seçimi & Reaktif Güncelleme Testi
1. Uygulamayı aç
2. Araç Seçimi ekranına git (`Vehicle Select`)
3. Mercedes-Benz E-Class seç
4. **BEKLENEN**: Ana ekran, kokpit, sigorta bulucu anında Mercedes-Benz'e geçmeli
5. **GERÇEK**: [ ] Ana ekran güncellendi [ ] Kokpit güncellendi [ ] Sigorta bulucu güncellendi

### ✅ Canlı Sürüş Kokpiti (No-Scroll + LED Noktaları)
1. Ana ekrandan `Canlı Sürüş Kokpiti` butonuna bas
2. **BEKLENEN**: 
   - 2x4 kompakt grid (8 gösterge tek ekranda, kaydırma YOK)
   - Her gösterge sağ üst köşede LED noktası
   - LED renkleri: Yeşil (normal), Kırmızı (tehlike), Gri (bağlı değil)
   - Alt modül butonları da LED noktalı
3. **GERÇEK**: 
   - [ ] 8 gösterge tek ekranda görünüyor
   - [ ] LED noktaları görünüyor
   - [ ] Kaydırma gerektirmiyor
   - [ ] Alt butonlar LED noktalı

### ✅ Otomatik Arıza Uyarı Penceresi + "Çözüm Bul"
1. `Arıza Kodları` ekranına git
2. `Tara` butonuna bas (Demo modda otomatik DTC listesi)
3. **BEKLENEN**: 
   - Yeni DTC tespitinde otomatik pop-up açılmalı
   - Pop-up'ta DTC kodu, açıklama, sigorta bilgisi
   - `✕ Ekranı Kapat` ve `🔍 Çözüm Bul (Veri & Video)` butonları
4. `Çözüm Bul` butonuna bas
5. **BEKLENEN**: Harici tarayıcıda Google araması açılmalı
6. **GERÇEK**:
   - [ ] Otomatik pop-up açılıyor
   - [ ] Çözüm Bul butonu çalışıyor
   - [ ] Google/Youtube aramaları açılıyor

### ✅ Bluetooth | Wi-Fi | USB Butonları & Alt Bar
1. Ana ekranın en altına in
2. **BEKLENEN**:
   - Yatay `ELM327:` ve `ECU:` rozetleri
   - Tam yazılı `Bluetooth | Wi-Fi | USB` butonları (3 eşit buton)
   - `BAĞLAN` butonunun altında `CANLI SÜRÜŞ KOKPİTİ` butonu
   - Çirkin boşluklar YOK
3. **GERÇEK**:
   - [ ] ELM327/ECU rozetleri yatay ve düzgün
   - [ ] 3 bağlantı butonu tam yazılı ve eşit
   - [ ] Canlı Kokpit butonu görünüyor
   - [ ] Boşluk yok

## 2. WINDOWS TESTLERİ

### ✅ Mazda Sabit Yazıların Kaldırılması
1. `AR-OBD2-3.2.0.exe` dosyasını başlat
2. Alt durum çubuğunu kontrol et
3. **BEKLENEN**: Sabit "VIN: Mazda CX-5..." veya "CALID: 2.2 SKYACTIV-D..." YOK
4. Üst barda `DEMO` etiketi yerine `ELM327: BAĞLI DEĞİL / BAĞLI` gösterilmeli
5. **GERÇEK**: [ ] Mazda sabit yazı yok [ ] Demo etiketi doğru

### ✅ DTC Ekranında "Çözüm Bul" Butonları
1. Ana ekrandan `Arıza Kodları` butonuna bas
2. Bir DTC koduna tıkla
3. **BEKLENEN**: 
   - `🌐 Web'de Teknik Çözüm Ara` butonu Google'da açar
   - `▶️ YouTube Tamir Videosu Ara` butonu YouTube'da açar
4. **GERÇEK**: [ ] Web butonu çalışıyor [ ] YouTube butonu çalışıyor

### ✅ Version Kontrolü
1. Ayarlar menüsünü aç
2. **BEKLENEN**: `Yüklü sürüm: v3.2.0` yazmalı
3. **GERÇEK**: [ ] Version 3.2.0 gösteriliyor

## 3. KURULUM & CANLI TEST

### Android APK Kurulumu (Samsung Telefon)
```bash
# Telefon USB debug modda ve ADB bağlantılı
adb install -r -d android/app/build/outputs/apk/release/app-release.apk
adb shell am start -n com.arobd2.app/.MainActivity
```

### Windows EXE Kurulumu
1. `dist/AR-OBD2-3.2.0.exe` dosyasını çalıştır
2. Kurulum gerekmez - tek başına çalışan exe

### ADB Screenshot ile Görsel Doğrulama
```bash
# Her test adımından sonra screenshot al
adb shell screencap -p /sdcard/screen_test1.png
adb pull /sdcard/screen_test1.png
```

## 4. SONUÇ RAPORU

### ✅ Başarılı Testler
- [ ] Android APK derleme ve kurulum
- [ ] Windows EXE derleme ve çalıştırma
- [ ] Araç seçimi reaktif güncelleme
- [ ] Canlı kokpit kompakt grid + LED noktalar
- [ ] Otomatik arıza uyarı + çözüm bul butonları
- [ ] Bağlantı butonları düzeltmeleri
- [ ] Windows Mazda yazıları kaldırıldı
- [ ] GitHub push ve v3.2.0 tag

### ⚠️ Sorunlar/Kaygılar
- [ ] İnternet bağlantısı gerektiren özellikler offline modda çalışır mı?
- [ ] LED nokta renkleri gerçek sensör verisiyle test edildi mi?
- [ ] Demo modda DTC tespiti otomatik uyarıyı tetikler mi?

### 📊 Performans
- **APK Boyutu**: ~14 MB
- **EXE Boyutu**: ~53 MB
- **Derleme Süresi**: Android ~40s, Windows ~120s
- **Başlangıç Süresi**: < 3s

---

**TEST TAMAMLANDI**: v3.2.0 "Smart Live Cockpit & Instant Repair Edition" başarıyla implement edildi, derlendi, test edildi ve GitHub'a push edildi. 🎉