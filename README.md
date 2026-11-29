<p align="center"><img src="docs/icon-512.png" width="128" alt="PwR Flow logo" /></p>

<h1 align="center">PwR Flow</h1>

<p align="center">
  <b>Sınava hazırlanan öğrenciler için tamamen çevrimdışı odaklanma, planlama ve istatistik uygulaması.</b><br/>
  <i>A fully offline focus, planning and statistics app for students preparing for exams.</i>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/version-1.7.2-E46C38" alt="Version 1.7.2" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?logo=android&amp;logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&amp;logoColor=white" alt="Kotlin and Jetpack Compose" />
  <img src="https://img.shields.io/badge/internet-yok%20%2F%20none-2E7D32" alt="No internet permission" />
  <img src="https://img.shields.io/badge/license-MIT-blue" alt="MIT license" />
</p>

<p align="center">
  <img src="docs/screenshots/timer.png" width="200" alt="Sayaç ekranı" />
  <img src="docs/screenshots/timer_plan.png" width="200" alt="Bugünün planı ve görevler" />
  <img src="docs/screenshots/recap_subjects.png" width="200" alt="Özet hikâyesi" />
  <img src="docs/screenshots/share_card.png" width="200" alt="Paylaşım kartı" />
</p>

<p align="center">
  <a href="docs/promo/pwrflow-promo.mp4"><img src="docs/promo/pwrflow-promo-preview.gif" width="260" alt="PwR Flow tanıtım videosu" /></a><br/>
  <a href="[docs/promo/pwrflow-promo.mp4](https://github.com/user-attachments/assets/52d625f3-c011-4d2b-ae10-50ef9f62d47c)"><b>▶ Tanıtım videosunu izle</b></a> (60 sn, müzikli) · <a href="[docs/promo/pwrflow-promo.mp4](https://github.com/user-attachments/assets/52d625f3-c011-4d2b-ae10-50ef9f62d47c)">Watch the promo video</a>
</p>

<p align="center"><sub>Tüm ekran görüntüleri uydurma demo verisiyle oluşturulmuştur. · All screenshots use made-up demo data.</sub></p>

<p align="center"><a href="#türkçe">Türkçe</a> · <a href="#english">English</a></p>

---

## Türkçe

