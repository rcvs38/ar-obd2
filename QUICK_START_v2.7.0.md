# 🏎️ AR-OBD2 v2.7.0 "Ultimate Cockpit Edition" - Hızlı Başlangıç

## 🎯 Yeni Neler Var?

### 1️⃣ **4 Profesyonel Tema**
Kokpit ekranının üst barında tema seçici butonu ile:
- 🏎️ **Karbon & Kehribar** - Karbon siyahı + neon kehribar (varsayılan)
- 🔴 **Spor Kırmızı** - Premium gece modu
- ☀️ **Gündüz Modu** - Güneş altında okunabilir
- 🎯 **HUD Modu** - Ön cam yansıtma

### 2️⃣ **Sesli Asistan** 🎤
Üst barda mikrofon butonuna basın:
```
"Motor sıcaklığı kaç?"
"Arıza kodu var mı?"
"Akü voltajı kaç?"
"Turbo basıncı nedir?"
"DPF durumu?"
```

### 3️⃣ **Sürüş Özeti ve Eko-Puan** 🏁
Ana menüden **"🏁 Sürüş Özeti"** açın:
- 100 üzerinden sürüş puanı
- CO₂ emisyon hesaplama
- Yakıt verimliliği analizi
- Personalize öneriler

### 4️⃣ **HUD (Head-Up Display)** 🎯
Kokpit ekranında HUD butonuna basın:
- Tam ekran siyah mod
- Telefonu ön cama yerleştirin
- Yansımayı karanlıkta görün

---

## 📱 Android Kurulum

1. **APK İndir:** `release/android/AR-OBD2-2.7.0.apk`
2. **Ayarlar → Güvenlik → Bilinmeyen Kaynaklar** (izin ver)
3. APK'yı aç ve kur
4. **Mikrofon izni** ver (Sesli Asistan için)

**İlk Çalıştırma:**
- Araç seç (Mazda CX-5 örneği yüklü)
- Dil seç (🇹🇷 TR / 🇩🇪 DE)
- ELM327 bağlantısı (DEMO modu çalışır)

---

## 💻 Windows Kurulum

1. **EXE İndir:** `release/windows/AR-OBD2-Setup-2.7.0.exe`
2. Çalıştır ve yükle
3. Masaüstü kısayolu oluşturulur
4. Uygulamayı aç

**İlk Çalıştırma:**
- Üst menüden tema seç
- Sesli asistan için mikrofon izni (opsiyonel)

---

## 🎨 Tema Nasıl Değiştirilir?

### Android:
1. **Kokpit** ekranını aç
2. Üst barda **tema butonuna** (🏎️) bas
3. Dropdown menüden seç:
   - 🏎️ Karbon & Kehribar
   - 🔴 Spor Kırmızı
   - ☀️ Gündüz Modu
   - 🎯 HUD Ayna

### Windows:
1. Üst menü barında **Tema** seçeneği
2. 4 temadan birini seç
3. Tüm ekran anında güncellenir

---

## 🎤 Sesli Asistan Kullanımı

### Adım 1: Aktif Et
- **Android:** Kokpit ekranında mikrofon butonuna bas
- **Windows:** Sesli asistan butonuna tıkla

### Adım 2: Konuş
Şu komutları kullanabilirsiniz:

#### Motor ve Sensörler:
- "Motor sıcaklığı kaç?"
- "Turbo basıncı nedir?"
- "Yağ sıcaklığı?"

#### Arıza ve Teşhis:
- "Arıza kodu var mı?"
- "DTC taraması yap"
- "DPF durumu?"

#### Akü ve Elektrik:
- "Akü voltajı kaç?"
- "Şarj sistemi normal mi?"

#### Özel Komutlar:
- "HUD modunu aç"
- "TÜV kontrolü yap"

### Adım 3: Dinle
Sistem sesli yanıt verecek!

---

## 🏁 Eko-Puan Nasıl Hesaplanır?

### Faktörler (100 üzerinden):

#### ✅ İyi Artırır (+)
- Düşük yakıt tüketimi (5-7 L/100km)
- Yumuşak frenleme
- Düşük devir (<3000 rpm)
- Az rölanti süresi

#### ❌ Kötü Azaltır (-)
- Yüksek yakıt tüketimi (>10 L/100km): **-20**
- Her sert frenleme: **-5**
- Her sert hızlanma: **-5**
- Uzun rölanti (>%20): **-10**
- Çok yüksek devir (>5000 rpm): **-10**

### Puan Kategorileri:
- **90-100:** 🏆 Mükemmel
- **80-89:** ⭐ Çok İyi
- **70-79:** ✅ İyi
- **60-69:** 👍 Orta
- **40-59:** ⚠️ Geliştirilmeli
- **0-39:** ❌ Zayıf

---

## 🎯 HUD Modu Kullanımı

### Adım 1: Aktif Et
- Kokpit ekranında **HUD butonu** (🎯) bas
- Ekran tam siyah + yüksek kontrast beyaz olur

### Adım 2: Yerleştir
1. Telefonu **ön camın önüne** koy
2. Karanlık ortamda çalıştır (gece/tünel)
3. Cam yüzeyine yansıma oluşur

### Adım 3: Ayarla
- Telefon açısını ayarla
- Parlaklığı ayarla (otomatik yeterli)
- Ayna görüntüsü aktif (okumak kolay)

### Görünen Bilgiler:
- **Hız** (büyük)
- **Devir**
- **Yakıt seviyesi**
- **Kritik uyarılar** (hararet, voltaj, DPF)

