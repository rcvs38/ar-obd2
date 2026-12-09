# AR-OBD2 v3.1.3 Release Notes

## 🚀 Yayın Tarihi: 09 Aralık 2024

### ✅ Düzeltilen Hatalar

#### Android (Telefon)

1. **✅ ARAÇ SEÇİMİ GÜNCELLENMEMESİ HATASI DÜZELTİLDİ**
   - Kullanıcı araç seçimi ekranından yeni bir araç seçtiğinde, Ana Ekran, Kokpit, Sigorta Bulucu ve Check-In ekranlarındaki araç adı **anında** güncelleniyor
   - `Prefs.selectedVehicleId` reaktif `mutableStateOf` ile takip ediliyor
   - Uygulama kapatılıp açıldığında da seçilen araç korunuyor

2. **✅ ALT BAĞLANTI ÇUBUĞU DÜZEN HATASI DÜZELTİLDİ**
   - `ELM327` ve `ECU` durum rozetleri artık **tek satırda yatay** olarak gösteriliyor
   - Durum göstergeleri: `🟢 ELM327: Bağlı` / `🔴 ELM327: Bağlı Değil`
   - Bağlantı seçim butonları artık **tam yazılı**: `Bluetooth` | `Wi-Fi` | `USB` (hiçbir harf kesilmiyor)
   - Butonlar eşit genişlikte (`weight(1f)`) ve 3 sütunda düzenli

3. **✅ ÜST BAR TEMİZLENDİ**
   - Sol tarafta sadece **`AR-OBD2`** başlığı ve seçili araç adı gösteriliyor
   - Uzun `(2002-2009...)` yıl aralığı metni üst bardan kaldırıldı
   - Sağ üstteki **Mikrofon 🎤** ikonu artık parlak kehribar/beyaz renkte ve belirgin

4. **✅ ANA EKRAN DÜZEN İYİLEŞTİRMESİ**
   - Orta karttaki tekrar eden ikinci sarı `"BAĞLAN"` butonu kaldırıldı
   - Orta kart sadece **Seçili Araç Bilgisi + Akü Voltajı** gösteriyor (dokunulduğunda Araç Seçim ekranı açılıyor)
   - Modül kartları daha kompakt ve şık tasarlandı
   - **TÜM 10 MODÜL KARTI** ekranda tam olarak görünüyor (kaydırılabilir):
     1. Arıza Bul & Sil
     2. Araç Satın Alma Ekspertiz & KM
     3. TÜV/AU Kontrolü
     4. Sürüş & Eko-Puan
     5. Enjektör & Turbo/DPF
     6. Sigorta & Elektrik Bulucu
     7. Servis & Bakım
     8. Tam Check-In Radarı
     9. Çoklu ECU Tarama
     10. Canlı Sensör Listesi
   - Alt taraftaki çirkin büyük boşluk tamamen kaldırıldı
   - **`CANLI SÜRÜŞ KOKPİTİ`** butonu Samsung 3 tuşunun üzerinde `navigationBarsPadding()` ile düzgün konumlandı

#### Windows (PC)

1. **✅ DURUM ÇUBUĞU SABİT MAZDA YAZISI KALDIRILDI**
   - En alt durum çubuğundaki sabit yazılmış `"VIN: Mazda CX-5 (KE Facelift) - 7118/AFE"` ve `"CALID: 2.2 SKYACTIV-D 175 AWD (SH-VPTS)"` metinleri tamamen kaldırıldı
   - Yerine **seçili aracın gerçek marka/model adı** gösteriliyor
   - **Gerçek VIN** okunduğunda gösteriliyor (okunmadıysa `"VIN: Bekleniyor / N/A"`)
   - **Gerçek ECU protokolü** gösteriliyor
   - Üst bardaki `"ECU ID: 7E8"` etiketi `"ELM327: BAĞLI DEĞİL / NOT CONNECTED"` olarak değiştirildi ve bağlandığında yeşil renkte `"ELM327: BAĞLI / CONNECTED ✓"` gösteriliyor

### 📦 Versiyon Bilgileri

- **Android**: `versionCode = 43`, `versionName = "3.1.3"`
- **Windows**: `APP_VERSION = "3.1.3"`

### 🔧 Teknik Detaylar

- Compose reaktif state yönetimi optimize edildi
- Layout spacing ve padding değerleri hassas ayarlandı
- Tüm ekranlarda araç bilgisi otomatik senkronizasyonu sağlandı
- Windows LiveData'ya `vin` alanı eklendi

### 📱 Kurulum

#### Android
```bash
adb install -r -d release/android/AR-OBD2-3.1.3.apk
```

#### Windows
```
release/windows/AR-OBD2-3.1.3.exe
```

---

**Geliştirici**: rcvs38  
**Repository**: https://github.com/rcvs38/ar-obd2  
**Lisans**: MIT