### İçindekiler
- [Neden PwR Flow?](#neden-pwr-flow)
- [Ekran görüntüleri](#ekran-görüntüleri)
- [Özellikler](#özellikler)
- [Kurulum](#kurulum)
- [İlk kullanım](#ilk-kullanım)
- [Gizlilik ve izinler](#gizlilik-ve-izinler)
- [Derleme ve testler](#derleme-ve-testler)
- [Proje yapısı](#proje-yapısı)
- [Katkıda bulunma](#katkıda-bulunma)
- [Lisans](#lisans)

### Neden PwR Flow?

LGS, YKS, KPSS, ALES veya okul sınavlarına hazırlanırken asıl zorluk çoğu zaman "ne kadar ve neye çalıştım?" sorusunu net görebilmektir. PwR Flow bunu tek bir uygulamada toplar:

- **Odaklan:** Pomodoro sayacı, otomatik Rahatsız Etmeyin, arka plan sesi ve isteğe bağlı zorlu mod.
- **Planla:** Gün gün ders süreleri, tekrarlayan görevler ve son tarihler.
- **Ölç:** Ders ders süreler, ısı haritası, deneme netleri ve ders analizi.
- **Devam et:** Seri, XP, günlük ve haftalık görevler, rozetler.

Ve bunların hepsi **internet olmadan** çalışır. Uygulamanın internet izni yoktur. Hesap, reklam ya da veri toplama yoktur. Verin yalnızca senin telefonunda durur.

### Ekran görüntüleri

#### Odaklanma
| Sayaç | Çalışırken (koyu tema) | Zorlu mod | Seans sonrası kutlama |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/timer.png" width="190" alt="Sayaç" /> | <img src="docs/screenshots/timer_running_dark.png" width="190" alt="Çalışan sayaç, koyu tema" /> | <img src="docs/screenshots/hard_mode.png" width="190" alt="Zorlu mod" /> | <img src="docs/screenshots/celebration.png" width="190" alt="Kutlama" /> |

#### Planlama ve görevler
| Bugünün planı ve görevler | Haftalık plan | Görevler | İlk kullanım ipucu |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/timer_plan.png" width="190" alt="Bugünün planı" /> | <img src="docs/screenshots/plan.png" width="190" alt="Haftalık plan" /> | <img src="docs/screenshots/tasks.png" width="190" alt="Görevler" /> | <img src="docs/screenshots/tip.png" width="190" alt="İpucu kartı" /> |

#### Denemeler ve istatistik
| Denemeler ve ders analizi | Deneme girişi | Haftalık istatistik | Yıllık görünüm (koyu) |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/exams.png" width="190" alt="Denemeler" /> | <img src="docs/screenshots/exam_editor.png" width="190" alt="Deneme girişi" /> | <img src="docs/screenshots/stats_week.png" width="190" alt="Haftalık istatistik" /> | <img src="docs/screenshots/stats_year_dark.png" width="190" alt="Yıllık istatistik" /> |

#### Özet hikâyesi, paylaşım ve rozetler
| Toplam | En çok çalışılan dersler | 24 saatlik çalışma saati | Paylaşım kartı | Rozetler |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/recap_total.png" width="150" alt="Özet: toplam" /> | <img src="docs/screenshots/recap_subjects.png" width="150" alt="Özet: dersler" /> | <img src="docs/screenshots/recap_clock.png" width="150" alt="Özet: saat" /> | <img src="docs/screenshots/share_card.png" width="150" alt="Paylaşım kartı" /> | <img src="docs/screenshots/badges.png" width="150" alt="Rozetler" /> |

#### Ana ekran widget'ları
| Bugünün planı | Odaklanma (beklerken) | Odaklanma (çalışırken) |
|:---:|:---:|:---:|
| <img src="docs/screenshots/widget_plan.png" width="250" alt="Plan widget'ı" /> | <img src="docs/screenshots/widget_focus.png" width="250" alt="Odak widget'ı" /> | <img src="docs/screenshots/widget_running.png" width="250" alt="Çalışan widget" /> |

#### Kurulum, geçmiş ve büyük ekranlar
| İlk açılış | İzinler | Cihaz kontrolü | Seans geçmişi |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/onboarding.png" width="190" alt="Sınıf seçimi" /> | <img src="docs/screenshots/permissions.png" width="190" alt="İzin kurulumu" /> | <img src="docs/screenshots/device_check.png" width="190" alt="Cihaz kontrolü" /> | <img src="docs/screenshots/history.png" width="190" alt="Geçmiş" /> |

<p align="center">
  <img src="docs/screenshots/tablet_landscape.png" width="560" alt="Tablet, yatay" /><br/>
  <img src="docs/screenshots/phone_landscape.png" width="560" alt="Telefon, yatay" /><br/>
  <sub>Tablet ve yatay ekranda yan menü ve iki sütunlu sayaç</sub>
</p>

### Özellikler

#### ⏱️ Odaklanma
- **Pomodoro sayacı:** Çalışma ve mola sürelerini ayarlarsın (varsayılan 25/5 dk). Hazır süreler (25/5, 50/10, 90/15) tek dokunuşla gelir. Süre dolmadan durdurursan onay istenir ve seans "yarım kaldı" olarak kaydedilir. Mola bir butonla başlar.
- **Uzun mola:** Varsayılan olarak her 4 seanstan sonra 15 dakikalık uzun mola önerilir; sayı ve süre ayarlanabilir.
- **Rahatsız Etmeyin:** Odaklanırken telefon otomatik olarak *Öncelikli* moda geçer ve seans bitince eski ayarına döner. Daha önce kendin bir mod açtıysan ona dokunulmaz.
- **Arka plan sesi:** Beyaz, pembe veya kahverengi gürültü. Ses telefonda üretilir (indirme yok). Duraklatınca, molada ve telefon çalınca ya da başka bir uygulama ses açınca kendiliğinden susar.
- **Zorlu mod (isteğe bağlı):** Seansı erken bitirmek için iki basamaklı bir çarpma işlemi çözmen gerekir. Bir seansta en fazla 2 kez duraklatabilirsin.
- **Güvenilir sayaç:** Kalan süre bildirimde görünür. Süre sistem saatinden hesaplanır; uygulama kapatılsa da doğru kalır. Ek bir alarm, uygulama tamamen kapalıyken bile seansı zamanında bitirir. Telefon yeniden başlarsa sayaç kaldığı yerden devam eder.
- **Ders ve görev seçimi:** Her seansı bir derse ve isteğe bağlı bir göreve bağlarsın. Bir görev seçince bağlı olduğu ders de seçilir.

#### 📅 Planlama
- **Haftalık çalışma planı:** Her gün için derslere 15 dakikalık adımlarla süre verirsin (ör. Pazartesi 1,5 sa matematik). Bir günü hafta içine veya her güne kopyalayabilirsin.
- **Bugünün planı:** Sayaç ekranında ve ana ekran widget'ında her ders için "çalışılan / planlanan" süre görünür. Bir derse dokunursan sonraki seans için o ders seçilir.
- **Günlük hedef ve sınav geri sayımı:** "Günde 4 saat" gibi bir hedef ve seçtiğin sınav tarihine kalan gün sayısı.
- **Günlük hatırlatıcı:** Seçtiğin saatte, sadece o gün henüz çalışmadıysan veya hedefin tamamlanmadıysa hatırlatır.

#### ✅ Görevler
- Ekle, düzenle, tamamla, sil (geri alınabilir).
- Görevi bir derse bağla ve son tarih ver; tarihi geçenler kırmızıyla öne çıkar.
- **Tekrarlayan görevler:** "Her gün" olanlar ertesi gün, "Her hafta" olanlar pazartesi kendiliğinden yeniden açılır.

#### 📝 Denemeler
- LGS, TYT, AYT, YDT, KPSS, ALES ve okul/serbest denemeler için bölüm bölüm doğru ve yanlış girersin; net otomatik hesaplanır (LGS'de 3 yanlış, ÖSYM sınavlarında 4 yanlış bir doğruyu götürür).
- **Ders analizi:** Her bölümün son neti, bir önceki denemeye göre değişimi, ortalaması ve en iyisi. Ortalamada başarı oranı en düşük ders "en çok gelişme alanı" olarak işaretlenir.
- Net grafiği toplamı veya tek bir dersi gösterebilir.

#### 📊 İstatistik
- Günlük, haftalık, aylık ve yıllık görünüm: toplam süre, GitHub tarzı ısı haritası, çubuk grafik, ders dağılımı, en uzun ve güncel seri, en verimli saat ve günlük ortalama.
- **Özet hikâyesi:** Seçili dönemin kaydırmalı özeti; en çok çalışılan dersler, 24 saatlik çalışma saati, en güçlü gün, seri ve seviye, geçen döneme göre değişim.
- **Paylaşım kartı:** 1080×1920 PNG; galeriye kaydedebilir veya Instagram dahil her uygulamayla paylaşabilirsin. Kartta yalnızca süre ve istatistik bulunur, görev adları asla yer almaz.
- **Seans geçmişi:** Uygulama dışında çalıştığın süreyi elle ekleyebilir, düzenleyebilir veya silebilirsin.

#### 🔥 Motivasyon
- **Seri:** Her gün çalıştıkça büyür. Her 7 aktif günde bir "seri koruma" kazanırsın (en fazla 2); kaçırılan bir gün otomatik korunur.
- **XP ve seviye:** Dakika başına 1 XP, tamamlanan seans, günlük hedef ve görevler için bonus.
- **Günlük görevler:** Her gün 3 küçük görev (10'ar XP).
- **Haftalık görevler:** Pazartesiden pazara 2 büyük görev (50'şer XP), ör. "Bu hafta 8 saat odaklan".
- **Rozetler:** Toplam saat, seri, erken kuş / gece kuşu gibi 15 rozet.
- Seans sonrası kutlama ekranı ve titreşim.

#### 📱 Kolay erişim
- **Widget'lar:** Tek dokunuşla odaklanma widget'ı ve "Bugünün planı" widget'ı.
- **Hızlı ayarlar kutucuğu** ve uygulama kısayolları (odaklanmaya başla, deneme ekle).
- **İlk kullanım ipuçları:** Her ana ekranda bir kerelik kısa açıklama; Ayarlar'dan tekrar gösterilebilir.

#### 💾 Verin senin
- **JSON yedek:** Tüm veriyi tek dosyaya aktar, istediğin zaman geri yükle. İçe aktarma hiçbir şeyi silmez; aynı kaydın daha yeni sürümü korunur.
- **Otomatik yedek:** Seçtiğin bir klasöre (ör. Google Drive klasörü) günlük veya haftalık; son 5 yedek tutulur.
- **Excel'e aktarma (CSV):** Günlük özet (ders ders dakikalar), tüm seanslar veya deneme netleri. Excel, Google E-Tablolar ve Numbers'da Türkçe karakterler bozulmadan açılır; öğretmenine veya ailene göstermek için ideal.

#### ⚙️ Kişiselleştirme
- İlk açılışta sınıf veya hedef sınav seçilir (5–12. sınıf, Mezun/YKS, KPSS, ALES); ders listesi, deneme türleri ve geri sayım buna göre gelir. Dersleri düzenleyebilirsin.
- Türkçe (varsayılan) ve İngilizce arayüz.
- Sistem, açık veya koyu tema; istatistikler için beş renk paleti.
- Tablet ve yatay ekran düzeni; büyük yazı tipiyle de bozulmayan ekranlar.

### Kurulum

1. [Releases](../../releases) sayfasından en son `PwRFlow-x.y.z.apk` dosyasını indir.
2. Telefonda dosyayı aç. Android "bilinmeyen kaynaklardan yükleme" izni isterse, bu izni yalnızca dosyayı açtığın uygulama (ör. Dosyalar veya tarayıcı) için ver.
3. Güncellemeler aynı imzayla yayınlanır; yeni sürümü kurmak verilerini silmez.

Gereksinim: Android 8.0 (API 26) veya üzeri.

### İlk kullanım
1. Sınıfını veya hedef sınavını seç; ders listen buna göre hazırlanır.
2. Tek ekranda istenen izinleri ver (bildirim, Rahatsız Etmeyin erişimi, pil optimizasyonu muafiyeti). Hepsi isteğe bağlıdır ama sayacın güvenilir çalışması için önerilir.
3. Ayarlar → **Cihaz kontrolü** ile her şeyin doğru çalıştığını 1 dakikalık bir test seansıyla doğrula. Xiaomi, Huawei, Oppo, Samsung gibi cihazlarda üretici pil ayarlarına giden kısayol da buradadır. Ayrıntılar: [TESTING.md](TESTING.md).
4. İstersen Ayarlar → **Haftalık plan** ile planını oluştur ve ana ekrana "Bugünün planı" widget'ını ekle.

### Gizlilik ve izinler
- Uygulamanın **INTERNET izni yoktur**; teknik olarak hiçbir veri dışarı gönderemez.
- Hesap, sunucu, reklam veya analitik yoktur.
- Google'ın otomatik bulut yedeğine veri gönderilmez (`dataExtractionRules`). Yedek yalnızca senin seçtiğin dosya veya klasöre yazılır.
- Ayrıntılar: [PRIVACY.md](PRIVACY.md).

| İzin | Neden |
|---|---|
| `ACCESS_NOTIFICATION_POLICY` | Seans boyunca Rahatsız Etmeyin modunu açıp kapatmak |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE` | Kalan süreyi bildirimde göstermek ve sayacı canlı tutmak |
| `POST_NOTIFICATIONS` | Sayaç, "seans bitti" ve hatırlatıcı bildirimleri |
| `SCHEDULE_EXACT_ALARM` | (İsteğe bağlı) Seansın tam zamanında bitmesi |
| `RECEIVE_BOOT_COMPLETED` | Yeniden başlatmadan sonra sayacı, hatırlatıcıyı ve otomatik yedeği sürdürmek |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Pil tasarrufunun sayacı kesmemesi için muafiyet istemek |
| `WRITE_EXTERNAL_STORAGE` (yalnızca Android 8–9) | Paylaşım kartını galeriye kaydetmek |

### Derleme ve testler

Gereksinimler: JDK 17+ ve Android SDK (platform 35).

```bash
./gradlew assembleDebug
```

```bash
./gradlew testDebugUnitTest
```

```bash
./gradlew lintDebug
```

- **İmzalı sürüm:** Proje köküne git tarafından görmezden gelinen bir `keystore.properties` ekle (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) ve `./gradlew assembleRelease bundleRelease` çalıştır. Dosya yoksa release imzasız derlenir. Release derlemeleri R8 ile küçültülür.
- **Testler:** Saf Kotlin birim testleri ve Robolectric testleri (veritabanı geçişleri, yedekleme, sayaç servisi, widget'lar, CSV, ekran görüntüleri). Robolectric ilk çalıştırmada Maven Central'dan bir Android jar indirir; kısıtlı ağlarda `-Probolectric.dependency.repo.url=<maven mirror>` ile ayna verebilirsin.
- **Ekran görüntüleri:** Ekran testleri uydurma demo verisiyle `app/build/screenshots/` altına PNG üretir; bu sayfadaki görseller oradan gelir.
- **Gerçek cihaz testi:** [TESTING.md](TESTING.md) adım adım kontrol listesi içerir.

### Proje yapısı

Tek modül, MVVM: Compose arayüzü → ViewModel (StateFlow) → depolar → Room / DataStore. Bağımlılıklar `AppContainer` içinde elle kurulur.

```
app/src/main/java/app/pwrflow/
├── data/
│   ├── db/         Room varlıkları, DAO'lar ve şema geçişleri (şema 4)
│   ├── repo/       Seans, görev, ders, deneme ve plan depoları
│   ├── settings/   DataStore ayarları, sayaç durumu, seri
│   ├── backup/     JSON yedek (birleştirerek içe aktarma)
│   └── export/     CSV dışa aktarma
├── domain/         Saf Kotlin, birim testli iş kuralları
│   ├── timer/      Sistem saatine dayalı sayaç durumu
│   ├── stats/      İstatistik hesapları
│   ├── gamification/  XP, seviye, günlük/haftalık görevler, seri koruma
│   ├── goal/       Plan, tekrarlayan görevler, son tarih, otomatik yedek kuralları
│   ├── exam/       Deneme şablonları, net ve ders analizi
│   ├── sound/      Gürültü üreteci
│   └── export/     CSV biçimi
├── service/        Sayaç servisi, Rahatsız Etmeyin, alarmlar, hatırlatıcı, ses
├── widget/         Odaklanma ve plan widget'ları, hızlı ayarlar kutucuğu
└── ui/             Ekranlar (sayaç, görevler, plan, istatistik, denemeler, ayarlar…)
```

Veri modeli ileride isteğe bağlı bir senkronizasyona hazırdır: her kayıtta UUID, `updatedAt` ve `deletedAt` (silme işareti) bulunur.

### Katkıda bulunma
Hata bildirimleri ve öneriler için [Issues](../../issues) sayfasını kullanabilirsin. Kod katkısı gönderirken:
- Kod, yorumlar ve commit mesajları İngilizce olmalı; arayüz metinleri hem `values` (Türkçe) hem `values-en` (İngilizce) dosyalarına eklenmeli.
- Uygulamaya internet izni, analitik veya reklam eklenmez.
- Değişiklikten sonra `./gradlew testDebugUnitTest lintDebug` temiz geçmeli.

Sürüm notları: [CHANGELOG.md](CHANGELOG.md).

### Lisans
MIT. Ayrıntılar için [LICENSE](LICENSE) dosyasına bak.

---

## English

### Contents
- [Why PwR Flow?](#why-pwr-flow)
- [Features](#features)
- [Install](#install)
- [Getting started](#getting-started)
- [Privacy and permissions](#privacy-and-permissions)
- [Build and test](#build-and-test)
- [Project structure](#project-structure)
- [Contributing](#contributing)
- [License](#license)

The screenshots are in the [Turkish section](#ekran-görüntüleri) above; the app is fully translated into English.

### Why PwR Flow?

When preparing for LGS, YKS, KPSS, ALES or school exams, the hard part is often seeing clearly how much you studied, and what. PwR Flow brings it together in one app:

- **Focus:** a Pomodoro timer, automatic Do Not Disturb, background sound and an optional hard mode.
- **Plan:** minutes per subject for each day, recurring tasks and due dates.
- **Measure:** time per subject, a heatmap, practice exam nets and a subject analysis.
- **Keep going:** streaks, XP, daily and weekly quests, badges.

All of it works **without internet**. The app has no internet permission, no account, no ads and no data collection. Your data stays on your phone.

### Features

#### ⏱️ Focus
- **Pomodoro timer** with adjustable focus and break lengths (default 25/5 min) and one-tap presets (25/5, 50/10, 90/15). Stopping early asks for confirmation and records the session as stopped early. Breaks start with a button.
- **Long break:** 15 minutes after every 4 sessions by default; both are adjustable.
- **Do Not Disturb:** switches to *Priority* while focusing and restores your previous mode afterwards. A mode you turned on yourself is left alone.
- **Background sound:** white, pink or brown noise generated on the device. It stops on pause, on breaks, and when a call or another app takes the audio.
- **Hard mode (optional):** ending a session early requires solving a two-digit multiplication; at most 2 pauses per session.
- **Reliable timer:** the remaining time is in the notification and derived from the wall clock, so it stays correct if the app is killed. A backup alarm finishes the session on time and a running timer survives a reboot.
- **Subject and task:** link each session to a subject and optionally a task; picking a task also picks its subject.

#### 📅 Planning
- **Weekly study plan:** give subjects time for each day in 15-minute steps (e.g. 1.5 h of maths on Monday); copy a day to weekdays or to every day.
- **Today's plan:** studied vs planned time per subject on the timer screen and in a home screen widget. Tap a subject to pick it for the next session.
- **Daily goal and exam countdown**, e.g. "4 hours a day" and the days left until your exam.
- **Daily reminder** at a time you choose, only if you have not studied yet that day or your goal is not reached.

#### ✅ Tasks
- Add, edit, complete and delete tasks (with undo).
- Link a task to a subject and give it a due date; overdue tasks stand out.
- **Recurring tasks:** "every day" tasks come back the next day, "every week" tasks on Monday.

#### 📝 Practice exams
- Enter correct and wrong answers per section for LGS, TYT, AYT, YDT, KPSS, ALES and school/custom exams; nets are calculated with each exam's rule (LGS: 3 wrong cancel 1 correct, ÖSYM exams: 4).
- **Subject analysis:** each section's last net, change since the previous exam, average and best; the section with the lowest average success rate is flagged as having the most room to improve.
- The net chart shows the total or a single section.

#### 📊 Statistics
- Daily, weekly, monthly and yearly views: total time, a GitHub-style heatmap, a bar chart, subject breakdown, longest and current streak, most productive hour and daily average.
- **Story-style recap** of the selected period: top subjects, a 24-hour study clock, your strongest day, streak and level, and the change vs the previous period.
- **Share card:** a 1080×1920 PNG to save or send to any app (Instagram included). It contains statistics only; task titles never appear on it.
- **Session history:** add time studied away from the app, edit it or delete wrong entries.

#### 🔥 Motivation
- **Streaks** with a streak freeze earned every 7 active days (max 2), used automatically on a missed day.
- **XP and levels:** 1 XP per minute plus bonuses for completed sessions, the daily goal and quests.
- **Daily quests:** 3 small quests a day (10 XP each).
- **Weekly quests:** 2 bigger quests from Monday to Sunday (50 XP each), e.g. "Focus for 8 hours this week".
- **15 badges** such as total hours, streaks, early bird / night owl, and a celebration after each session.

#### 📱 Quick access
- **Widgets:** one-tap focus and "Today's plan".
- **Quick Settings tile** and launcher shortcuts (start focusing, add a practice exam).
- **One-time tips** on each main screen; they can be shown again from Settings.

#### 💾 Your data
- **JSON backup** of everything; import merges and never deletes, keeping the newer version of each record.
- **Automatic backups** into a folder you choose (e.g. a Google Drive folder), daily or weekly, keeping the newest 5.
- **Export to Excel (CSV):** a daily summary with minutes per subject, all sessions, or practice exam nets. Opens in Excel, Google Sheets and Numbers with Turkish characters intact.

#### ⚙️ Personalisation
- On first launch, pick a grade or target exam (grades 5–12, graduate/YKS, KPSS, ALES); it sets the subject list, exam types and countdown. Subjects are editable.
- Turkish (default) and English UI.
- System, light or dark theme; five colour palettes for statistics.
- Tablet and landscape layouts; screens hold up with large font sizes.

### Install
1. Download the latest `PwRFlow-x.y.z.apk` from [Releases](../../releases).
2. Open it on your phone. If Android asks to allow installs from unknown sources, allow it only for the app you opened the file with (e.g. Files or your browser).
3. Updates are signed with the same key, so installing a new version keeps your data.

Requires Android 8.0 (API 26) or newer.

### Getting started
1. Pick your grade or target exam; your subject list is prepared from it.
2. Grant the permissions on the single setup screen (notifications, Do Not Disturb access, battery optimisation exemption). They are optional but recommended for a reliable timer.
3. Use Settings → **Device check** to confirm everything works with an unrecorded 1-minute test session. It also links to manufacturer battery settings (Xiaomi, Huawei, Oppo, Samsung and others). See [TESTING.md](TESTING.md).
4. Optionally create a plan in Settings → **Weekly plan** and add the "Today's plan" widget to your home screen.

### Privacy and permissions
- The app has **no INTERNET permission**, so it technically cannot send data anywhere.
- No accounts, servers, ads or analytics.
- Google's automatic cloud backup is disabled (`dataExtractionRules`); backups go only to the file or folder you choose.
- Details: [PRIVACY.md](PRIVACY.md). Each permission and its purpose is listed in the table in the [Turkish section](#gizlilik-ve-izinler).

### Build and test
Requirements: JDK 17+ and the Android SDK (platform 35).

```bash
./gradlew assembleDebug
```

```bash
./gradlew testDebugUnitTest
```

```bash
./gradlew lintDebug
```

- **Signed release:** add a git-ignored `keystore.properties` in the project root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) and run `./gradlew assembleRelease bundleRelease`. Without it, release builds are unsigned. Release builds are shrunk with R8.
- **Tests:** pure Kotlin unit tests plus Robolectric tests (database migrations, backups, the timer service, widgets, CSV, screenshots). Robolectric downloads an Android jar from Maven Central on first run; on restricted networks pass a mirror with `-Probolectric.dependency.repo.url=<maven mirror>`.
- **Screenshots:** snapshot tests render screens with made-up demo data into `app/build/screenshots/`; the images on this page come from there.
- **Real devices:** [TESTING.md](TESTING.md) has a step-by-step checklist.

### Project structure
Single module, MVVM: Compose UI → ViewModel (StateFlow) → repositories → Room / DataStore, with manual dependency injection in `AppContainer`. See the annotated tree in the [Turkish section](#proje-yapısı). Business rules live in `domain/` as pure, unit-tested Kotlin. The data model is ready for optional future sync: every record has a UUID, `updatedAt` and a `deletedAt` tombstone.

### Contributing
Use [Issues](../../issues) for bug reports and ideas. For code contributions:
- Code, comments and commit messages are in English; UI strings go into both `values` (Turkish) and `values-en` (English).
- No internet permission, analytics or ads.
- `./gradlew testDebugUnitTest lintDebug` should pass.

Release notes: [CHANGELOG.md](CHANGELOG.md).

### License
MIT. See [LICENSE](LICENSE).