---

## 🔊 Kritik Uyarı Sistemi

### Otomatik Sesli Uyarılar:

#### 🌡️ Motor Hararet (>102°C)
```
🔴 "HARARET! Motor sıcaklığı yüksek"
→ 2x bip sesi (350ms + 250ms)
→ 4 saniye sonra tekrar
```

#### 🔋 Düşük Voltaj (<12.0V)
```
🔴 "DÜŞÜK VOLTAJ! Akü zayıf"
→ Şarj sistemi kontrol edin
```

#### 🧹 DPF Tıkalı (>18 kPa)
```
🔴 "DPF TIKALI! Yüksek basınç farkı"
→ Rejenerasyon gerekli
```

#### 🛑 Fren Arızası
```
🔴 "FREN HATASI! ABS sistemi çevrimdışı"
→ Acil servis gerekli
```

### Uyarıları Kapatma:
- Üst barda **🔊/🔇** butonuna bas
- Yeniden açmak için tekrar bas

---

## 📊 Radial Gauge Göstergeler

### Özellikler:
- **270° Arc** - Dairesel ibreli gösterge
- **Animasyonlu İbre** - Smooth geçişler (800ms)
- **Gradient Renkler** - Yeşil → Sarı → Kırmızı
- **Dijital Gösterim** - Ortada büyük rakam
- **Eşik Uyarıları** - Kritik değerlerde renk değişir

### Kullanılan Yerler:
- Motor sıcaklığı
- Turbo basıncı
- Yakıt seviyesi
- Devir göstergesi
- Hız göstergesi
- Akü voltajı

---

## ⚙️ Ayarlar

### Dil Değiştirme:
- Üst barda **🇹🇷 TR / 🇩🇪 DE** butonuna bas
- Tüm ekran anında çevrilir

### Ses Uyarıları:
- Üst barda **🔊/🔇** butonuna bas
- Kritik uyarılar açılır/kapanır

### Tema Kaydetme:
- Seçilen tema otomatik kaydedilir
- Uygulama her açılışta son tema yüklenir

---

## 🆘 Sorun Giderme

### "Mikrofon izni verilmedi"
**Çözüm:**
1. Android Ayarlar → Uygulamalar → AR-OBD2
2. İzinler → Mikrofon → İzin ver

### "TTS dili desteklenmiyor"
**Çözüm:**
1. Android Ayarlar → Dil ve Giriş → Metin Okuma
2. Google TTS → Türkçe/Almanca dil paketi indir

### "Sesli asistan çalışmıyor"
**Kontrol edin:**
- [ ] Mikrofon izni verilmiş mi?
- [ ] İnternet bağlantısı var mı? (Google SR gerekli)
- [ ] TTS dil paketi yüklü mü?

### "HUD yansıma görünmüyor"
**İpuçları:**
- Karanlık ortamda deneyin (gece/tünel)
- Telefon parlaklığını artırın
- Cam yüzeyini temizleyin
- Telefon açısını ayarlayın
- Polarize camlar yansımayı azaltabilir

### "APK kurulumu başarısız"
**Çözüm:**
1. Ayarlar → Güvenlik → Bilinmeyen Kaynaklar (Aç)
2. Eski sürümü kaldır (veri korunur)
3. Yeni APK'yı kur

---

## 📚 Ek Kaynaklar

### Dokümantasyon:
- **`CHANGELOG.md`** - Değişiklik günlüğü
- **`README.md`** - Proje genel bilgi
- **`v2.7.0_ULTIMATE_COCKPIT_SUMMARY.md`** - Teknik detaylar
- **`DEPLOYMENT_STATUS_v2.7.0.md`** - Derleme talimatları

### GitHub:
- **Repository:** https://github.com/rcvs38/ar-obd2
- **Release:** https://github.com/rcvs38/ar-obd2/releases/tag/v2.7.0
- **Issues:** https://github.com/rcvs38/ar-obd2/issues

### Video Rehberler (Yakında):
- Tema kullanımı
- Sesli asistan demo
- HUD modu kurulum
- Eko-puan optimizasyonu

---

## 🎓 İpuçları

### Yakıt Tasarrufu:
1. Eko-puan 80+ tutun
2. Düşük devir (<2500 rpm) kullanın
3. Öngörülü fren yapın
4. Uzun bekleme: motoru kapatın (1+ dk)

### Güvenlik:
1. HUD modunu sürüş sırasında kullanın
2. Sesli asistan ile gözünüzü yoldan ayırmayın
3. Kritik uyarılara hemen tepki verin

### Pil Tasarrufu:
1. HUD modunu sadece gerektiğinde açın
2. Sesli asistanı sürekli dinleme modunda tutmayın
3. Karanlık temaları tercih edin (AMOLED için)

---

## 🏆 Başarımlar

### Yeni Özellikler İle:
- ✅ BMW/Porsche kalitesinde arayüz
- ✅ Eller serbest sesli kontrol
- ✅ Çevre dostu sürüş analizi
- ✅ Premium kokpit deneyimi
- ✅ Profesyonel teşhis araçları

### Topluluk:
- ⭐ GitHub'da yıldızlayın
- 🐛 Hata bildirin (Issues)
- 💡 Öneride bulunun (Discussions)
- 📢 Paylaşın

---

**v2.7.0 "Ultimate Cockpit Edition" ile AR-OBD2 artık premium segment!** 🏎️✨

**Son Güncelleme:** 8 Aralık 2026  
**Versiyon:** v2.7.0
