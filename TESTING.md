# Test kontrol listesi / Test checklist

Her yeni sürümden önce en az bir gerçek telefonda (tercihen Xiaomi/Samsung gibi farklı markalarda) bu adımları dene. Play Console kapalı testindeki test kullanıcılarına da bu listeyi verebilirsin.

> Telefon modeli, Android sürümü ve hangi adımın başarısız olduğunu not et.

## 1. Kurulum ve ilk açılış
- [ ] Uygulama kuruluyor ve açılıyor; "Kaçıncı sınıfsın?" ekranı geliyor (yeni kurulumda)
- [ ] Sınıf seçince ders listesi ve sınav adı (LGS/YKS/…) doğru geliyor
- [ ] Pil optimizasyonu açıklaması bir kez görünüyor

## 2. Cihaz kontrolü (Ayarlar → Cihaz kontrolü)
- [ ] Bildirim, Rahatsız Etmeyin ve pil satırları "Düzelt" ile açılıp ✅ oluyor
- [ ] (Xiaomi, Huawei, Oppo, Vivo, Samsung) "Üretici ayarlarını aç" doğru sayfayı açıyor; PwR Flow'a izin ver
- [ ] **Test seansı:** başlat → uygulamayı kapat veya telefonu kilitle → 1 dk sonra "Test başarılı" bildirimi geliyor ve Rahatsız Etmeyin kapanıyor

## 3. Gerçek seans
- [ ] Başlat'a basınca titreşim, Rahatsız Etmeyin açılıyor, bildirimde kalan süre azalıyor
- [ ] Duraklat / Devam (uygulamadan ve bildirimden) çalışıyor
- [ ] Uygulamayı son kullanılanlardan kaydırıp kapatınca seans yine zamanında bitiyor
- [ ] Bitince kutlama ekranı bir kez çıkıyor (XP, seri), Rahatsız Etmeyin eski haline dönüyor
- [ ] Erken "Durdur": onay soruluyor; zorlu modda çarpma soruluyor
- [ ] Seans sürerken telefonu yeniden başlat → sayaç kaldığı yerden devam ediyor

## 4. Seri, görevler, istatistik
- [ ] Ertesi gün seri sayısı artıyor; bir gün atlayınca (koruma varsa) ❄️ ile korunuyor
- [ ] Günlük görevler ilerliyor, tamamlananlar ✓ oluyor
- [ ] İstatistik: dönemler, karşılaştırma, çalışma saati, ders dağılımı mantıklı
- [ ] "Özetini izle" kendiliğinden ilerliyor; sağa/sola dokunma çalışıyor; sonunda paylaşım açılıyor
- [ ] Paylaşım kartı galeriye kaydediliyor ve Instagram/WhatsApp'a paylaşılabiliyor; kartta görev adı yok

## 5. Diğer
- [ ] Widget ana ekrana eklenebiliyor; Başlat uygulamayı açıp seansı başlatıyor; seans sırasında geri sayıyor
- [ ] Hızlı ayarlar kutucuğu ve uygulama ikonuna uzun basınca kısayollar çalışıyor
- [ ] Hatırlatıcı birkaç dakika sonrasına kurulunca geliyor (o gün çalışılmamışsa)
- [ ] Deneme ekle / düzenle / sil; LGS'de net 3 yanlış = 1 doğru
- [ ] **Otomatik yedek:** klasör seç → hemen bir `pwrflow-auto-…json` dosyası oluşuyor; "Şimdi yedekle" çalışıyor
- [ ] Dışa aktar → uygulamayı sil → yeniden kur → içe aktar: veriler geri geliyor
- [ ] Koyu tema ve büyük yazı boyutunda ekranlar düzgün

## Bilinen sınırlamalar
- Bazı üreticilerde arka plan kısıtlaması ayarı farklı bir menüde olabilir.
- Uygulama internet kullanmaz; otomatik yedeğin buluta gitmesi seçilen klasörün uygulamasına (ör. Drive) bağlıdır.
