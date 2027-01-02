# Cinethos Android_final — Uygulama İlerleme ve Kabul Takip Dosyası

> **Amaç:** Cinethos'un Android uygulama geliştirmesini yalnızca `Android_final` dalındaki gerçek kod, doküman, commit ve test kanıtlarına göre izlemek. Bu dosya `Android_final` için durum panosudur; ana yol haritasının ve teknik tasarım belgelerinin yerine geçmez.

**Son değerlendirme:** 2027-01-02
**Tek takip dalı:** `SiriusBrahim/Cinethos` — `Android_final`  
**Takip dosyası:** `CINETHOS_ANDROID_PROGRESS_TRACKER.md`  
**Ana yol haritası:** [ANDROID_FINAL_ROADMAP.md](https://github.com/SiriusBrahim/Cinethos/blob/Android_final/docs/ANDROID_FINAL_ROADMAP.md)  
**Uygulama bilgi mimarisi:** [ANDROID_FINAL_APPLICATION_BLUEPRINT.md](https://github.com/SiriusBrahim/Cinethos/blob/Android_final/docs/ANDROID_FINAL_APPLICATION_BLUEPRINT.md)  
**Hedef dosya ağacı:** [uygulama ağacı.txt](https://github.com/SiriusBrahim/Cinethos/blob/Android_final/uygulama%20a%C4%9Fac%C4%B1.txt)

---

## 1. Takip kapsamı ve kaynak önceliği

- İlerleme durumu, dosya envanteri, commit geçmişi, workflow sonuçları ve test kanıtları **yalnızca `Android_final` dalından** alınır.
- `ANDROID_NATIVE`, `master` ve diğer dallar bu panoda tamamlanmış iş kanıtı veya güncel durum kaynağı değildir. Kullanıcı ayrıca istemedikçe bu dallardaki ilerleme `Android_final` durumuna aktarılmaz.
- Diğer dallardan alınmış eski kod veya tasarım kararları ancak `Android_final` içinde yeniden uygulanıp doğrulandığında tamamlanmış sayılır.
- Hedef dosya ağacında bir dosyanın listelenmesi, dosyanın kodda bulunduğunu veya özelliğin tamamlandığını göstermez.
- Her tamamlanma kaydı ilgili `Android_final` commit'i, test sonucu ve gerekiyorsa cihaz kanıtıyla desteklenir.
- Dokümanda yazılı bir plan, çalışan kod veya canlı servis entegrasyonu kanıtı değildir.

### Durum sözlüğü

| Durum | Anlamı |
|---|---|
| **TAMAMLANDI** | Kapsam ve kabul kriterleri kod, test ve gerekli cihaz kanıtlarıyla doğrulandı. |
| **KOD TAMAM / CİHAZ BEKLİYOR** | Kod ve otomatik testler kabul edildi; gerçek cihaz doğrulaması bekliyor. |
| **DEVAM EDİYOR** | Çalışan uygulama/kod mevcut ancak aşamanın tüm kabul kriterleri karşılanmadı. |
| **PLANLANDI** | Kapsam ve tasarım belgelendi; uygulama henüz başlamadı. |
| **BEKLİYOR** | Ön koşul, kullanıcı kararı veya önceki aşama bekleniyor. |
| **ENGELLİ** | Teknik erişim, servis, secret veya cihaz gibi somut engel var. |
| **KAPSAM DIŞI** | Kullanıcı kararıyla bu sürümün kapsamına alınmadı. |

**Kabul ilkesi:** Build başarısı tek başına ürün özelliğinin tamamlandığını kanıtlamaz. Mock/preview verisi canlı servis entegrasyonu değildir. Fiziksel cihaz testi yapılmadıysa yapılmış gibi işaretlenmez.

---

## 2. Android_final dalı — doğrulanmış başlangıç fotoğrafı (tarihsel; 12. bölümdeki son kontrolle güncellendi)

Bu bölüm 2026-12-29 tarihinde GitHub üzerinden doğrudan `Android_final` dalı incelenerek oluşturuldu; envanter/HEAD satırları aynı günün son doğrulamasıyla yenilendi.

| Alan | Doğrulanan bilgi |
|---|---|
| Depo / dal | `SiriusBrahim/Cinethos` / `Android_final` |
| HEAD commit | `e099344a1dcc72f51ce6123f9a211aa0d0053e1f` |
| Kaynak denetimi commit mesajı | Immersive navigation bar değişikliği (MainActivity) |
| HEAD tarihi | 2026-12-29 |
| Dal dosya envanteri | 84 kayıt: 61 dosya blob'u + 23 klasör; recursive Git tree `truncated=false` |
| Android uygulama yolu | `android/` |
| Uygulama dili / UI | Kotlin + Jetpack Compose |
| Application ID | `app.cinethos.mobile` |
| SDK | compileSdk 35, minSdk 23, targetSdk 35 |
| Java / Kotlin hedefi | JVM 21 |
| Gradle | 8.11.1 workflow yapılandırması |
| CI | `Android Home APK` workflow'u mevcut |
| Son doğrulanan başarılı workflow | [Run `52506550366`](https://github.com/SiriusBrahim/Cinethos/actions/runs/52506550366), HEAD `e099344a1dcc72f51ce6123f9a211aa0d0053e1f`, sonuç: success |
| Fiziksel cihaz | Bu incelemede doğrulanmadı |
| Room / Supabase / TMDB | Mevcut dalda tamamlanmış entegrasyon olarak doğrulanmadı |

### 2.1 Gerçek kaynak ağacında görülenler

- `android/app/src/main/java/app/cinethos/mobile/` altında ana Compose ekranları, tema, yardımcı ekranlar, profil, kütüphane, detay ve işlem merkezi dosyaları bulunuyor.
- `explore/` altında Explore ekranı, ViewModel, model ve repository dosyaları bulunuyor.
- `taste/` altında Zevkim ekranı, ViewModel, modeller, bileşenler ve örnek veri dosyaları bulunuyor.
- `android/app/src/main/res/` altında Türkçe/İngilizce string kaynakları, tema renkleri ve launcher kaynakları bulunuyor.
- `.github/workflows/android-home-apk.yml` Android_final push'larında debug APK derlemesi çalıştıracak şekilde tanımlı.
- `docs/` altında Android_final yol haritası, uygulama blueprint'i, tasarım sistemi, Aşama 0 teknik belgeleri ve UI/interaction audit belgeleri bulunuyor.


### 2.2 Güncel son kaynak doğrulaması — 29 Aralık 2026

- Son doğrulanan HEAD: `e099344a1dcc72f51ce6123f9a211aa0d0053e1f`.
- Recursive tree: 84 kayıt (61 blob + 23 klasör), `truncated=false`; `android/app/` altında 43 dosya ve 30 Kotlin kaynak dosyası.
- Önemli kaynak boyutları: `MainActivity.kt` 1.197 satır; `HomeScreen.kt` 836 satır; `DetailScreen.kt` 2.109 satır.
- `ExploreRepository.kt` içinde `SampleExploreDataSource` bulunuyor; Zevkim ViewModel örnek veri kullanıyor. Bunlar canlı TMDB/kullanıcı verisi entegrasyonu değildir.
- Gradle yapılandırmasında Compose/Material3, DataStore, lifecycle ve Coil bağımlılıkları var; Navigation Compose, Room, WorkManager ve gerçek HTTP/TMDB istemcisi doğrulanmadı.
- `src/test/` ve `src/androidTest/` kaynakları yok.
- Son workflow [52506550366](https://github.com/SiriusBrahim/Cinethos/actions/runs/52506550366) başarılı; debug APK assemble ve artifact upload adımları geçti. Artifact: `cinethos-home-debug-apk`.
- Bu doğrulama gerçek cihaz testi, unit/UI testi, canlı servis entegrasyonu veya yayın kabulü değildir.

### 2.3 Dosya envanterinde henüz görülmeyenler

Mevcut 84 kayıtlı Git ağacında aşağıdaki tamamlanmış altyapıların varlığı doğrulanamadı:

- Room database / entity / DAO / migration katmanı.
- Supabase Auth, profile/library remote repository, RLS ve sync/outbox uygulaması.
- TMDB API istemcisi, DTO/mapper ve katalog cache katmanı.
- WorkManager tabanlı kalıcı senkronizasyon veya görev altyapısı.
- Unit test ve instrumentation test kaynak ağacı.
- Release APK/AAB üretim ve gerçek cihaz kabul raporu.

Bu maddeler, dosya ağacının mevcut incelemesine dayalıdır; sonraki commit'lerde eklenirse yeniden denetlenmelidir.

---

## 3. Aşama bazlı ilerleme panosu

Aşağıdaki durumlar `Android_final` dalının gerçek kaynakları, güncel ana yol haritası ve son CI kanıtı birlikte değerlendirilerek verilmiştir. Tarihsel 12 Aralık notları güncel durumdan ayrılmıştır.

| Aşama | Kapsam | Android_final durumu | Kalan temel kabul kapısı |
|---|---|---|---|
| 0 | Mevcut projeyi inceleme ve mimariyi kesinleştirme | **DEVAM EDİYOR** | Mimari karar kaydının son kullanıcı onayı ve teknik taslakların nihai kabulü |
| 1 | Android_final temelini oluşturma | **DEVAM EDİYOR** | Uygulama kabuğu/tema/navigasyonun kararlı hâle gelmesi; test altyapısı, build tekrarlanabilirliği ve temel kalite kapıları |
| 2 | Veri mimarisi ve yerel kalıcılık | **PLANLANDI** | Tek profil invariant'ı, Room şeması/migration, JSON yedekleme ve Supabase tasarımının kodlanması ve test edilmesi |
| 3 | Ekran bazlı dikey dilimler — ilk dilim Ana Sayfa | **DEVAM EDİYOR** | Ana Sayfa'nın gerçek veri, kalıcı kullanıcı verisi, loading/empty/error/offline akışlarıyla uçtan uca tamamlanması |
| 4 | TMDB entegrasyonu | **PLANLANDI** | Güvenli ağ katmanı, katalog/arama/detay, cache, hata ve sayfalama testleri |
| 5 | V3 kişiselleştirilmiş öneri algoritması | **PLANLANDI** | Algoritmanın Android_final domain katmanında uygulanması, fixture testleri ve açıklanabilir skor |
| 6 | Tasarım, kalite ve yayın hazırlığı | **DEVAM EDİYOR** | Görsel/erişilebilirlik denetimi, test matrisi, gerçek cihaz, release imzası ve yükseltme kabulü |

> Aşama 6'nın “DEVAM EDİYOR” durumu yalnızca mevcut Compose tema/arayüz çalışmaları ve CI APK hattının bulunmasını ifade eder; yayın hazırlığının tamamlandığı anlamına gelmez.

---

## 4. Öncelikli açık işler

### P0 — Mimari ve temel uygulama

- [ ] Aşama 0 mimari karar kaydını güncel kullanıcı kararlarıyla kapat.
- [x] `ANDROID_FINAL_ROADMAP.md`, blueprint, UI audit ve interaction audit belgelerini güncel `Android_final` kaynaklarıyla uzlaştır.
- [ ] Uygulama kabuğu, navigasyon ve tema davranışını tek bir kararlı yapı altında toparla.
- [ ] Unit ve instrumentation test altyapısını oluştur; mevcut kod için ilk smoke/UI testlerini ekle.
- [ ] Gradle/JDK/SDK yapılandırmasını CI ile aynı tut; debug APK üretimini tekrarlanabilir kıl.

### P0 — Veri bütünlüğü ve offline-first

- [ ] Tek yerel profil kuralını domain + repository + Room transaction/DB seviyesinde zorla.
- [ ] Room entity/DAO/database ve migration stratejisini uygula; destructive migration kullanma.
- [ ] Kütüphane, izleme durumu, kişisel puan, favori oyuncu, gizleme ve ilgilenmiyorum sinyallerini kalıcılaştır.
- [ ] JSON yedekleme/geri yükleme, atomik import, doğrulama ve rollback senaryolarını test et.
- [ ] Supabase Auth/profile/library, RLS, outbox, idempotency, conflict ve offline queue katmanlarını uygula.
- [ ] Hesaptan çıkış veya bağlantı kesilmesinin yerel kullanıcı verisini silmediğini doğrula.

### P1 — Ana Sayfa ve dikey dilimler

- [ ] Ana Sayfa'yı mock/preview verisinden bağımsız gerçek repository akışına bağla.
- [ ] Loading, empty, error, offline ve retry durumlarını tamamla.
- [ ] Ana Sayfa kullanıcı işlemlerinin Room'a kalıcı yazıldığını ve yeniden başlatma sonrası korunduğunu test et.
- [ ] Keşfet, detay, kütüphane ve arama ekranlarını ayrı dikey dilimler olarak, her biri için kabul kriteri ve testle tamamla.
- [ ] Zevkim/öneri ekranlarında örnek veri ile gerçek kullanıcı verisi ayrımını açıkça göster.

### P1 — Katalog ve öneri

- [ ] TMDB istemcisi, DTO/mapper, sayfalama ve görsel cache altyapısını ekle.
- [ ] API anahtarını APK içine gömme; dağıtımda güvenli proxy veya eşdeğer güvenli yapılandırma kullan.
- [ ] V3 öneri algoritmasının sinyal ağırlıkları, negatif sinyalleri, aday havuzu, çeşitlilik ve tekrar önleme davranışlarını uygula.
- [ ] Sabit fixture'larla sıralama ve skor parity testleri üret.

### P2 — Yayın ve kalite

- [ ] Farklı ekran boyutları, font ölçekleri, yatay yön ve sistem inset kontrolleri.
- [ ] TalkBack, semantics, kontrast ve dokunma hedefleri denetimi.
- [ ] Gerçek Android cihazda kurulum, yeniden başlatma, offline kullanım ve veri koruma testi.
- [ ] Mevcut uygulama üzerine yükseltme, applicationId, versionCode ve imza sürekliliği doğrulaması.
- [ ] Release APK/AAB, gizlilik, lisans, güvenlik ve veri dışa aktarma/silme kontrolleri.

---

## 5. CI ve test kanıtları

### Doğrulanmış CI bilgisi

- Workflow: [Android Home APK](https://github.com/SiriusBrahim/Cinethos/blob/Android_final/.github/workflows/android-home-apk.yml)
- Workflow dosyası JDK 21, Android SDK 35 ve Gradle 8.11.1 kuruyor.
- APK görevi `android/` dizininde `gradle assembleDebug --no-daemon` çalıştırıyor.
- Kalıcı debug signing için GitHub Actions secrets bekleniyor.
- 2026-12-29 tarihli son doğrulanmış başarılı run: [52506550366](https://github.com/SiriusBrahim/Cinethos/actions/runs/52506550366), head commit `e099344a1dcc72f51ce6123f9a211aa0d0053e1f`. `Assemble debug APK` ve `Upload debug APK` adımları başarılı; `cinethos-home-debug-apk` artifact'i yüklendi.
- Önceki bazı workflow çalışmaları başarısız; son başarılı run bunları izleyen düzeltmelerden sonra alınmış. Başarısız run kayıtları silinmemeli.

### Henüz kanıtlanmayanlar

- Unit test / instrumentation test sonuçları.
- Emulator UI testleri.
- Gerçek cihaz testi.
- Release APK/AAB üretimi.
- Uygulama yükseltme ve veri koruma testi.
- Canlı Supabase/TMDB entegrasyon testi.

Test koşulmadıysa sonuç “not run” olarak kaydedilir; build başarısı test başarısı yerine yazılmaz.

---

## 6. Faz tamamlanma kaydı şablonu

Her anlamlı iş paketi için aşağıdaki bilgiler kaydedilir:

| Alan | Kaydedilecek bilgi |
|---|---|
| Aşama / iş kimliği | Örn. Aşama 3 / Ana Sayfa kalıcı veri akışı |
| Kaynak | `SiriusBrahim/Cinethos` — `Android_final` |
| Commit | Başlangıç ve bitiş commit SHA |
| Değişen dosyalar | Eklenen/değişen/silinen dosyaların tam yolları |
| Davranış | Önceki durum, uygulanan davranış ve kabul kriteri |
| Veri etkisi | Room/JSON/Supabase etkisi, migration ve rollback |
| Test komutları | Gerçekte çalıştırılan tam komutlar |
| Test sonucu | Passed / failed / skipped / not run |
| CI | Workflow adı, run URL, head SHA ve sonuç |
| Cihaz | Model/API seviyesi, kurulum türü ve sonuç |
| Açık risk | Bilinen farklar, ertelenen işler ve dış bağımlılıklar |
| Karar | TAMAMLANDI / DEVAM EDİYOR / BEKLİYOR / ENGELLİ |
| Kabul | Kabul eden kişi/ajan ve tarih |

---

## 7. Doküman tutarlılığı ve karar kaydı

| Tarih | Karar / bulgu | Etki | Takip |
|---|---|---|---|
| 2026-12-29 | Bu takip dosyasının tek uygulama ve ilerleme kaynağı `Android_final` dalıdır. | `ANDROID_NATIVE` üzerindeki ilerleme Android_final'e otomatik aktarılmaz. | Her oturumda Android_final HEAD'ini yeniden doğrula. |
| 2026-12-29 | `Android_final` dalında 61 dosya blob'u içeren gerçek kaynak ağacı ve Kotlin/Compose uygulama kodu bulundu. | Eski takip dosyasındaki “ANDROID_NATIVE durumlarını temel al” yaklaşımı geçersizdir. | Aşama durumlarını yalnız Android_final kanıtlarıyla güncelle. |
| 2026-12-29 | `Android_final` için Android Home APK workflow'unda `e099344a1dcc72f51ce6123f9a211aa0d0053e1f` commit'inde başarılı build run'ı doğrulandı. | Debug APK üretim hattı çalışıyor; bu, test veya cihaz kabulü değildir. | Test ve cihaz kanıtlarını ayrı ekle. |
| 2026-12-29 | Ana yol haritası, blueprint, UI audit, interaction audit, ilerleme tracker ve dosya bazlı takip belgesi mevcut Compose kaynaklarıyla uzlaştırıldı. | Tarihsel 12 Aralık planlama notları güncel durumdan ayrıldı; dosya bazlı durum puanları değiştirilmedi. | Gelecek oturumlarda HEAD ve CI kanıtını yenile. |
| 2026-12-29 | Hedef `uygulama ağacı.txt` bir mimari hedef belgesidir; mevcut kaynak ağacı değildir. | Hedefteki Room/Supabase/TMDB dosyaları varmış gibi tamamlandı işaretlenemez. | Gerçek ağaç ve hedef ağaç farkını ayrıca denetle. |

---

## 8. Sonraki çalışma oturumu

1. `Android_final` dalındaki `docs/ANDROID_FINAL_ROADMAP.md` belgesini mevcut commit geçmişi ve kaynak ağacıyla uzlaştır.
2. Gerçek kaynak ağacı ile `uygulama ağacı.txt` hedef ağacını dosya/katman bazında karşılaştır; mevcut, eksik, farklı konumda ve artık gereksiz dosyaları sınıflandır.
3. Aşama 1 ve Aşama 3 için mevcut Compose uygulamasını incele; Ana Sayfa'nın hangi parçalarının gerçek, hangilerinin preview/sample/mock olduğunu kanıtla.
4. Kullanıcı onay protokolüne uygun olarak sıradaki en küçük dikey dilimi ve kabul kriterlerini raporla.
5. Her kod değişikliğini yalnızca `Android_final` üzerinde yap; test/build sonuçlarını aynı dalın commit'iyle ilişkilendir.

**Kesin çalışma kuralı:** İlerleme panosunun baz aldığı dal `Android_final`'dır. `ANDROID_NATIVE` dalı bu dosyada ilerleme kaynağı değildir. `master` ve diğer dallara kullanıcı onayı olmadan müdahale edilmez.


## 10. Kanıt-temelli ilerleme yüzdesi

**Son hesaplama:** 2026-12-29  
**Hesaplanan dal:** `Android_final`  
**HEAD:** `a74a35f925a3aab7445d97975c53b14d084b37c8`  
**İlerleme modeli:** Ağırlıklı kabul kriteri puanı (dosya sayısı veya satır sayısı değildir).

### 10.1 Hesaplama yöntemi

Her fazın toplam projedeki ağırlığı sabittir. Faz içindeki tamamlanma oranı, o fazın doğrulanabilir iş paketleri/kabul kriterleri üzerinden değerlendirilir.

`Toplam ilerleme (%) = Σ (Faz ağırlığı × Faz tamamlanma oranı)`

Bir iş paketi için puanlama:

| Kanıt durumu | Puan |
|---|---:|
| TAMAMLANDI — kod + ilgili test + gerekli cihaz/servis kanıtı | 1.00 |
| KOD TAMAM / TEST BEKLİYOR — kod mevcut, test kanıtı eksik | 0.60 |
| DEVAM EDİYOR — kısmi ve doğrulanabilir uygulama | 0.30 |
| PLANLANDI / BEKLİYOR | 0.00 |
| ENGELLİ | 0.00; engel ayrıca raporlanır |
| KAPSAM DIŞI | Paydadan çıkarılır; kullanıcı kararı kaydedilir |

**Önemli korumalar**
- Sadece dosyanın bulunması, özelliğe otomatik puan kazandırmaz.
- UI/preview/sample/mock ekranı, kalıcı veri veya canlı servis entegrasyonu olarak sayılmaz.
- Build başarısı test başarısı değildir.
- Bir fazın puanı, kabul kriterlerinin kanıt seviyesine göre verilir; tahmini kod yüzdesi değildir.
- Kapsam değişirse faz ağırlıkları ve geçmiş hesaplar sürüm notuyla yeniden hesaplanır.
- Yüzde, son doğrulanan HEAD için geçerlidir; yeni commit sonrası yeniden hesaplanmalıdır.

### 10.2 Faz ağırlıkları ve mevcut değerlendirme

| Faz | Ağırlık | Kanıtla değerlendirilen tamamlanma | Toplam katkı | Durum |
|---|---:|---:|---:|---|
| 0 — Envanter ve kararlar | 5% | 50% | 2.50 puan | DEVAM EDİYOR |
| 1 — Native temel | 10% | 40% | 4.00 puan | DEVAM EDİYOR |
| 2 — Local-first veri çekirdeği | 12% | 0% | 0.00 puan | PLANLANDI |
| 3 — Ana Sayfa dikey dilimi | 10% | 20% | 2.00 puan | DEVAM EDİYOR |
| 4 — Katalog, TMDB ve arama | 10% | 0% | 0.00 puan | PLANLANDI |
| 5 — Detay ve kişisel kütüphane | 10% | 10% | 1.00 puan | DEVAM EDİYOR |
| 6 — Öneri V3 ve Zevkim | 12% | 10% | 1.20 puan | DEVAM EDİYOR |
| 7 — İleri keşif ve ilişki grafiği | 8% | 0% | 0.00 puan | PLANLANDI |
| 8 — Profil, istatistik ve İşlem Merkezi | 8% | 10% | 0.80 puan | DEVAM EDİYOR |
| 9 — Supabase ve senkronizasyon | 10% | 0% | 0.00 puan | PLANLANDI |
| 10 — Kalite, güvenlik ve yayın | 5% | 15% | 0.75 puan | DEVAM EDİYOR |
| **GENEL** | **100%** | — | **13.25 / 100** | **%13.25** |

**Gösterilecek ağırlıklı faz ilerlemesi: %13.25.** Bu, `Android_final` dalında kanıtlanmış uygulama ve kabul kriteri ilerlemesinin ağırlıklı tahminidir; yol haritasının yazılmış olmasını veya hedef dosya ağacındaki taslak dosyaları tamamlanma saymaz.

### 10.3 Yüzdeyi güncelleme prosedürü

Her güncellemede:
1. `Android_final` HEAD ve recursive Git tree yeniden alınır.
2. Gerçek dosya ağacı, son tracker ve detaylı roadmap ile karşılaştırılır.
3. Her iş paketi için kod, test, CI, cihaz ve servis kanıtı kontrol edilir.
4. Puanlar yukarıdaki kanıt tablosuna göre atanır.
5. Faz ağırlıklarıyla toplam yeniden hesaplanır.
6. Bu tabloya hesaplama tarihi, HEAD SHA, değişen puanlar ve kanıt bağlantıları yazılır.

İlerleme yüzdesi elle artırılmaz; kanıt yoksa puan yükseltilmez. Eski bir başarılı build, daha sonra değişen kodun güncel test edildiği anlamına gelmez.

---

## 11. Android_final — doğrulanmış gerçek uygulama dosya ağacı

**Kaynak:** GitHub recursive Git tree  
**Dal:** `Android_final`  
**HEAD:** `a74a35f925a3aab7445d97975c53b14d084b37c8`  
**Git tarafından listelenen dosya sayısı:** 60  
**Tree sonucu:** `truncated=false`

Aşağıdaki ağaç, hedef mimari taslağı değil, bu HEAD'de Git tarafından izlenen gerçek dosyaların dökümüdür. Dosya ağacında bulunmayan hedef dosyalar tamamlanmış kabul edilmez.

```text
├── .github /
│   └── workflows /
│       └── android-home-apk.yml
├── android /
│   ├── app /
│   │   ├── build.gradle
│   │   └── src /
│   │       └── main /
│   │           ├── AndroidManifest.xml
│   │           ├── assets /
│   │           │   └── cinethos_mark.svg
│   │           ├── java /
│   │           │   └── app /
│   │           │       └── cinethos /
│   │           │           └── mobile /
│   │           │               ├── about /
│   │           │               │   ├── AboutComponents.kt
│   │           │               │   ├── AboutModels.kt
│   │           │               │   ├── AboutSubscreens.kt
│   │           │               │   ├── CinethosAboutFlow.kt
│   │           │               │   ├── CinethosAboutScreen.kt
│   │           │               │   └── ReleaseNotesScreen.kt
│   │           │               ├── AuxiliaryScreens.kt
│   │           │               ├── CinethosScreenStates.kt
│   │           │               ├── CinethosScreenStatesPreview.kt
│   │           │               ├── CinethosTheme.kt
│   │           │               ├── DetailScreen.kt
│   │           │               ├── explore /
│   │           │               │   ├── CinethosExplorePreviews.kt
│   │           │               │   ├── CinethosExploreScreen.kt
│   │           │               │   ├── CinethosExploreViewModel.kt
│   │           │               │   ├── ExploreModels.kt
│   │           │               │   └── ExploreRepository.kt
│   │           │               ├── HomeCollectionScreens.kt
│   │           │               ├── HomeScreen.kt
│   │           │               ├── LibraryScreen.kt
│   │           │               ├── MainActivity.kt
│   │           │               ├── OperationsCenterScreen.kt
│   │           │               ├── ProfileScreen.kt
│   │           │               ├── SeriesDetailScreen.kt
│   │           │               ├── SettingsFlowScreen.kt
│   │           │               └── taste /
│   │           │                   ├── TasteComponents.kt
│   │           │                   ├── TasteModels.kt
│   │           │                   ├── TastePreviews.kt
│   │           │                   ├── TasteSampleData.kt
│   │           │                   ├── TasteScreen.kt
│   │           │                   └── TasteViewModel.kt
│   │           └── res /
│   │               ├── drawable /
│   │               │   ├── cinethos_launcher_foreground.xml
│   │               │   └── cinethos_mark.xml
│   │               ├── drawable-nodpi /
│   │               │   └── cinethos_mark.png
│   │               ├── mipmap-anydpi /
│   │               │   └── ic_launcher.xml
│   │               ├── mipmap-anydpi-v26 /
│   │               │   └── ic_launcher.xml
│   │               ├── values /
│   │               │   ├── colors.xml
│   │               │   ├── strings.xml
│   │               │   └── styles.xml
│   │               ├── values-tr /
│   │               │   └── strings.xml
│   │               └── xml /
│   │                   └── locales_config.xml
│   ├── build.gradle
│   ├── gradle.properties
│   └── settings.gradle
├── CINETHOS_ANDROID_PROGRESS_TRACKER.md
├── docs /
│   ├── ANDROID_FINAL_APPLICATION_BLUEPRINT.md
│   ├── ANDROID_FINAL_DESIGN_SYSTEM.md
│   ├── ANDROID_FINAL_DETAILED_ROADMAP.md
│   ├── ANDROID_FINAL_ROADMAP.md
│   ├── ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md
│   ├── ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md
│   ├── ANDROID_FINAL_SUPABASE_DATA_SYNC_DESIGN.md
│   ├── ANDROID_FINAL_UI_AUDIT.md
│   ├── ANDROID_FINAL_VISUAL_DESIGN_REFERENCE.md
│   ├── ANDROID_INTERACTION_AUDIT.md
│   └── ANDROID_RECOMMENDATION_ACTOR_RELATIONSHIP.md
└── uygulama ağacı.txt
```

**Hedef mimari ağacı:** [uygulama ağacı.txt](https://github.com/SiriusBrahim/Cinethos/blob/Android_final/uygulama%20a%C4%9Fac%C4%B1.txt)  
Hedef ağaç ile gerçek ağaç farklı amaçlara sahiptir. Hedef mimariyi gerçek kaynak ağacı gibi göstermeyin.



## 12. Son doğrulanmış durum — 29 Aralık 2026

Bu bölüm, yukarıdaki tarihsel başlangıç fotoğrafının ve önceki oturum notlarının yerine geçen güncel kayıttır. Kaynaklar GitHub API üzerinden `Android_final` dalından yeniden okundu.

### 12.1 Kaynak ve CI doğrulaması

| Alan | Gerçek kontrol |
|---|---|
| Depo / dal | `SiriusBrahim/Cinethos` / `Android_final` |
| HEAD | [044c2193a498](https://github.com/SiriusBrahim/Cinethos/commit/044c2193a4980e21462615fc881287ef3c2c6a12) |
| HEAD commit mesajı | `fix(test): use activity back dispatcher in navigation test` |
| Recursive Git tree | 119 kayıt; 76 blob + 43 klasör; truncated=false |
| `android/app/` dosyaları | 58 |
| Main Kotlin kaynakları | 41 |
| Kotlin test kaynakları | 4 |
| CI run | [52604913772](https://github.com/SiriusBrahim/Cinethos/actions/runs/52604913772) |
| JVM Unit Tests | **success** |
| Compose UI Tests on emulator | **success** |
| Native Home APK | **skipped** — yalnızca workflow_dispatch ile çalışır; bu run'da APK üretimi doğrulanmadı |
| Fiziksel cihaz kabulü | Bu çalışmada yapılmadı / doğrulanmadı |

### 12.2 Son tamamlanan iş paketi — Navigation Compose geçişi

Aşağıdaki akışlar tek bir Navigation Compose back stack altında toplandı:

- Ana hedefler ve Home koleksiyon ekranları.
- Explore raf/listing akışları.
- Yardımcı sayfalar: ayarlar, hakkında ve diğer auxiliary sayfalar.
- Seri evreni detay rotası.
- Geri tuşu önceliği ve önceki route üzerinden sidebar seçiminin korunması.

İlgili kaynaklar: `core/navigation/Routes.kt`, `AppNavHost.kt`, `NavigationActions.kt`, `PrimaryNavigationHost.kt`, `MainNavigationBackHandler.kt`, `AuxiliaryScreens.kt`. Test kapsamına route builder/parser testleri, NavigationActions test güncellemesi ve sidebar ayar rotası için Compose instrumentation testi eklendi.

Kod commit'leri:
- [810c1f9](https://github.com/SiriusBrahim/Cinethos/commit/810c1f9a6d86be35631800d68cad7fa7eb04f9e5) — Explore rafları.
- [b556436](https://github.com/SiriusBrahim/Cinethos/commit/b556436616318bafa668d6a2725ba0d1a6dbcd48) — yardımcı sayfalar ve seri evreni detay akışı.
- [a1e2db9](https://github.com/SiriusBrahim/Cinethos/commit/a1e2db93c9a76ac2fbce611f34d04f1bf4495e93) — eksik yardımcı rota tanımlarının düzeltmesi.
- [044c219](https://github.com/SiriusBrahim/Cinethos/commit/044c2193a4980e21462615fc881287ef3c2c6a12) — instrumentation test geri tuşu çağrısının Activity dispatcher üzerinden düzeltilmesi.

Önceki başarısız denemeler kayıttan silinmedi. Son başarılı CI, son düzeltme commit'ini doğrular; başarısız run'lar tarihsel hata ayıklama kanıtı olarak kalır.

### 12.3 Dosya bazlı ilerleme

`uygulama ağacı.txt` hedef envanteri 162 dosya girdisidir. Yardımcı/altyapı dosyaları paydaya eklenmez. `ANDROID_FINAL_APPLICATION_FILE_TREE.md` içindeki gerçek hedef satırları yeniden sayıldığında durum dağılımı H=117, M=39, G=2, K=0, T=4, E=0, X=0; eşit ağırlıklı ilerleme **%9.10** olarak hesaplandı.

### 12.4 Aşama durumu ve kalan kabul kapıları

- Aşama 1 — Native temel: **DEVAM EDİYOR**. Ana/yardımcı ekranların NavHost'a bağlanması ve otomatik testler doğrulandı; tam hedef mimari ayrışması, fiziksel cihaz davranışı ve kalan uygulama kabuğu işleri açık.
- Aşama 3 — Ana Sayfa dikey dilimi: **DEVAM EDİYOR**. Navigation route entegrasyonu, gerçek repository/kalıcı veri ve loading-empty-error-offline kabulünün yerine geçmez.
- Navigation Compose entegrasyonunun CI doğrulaması tamamlandı; ürünün tüm gezinme davranışları için tam cihaz/parity kabulü yapılmış değildir.

### 12.5 Bir sonraki oturum için sıra

1. Önce bu dokümanların son HEAD ile eşleştiğini doğrula.
2. Kaynak incelemesinde somut bir risk doğrulandı: AppNavHost.kt içindeki dış AnimatedContent, targetState değişse de lambda parametresini kullanmıyor ve her iki animasyon içeriğinde de aynı PrimaryNavigationHost/NavHost'u aynı NavController ile oluşturuyor. Yardımcı rota geçişlerinde animasyon süresince iki NavHost'un eşzamanlı composition'a girmesi mümkün. CI'nin başarılı olması bu geçici çift-host durumunu dışlamaz.
3. Yeni mimari pakete geçmeden önce bu çift-host riskini, gezinme geçişini koruyarak tek NavHost composition olacak biçimde düzelt ve geri tuşu/yardımcı rota emulator testleriyle doğrula.
4. Sonraki paket için dosya kapsamı, kabul kriteri ve test matrisi belirle; işi bütünlüklü paket olarak uygula.


### 12.6 Son kaynak incelemesi — açık mimari risk

29.12.2026 tarihinde `AppNavHost.kt` ve `PrimaryNavigationHost.kt` doğrudan okundu. Dış `AnimatedContent` hedefi `isAuxiliaryPageOpen || isUniverseDetailOpen` olarak değişiyor; ancak içerik lambda'sı bu state'i kullanmıyor ve her iki tarafta da aynı `PrimaryNavigationHost` çağrısını üretiyor. Böylece yardımcı sayfa açılıp kapanırken aynı `NavController` ile iki `NavHost` örneğinin animasyon boyunca birlikte compose edilmesi olası.

Bu durum son CI'nin başarısız olduğu anlamına gelmez; CI başarılıdır. Ancak geçiş anındaki composition/lifecycle davranışı için test kanıtı yoktur. Bu nedenle bir sonraki kod işi yeni özellik değil, bu mimari riskin giderilmesi ve hedefli emulator testidir. Mevcut animasyon davranışı korunmalı; testleri kaldırarak veya animasyonları sessizce devre dışı bırakarak çözüm üretilmemelidir.


## 13. Son doğrulanmış durum — 31 Aralık 2026

### 13.1 Kaynak ve CI doğrulaması

| Alan | Gerçek kontrol |
|---|---|
| Depo / dal | `SiriusBrahim/Cinethos` / `Android_final` |
| Son doğrulanan HEAD | [`98ed0c5b3bd21ec5d08125508f1411656c54805d`](https://github.com/SiriusBrahim/Cinethos/commit/98ed0c5b3bd21ec5d08125508f1411656c54805d) |
| Son CI | [#382 / run 52777940379](https://github.com/SiriusBrahim/Cinethos/actions/runs/52777940379) |
| JVM unit tests | **success** |
| Compose UI emulator tests | **success** |
| Native Home APK | **skipped** — manuel `workflow_dispatch`; beklenen |
| Fiziksel cihaz kabulü | Yapılmadı / doğrulanmadı |

### 13.2 Bu oturumda doğrulanıp tamamlanan responsive UI işleri

- Sidebar menü alanı dikey kaydırılabilir; marka başlığı ve profil kartı görünür kalır. İlk testteki yinelenen metin selector hatası `sidebar-brand-title` semantics etiketiyle giderildi. Son kanıt: [CI #377 / run 52761398881](https://github.com/SiriusBrahim/Cinethos/actions/runs/52761398881), başarılı.
- Drawer genişliği ekran alanına göre hesaplanır; kompakt ekranda kullanılabilir genişliği aşmaz, tablet eşikleri korunur. Kanıt: [CI #379 / run 52763986021](https://github.com/SiriusBrahim/Cinethos/actions/runs/52763986021), JVM ve Compose UI başarılı.
- Library filtre satırı 520dp altında count + yatay kaydırılabilir filtre satırına dönüşür; 48dp minimum etkileşim yüksekliği korunur. Test, 320dp genişlikte uzun tür etiketiyle taşma/kaydırma davranışını kapsar. Kanıt: [CI #382 / run 52777940379](https://github.com/SiriusBrahim/Cinethos/actions/runs/52777940379), JVM ve Compose UI başarılı.
- #380 ve #381 başarısız denemeleri geçmişten silinmedi: önce matcher API kullanımı, ardından Activity'nin ikinci `setContent` çağrısı kök nedenleri giderildi. #382 testinde `createComposeRule()` kullanılarak bağımsız Compose içeriği kuruldu.

### 13.3 Dosya bazlı ilerleme ve kapsam sınırı

Hedef envanter `uygulama ağacı.txt` içinde 162 dosya girdisi olarak kalır. Bu UI düzenlemeleri hedef mimari dosyalarını fiziksel olarak ayırmadığından dosya ağacındaki statüler yükseltilmedi. Son kayıtlı dağılım H=117, M=39, G=2, K=0, T=4, E=0, X=0; eşit ağırlıklı ilerleme %9.10'dur. Test/yardımcı dosyaları paydaya eklenmez.

### 13.4 Sonraki UI kalite işleri

Önceki responsive adımlar (sidebar scroll, drawer width ve Library filter layout) CI ile doğrulandı. Bunlar tüm responsive kabul kapısını kapatmaz. Sıradaki planlı paketler:
1. Dokunma hedefleri (en az 48×48dp) ve tipografi/küçük metin okunabilirliği.
2. Daraltılmış alt navigasyonun keşfedilebilirliği.
3. Kart, spacing, radius ve ortak bileşen tutarlılığı.
4. Animasyon tutarlılığı ve sistem reduced-motion tercihi.
5. Light/Dark/OLED temalarının tüm ekranlarda görsel doğrulaması.

Küçük/standart/landscape/büyük font kombinasyonlarında tüm ekranların taşma kabulü ve gerçek cihaz doğrulaması açık kalır. Her sonraki paket için aynı CI ve belge güncelleme kapısı uygulanır.


## 14. Son doğrulama — dokunma hedefleri ve tipografi (31 Aralık 2026)

### 14.1 Commit ve CI kanıtı

- Dal: `Android_final`
- Kaynak HEAD: [`e8321d4b58497d04556647a1196ac604a7c70bea`](https://github.com/SiriusBrahim/Cinethos/commit/e8321d4b58497d04556647a1196ac604a7c70bea)
- CI: [#396 / run 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132)
- JVM unit tests: **success**
- Compose UI emulator tests: **success**
- Native Home APK: **skipped** — manuel `workflow_dispatch`, beklenen.
- Yerel Gradle çalıştırması bu çalışma ortamında mümkün değildi. Push öncesi kaynak/diff ve uygulanabilir statik kontroller yapıldı; CI testleri başarılıdır.

### 14.2 Uygulanan ve doğrulanan kapsam

- Sidebar navigation satırları için en az 48dp etkileşim alanı.
- Home bölüm aksiyonu, hero detay aksiyonu, tür chip'leri ve tür temizleme aksiyonu için en az 48dp sınırı.
- Library taste explore, status ve filtre kontrollerinde en az 48dp sınırı.
- Home küçük metin ölçeği 7sp'den 10sp'ye; Detail/Profile 9sp'den 11sp'ye yükseltildi.
- Home genre UI testi, dış LazyColumn'u hedef bölüme kaydırıp lazy item compose edildikten sonra chip'in 48dp boyutunu doğrular.
- Test assertion'ları kaldırılmadı veya zayıflatılmadı. İlk başarısız denemeler (#392, #394, #395) tarihsel kayıtta kalır; kök nedenler selector benzersizliği ve lazy composition/scroll sıralamasıydı. Son düzeltme #396'da geçti.

### 14.3 Dosya envanteri ve kalan kabul kapıları

Hedef envanter 162 dosyadır; bu paket hedef dosya ayrıştırması yapmadığından dosya statüleri değiştirilmedi: H=117, M=39, G=2, K=0, T=4, E=0, X=0; ilerleme **%9.10**.

Fiziksel cihaz, TalkBack, tüm ekranlarda büyük font/landscape responsive matrisi, collapsed bottom navigation affordance, reduced-motion ve Light/Dark/OLED görsel doğrulaması açık kalır. Sonraki UI paketi, önceki kalite sırasına göre collapsed bottom navigation keşfedilebilirliğidir.


## 15. Son doğrulama — daraltılmış alt navigasyon keşfedilebilirliği (31 Aralık 2026)

### 15.1 Kök neden

`AppBars.kt` içindeki `BottomBar`, kaydırmayla daraltıldığında (`isVisible = false`) yalnızca seçili sekmenin ikonunu gösteren 56dp genişliğinde bir daire çiziyordu. Bu yüzeyin açılıp kapanabildiğine dair görsel bir işaret yoktu. Erişilebilirlik tarafında da daraltılmış düğüm yalnızca seçili sayfa adını `contentDescription` olarak veriyor, `Role.Tab` ve `selected = true` bildiriyordu. Genişletme eylemi, açık/kapalı durum bilgisi ve bu düğümün bir genişletme kontrolü olduğu bilgisi semantics'e yazılmıyordu. Ayrıca içteki ikon aynı seçili etiketi ikinci kez `contentDescription` olarak taşıyordu. `BottomBar` animasyonları reduced-motion tercihini okumuyordu; daraltılmış genişlik de sabit 56dp idi ve ekran genişliğine göre sınırlama yardımcısı/testi yoktu. Seçili hedef `AppNavHost` içindeki `selectedDestination` durumunda tutulduğu için daraltma sırasında korunuyordu, ancak bu davranışın testi yoktu.

### 15.2 Uygulanan değişiklikler

- `AppBars.kt`: daraltılmış bar, seçili ikon + yukarı chevron içeren tercih edilen 76dp genişliğinde bir pill oldu. Genişlik `calculateCompactBottomBarWidth(fullWidth)` ile kullanılabilir alana sınırlanır; yükseklik 56dp ve dokunma alanı en az 48×48dp kalır.
- Daraltılmış semantics: `Role.Button`, genişletme `onClickLabel`, `"<seçili etiket>, <genişletme etiketi>"` `contentDescription` ve daraltılmış durum açıklaması. Dekoratif ikon/chevron `contentDescription = null` yapıldı; yinelenen okuma kaldırıldı.
- Genişletilmiş kapsayıcı: `primary-navigation-expanded` test etiketi ve genişletilmiş durum açıklaması. Sekmelerin mevcut `Role.Tab`/`selected` semantics davranışı korundu.
- `rememberReducedMotion()`: görünürlük geçişi 0ms, aktif pill indeksi `snap()`, sekme zıplama animasyonu kapalı, ikon renk/ölçek geçişleri 0ms.
- `values/strings.xml` ve `values-tr/strings.xml`: `nav_expand`, `nav_state_collapsed`, `nav_state_expanded` anahtarları eklendi.
- Sistem geri davranışı ve `MainNavigationBackHandler` öncelik sırası değiştirilmedi. Daraltma navigasyon katmanı değil, yalnızca arayüz kabuğu durumudur; geri tuşu mevcut hedef/katman davranışını korur.

### 15.3 Eklenen testler

- JVM: `BottomBarMetricsTest.kt` (4 test) — kompakt genişlik tercih değeri, kullanılabilir genişliği aşmama, 0/negatif genişlik ve reduced-motion geçiş süresi.
- Compose UI: `BottomBarCompactTest.kt` (4 test) — daraltılmış görünümde genişletme etiketi/semantics/durum/rol ve 48×48dp dokunma alanı; genişletmede seçili sekmenin korunması; sekme seçip daraltma/yeniden genişletmede seçimin korunması; 280dp genişlikte açık/kapalı durumda taşma olmaması.
- Mevcut `MainActivityNavigationTest` ve diğer testler değiştirilmedi; assertion'lar kaldırılmadı.

### 15.4 Gönderim öncesi kontroller

- Yerel Gradle bu kez kullanılabildi: JDK 21, Gradle 8.11.1 ve Android SDK 35 bu çalışma ortamında kuruldu.
- `gradle testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon`: `BUILD SUCCESSFUL`. JVM testleri: 23 test, 0 hata (`BottomBarMetricsTest` 4, `NavigationActionsTest` 5, `RoutesTest` 12, `TasteMatchCategoryTest` 2). Android instrumentation test kaynakları derlendi.
- `gradle lintDebug --no-daemon`: `BUILD SUCCESSFUL`; yalnızca önceden var olan uyarılar (ör. `BottomBar` modifier parametre sırası) görüldü, yeni hata yok.
- `git diff --check`: temiz.
- Yerel emulator Compose UI testi çalıştırılamadı: ortamda `/dev/kvm` ve emulator yok. Bu kanıtı CI emulator işi sağladı.
- Diff ve kaynak incelemesi yapıldı; istenmeyen dosya değişikliği yok.

### 15.5 Commit ve CI kanıtı

- Dal: `Android_final`
- Kaynak commit: `92e60d9afd2ae9822fd89b346ad848a9eb2770b2`
- CI: [#397 / run 52859983745](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745)
- JVM unit tests: **success**
- Compose UI emulator tests: **success**
- Native Home APK: **skipped** — manuel `workflow_dispatch`, beklenen.
- CI çalışırken kod değiştirilmedi.

### 15.6 Envanter ve kalan kabul kapıları

Gerçek ağaç kontrolü: 124 recursive kayıt (79 blob + 45 klasör); `src/main` 41 Kotlin, `src/test` 4 Kotlin, `src/androidTest` 3 Kotlin dosyası. İki yeni test dosyası yardımcı/test dosyasıdır ve hedef paydaya eklenmez. Hedef envanter 162 kayıt; dağılım H=117, M=39, G=2, K=0, T=4, E=0, X=0; ilerleme **%9.10** olarak kaldı (hedef dosya ayrıştırması yapılmadı).

Daraltılmış alt navigasyon için görsel ipucu, 48×48dp dokunma alanı, açık/kapalı semantics, seçim koruma, dar genişlikte taşmama ve bottom bar için reduced-motion otomatik testlerle doğrulandı. Fiziksel cihaz, TalkBack, tüm ekranlarda büyük font/landscape matrisi, diğer ekranlarda reduced-motion kapsamı ve Light/Dark/OLED görsel doğrulaması açık kalır. Sıradaki UI paketi tasarım sistemi/bileşen tutarlılığıdır.


## 16. Son doğrulama — tasarım sistemi/bileşen tutarlılığı (31 Aralık 2026)

### 16.1 Denetim bulguları ve kök neden

- **P0 — Tema tokenı yerine sabit alt navigasyon renkleri:** `AppBars.kt` içindeki genişletilmiş `BottomBar` sekme ikonları seçili için `Color(0xFFEDE7FF)`, seçili olmayan için `Color(0xFF7D8597)` kullanıyordu. Bu değerler Light temada neredeyse beyaz yüzey üzerinde seçili ikonu görünmez kılıyor, vurgu paleti değişince güncellenmiyor ve aynı bileşendeki kompakt pill'in `palette.accent` kullanımıyla çelişiyordu. Beş ana sekmenin tümünde görülen en yüksek etkili sorundu.
- **P0/P1 — Okunabilir minimum tipografi altı metinler:** 12 kaynak dosyasında 48 adet `10.sp` metin vardı; tasarım sistemi belgesindeki minimum 11sp kuralına ve ekranların genel 11–12sp metadata diline aykırıydı.
- **P1 — 48dp altı kalan özel dokunma hedefleri:** Explore filtre/temizle/bölüm aksiyonu, Taste profil düzenle/filtre pill/sırala/uyum rozeti/kaydetme/daha fazla, Settings vurgu kartları ve seçici satırları, Operations aksiyon/sıklık chip'leri, Home şans önerisi aksiyonları, About geri bildirim kategorisi ve Detail geri/durum/uyum metrik kontrolleri 48dp altında kalıyordu.
- **P1 — Diyalog tutarsızlığı:** 7 `AlertDialog` üç farklı yüzey (backgroundElevated/cardSurface/default surface), farklı başlık ölçüleri (16/17/varsayılan) ve farklı buton ağırlıkları kullanıyordu.
- **P1 — About akışı açık temada koyu şema:** `CinethosAboutTheme` her zaman `darkColorScheme` kuruyordu; sağlanmayan Material rolleri Light temada koyu taban değerlerini kullanabiliyordu.
- **P1/P2 — Reduced-motion kapsamı:** `PrimaryNavigationHost` rota geçişleri ve `SettingsFlowScreen` iç sayfa geçişleri sabit süre kullanıyor, `rememberReducedMotion()` değerini okumuyordu.
- **P2/P3 — Açık kalan tutarlılık borcu:** Ekran başlıkları 19/20/22/26/30sp arasında değişiyor ve ortak tipografi ölçeği token'ı yok; standart 16dp kart yarıçapından sapan 13/14/15/17/18dp yüzeyler var; Detail uyum renkleri sabit, Taste ise palete bağlı; Home/Detail/Taste dekoratif animasyonları reduced-motion'ı okumuyor; bazı erişilebilirlik metinleri string resource yerine sabit Türkçe; eski `CinethosColors`/`DetailColors` yalnız koyu önizleme paletleri duruyor.

### 16.2 Uygulanan değişiklikler

- `AppBars.kt`: `bottomBarIconTint(isSelected, palette)` yardımcı fonksiyonu eklendi; seçili ikon `palette.accent`, seçili olmayan `palette.textSecondary`. Bar ve seçili pill kenar vurguları `palette.isDark` / `palette.divider` / `palette.accent` tokenlarına bağlandı.
- `AboutComponents.kt`: `CinethosAboutTheme` aktif paletin `isDark` değerine göre `darkColorScheme`/`lightColorScheme` seçiyor; `surfaceVariant` ve `outline` rolleri eklendi.
- 12 dosyada tüm `10.sp` değerleri 11sp'ye yükseltildi; sıkışık `lineHeight` değerleri 15/16sp'ye çekildi.
- Explore, Taste, Settings, Operations, Home, About ve Detail ekranlarındaki kalan kompakt kontroller en az 48×48dp dokunma alanına kavuştu; görsel boyutu korunması gereken Taste uyum rozeti ve kaydetme ikonu dış 48dp kapsayıcıyla sarıldı.
- Detail, Library, Taste, About, Settings ve Operations diyalogları ortak `backgroundElevated` yüzeyi, `textPrimary`/`textSecondary` içerik renkleri, 18sp SemiBold başlık ve accent SemiBold onay butonuna hizalandı.
- `PrimaryNavigationHost.kt`: `navigationTransitionDurations(reducedMotion)` yardımcı fonksiyonu ile yardımcı sayfa/evren detay geçişleri reduced-motion'da 0ms; `SettingsFlowScreen.kt` iç `AnimatedContent` süreleri de reduced-motion'da 0ms.
- Yeni testler: `BottomBarThemeColorTest.kt` (2 JVM), `NavigationTransitionTest.kt` (2 JVM), `TastePillTouchTargetTest.kt` (1 Compose UI). Mevcut testler ve assertion'lar değiştirilmedi.

### 16.3 Gönderim öncesi kontroller

- `gradle testDebugUnitTest compileDebugAndroidTestKotlin --no-daemon`: `BUILD SUCCESSFUL`. JVM testleri: 27 test, 0 hata (`BottomBarMetricsTest` 4, `BottomBarThemeColorTest` 2, `NavigationActionsTest` 5, `NavigationTransitionTest` 2, `RoutesTest` 12, `TasteMatchCategoryTest` 2). Android instrumentation test kaynakları derlendi.
- `gradle lintDebug --no-daemon`: `BUILD SUCCESSFUL`; yalnızca önceden var olan uyarılar, yeni hata yok.
- `git diff --check`: temiz.
- Kaynak taraması: `fontSize = 10.sp` kalmadı (0 eşleşme).
- Yerel emulator Compose UI testi çalıştırılamadı: ortamda `/dev/kvm` ve emulator yok. Bu kanıtı CI emulator işi sağladı.

### 16.4 Commit ve CI kanıtı

- Dal: `Android_final`
- Kaynak commit: `6279c3cee7fdaa1109b3e05d3ab2867400d18bb6`
- CI: [#398 / run 52873048340](https://github.com/SiriusBrahim/Cinethos/actions/runs/52873048340)
- JVM unit tests: **success**
- Compose UI emulator tests: **success**
- Native Home APK: **skipped** — manuel `workflow_dispatch`, beklenen.
- CI çalışırken kod değiştirilmedi.

### 16.5 Envanter ve kalan kabul kapıları

Gerçek ağaç kontrolü: 128 recursive kayıt (82 blob + 46 klasör); `src/main` 41 Kotlin, `src/test` 6 Kotlin, `src/androidTest` 4 Kotlin dosyası. Üç yeni test dosyası yardımcı/test dosyasıdır ve hedef paydaya eklenmez. Hedef envanter 162 kayıt; dağılım H=117, M=39, G=2, K=0, T=4, E=0, X=0; ilerleme **%9.10** (hedef dosya ayrıştırması yapılmadı).

Bu paket Light/Dark/OLED token kullanımını, 11sp minimum metni, kalan 48dp hedefleri, diyalog yüzeylerini ve navigasyon/Settings reduced-motion davranışını güçlendirdi. Açık kalanlar: ortak tipografi ölçeği token'larının tüm ekranlara uygulanması ve başlık hiyerarşisi farkları; 16dp standart dışındaki kart yarıçapları; sabit uyum rozeti/placeholder renkleri ve eski önizleme paletleri; Home/Detail/Taste sürekli animasyonlarında reduced-motion; sabit Türkçe erişilebilirlik metinleri; fiziksel cihaz, TalkBack, büyük font/landscape ve Light/Dark/OLED görsel doğrulaması. Sıradaki UI paketi, önceki kalite sırasına göre tema doğrulaması ve tipografi ölçeği tutarlılığıdır.


## 17. Son doğrulama — kapsamlı UI tasarım sistemi, reduced-motion ve erişilebilirlik (31 Aralık 2026)

### 17.1 Denetim bulguları ve kök nedenler

- **P0/P1 — Reduced-motion boşlukları:** Home/Detail dekoratif sonsuz animasyonları, Home şans önerisi crossfade'ı, Detail bahar/renk/`AnimatedContent` geçişleri, Operations bölüm geçişleri ve `AppNavHost` alt bar görünürlüğü `rememberReducedMotion()` değerini yok sayıyordu. Taste geri bildirimi statikti ancak otomatik kapanma süresi hareket tercihine göre farklılaşmıyordu.
- **P0/P1 — Eski koyu paletler ve sabit renkler:** `CinethosColors` ve `DetailColors` yalnız koyu önizleme/prototip değerleri tutuyordu. `DetailScreen` uyum kategorileri sabit hex renklerden geliyordu; görsel fallback gradyanları, Settings switch/avatar renkleri ve Profile avatar/favori yüzeyi tema dışı sabitler içeriyordu. Operations önizleme teması yalnız koyu şema kuruyordu.
- **P1 — Dağınık tipografi ve yarıçaplar:** Ortak tipografi/radius/spacing tokenı yoktu; ekran başlıkları ve 11/12sp metinler yerel `fontSize` sabitleriyle tekrarlanıyordu. Kart yüzeylerinde 13/14/15/17/18dp, chip/pill alanlarında 22/30dp standart dışı yarıçaplar vardı.
- **P1 — Sabit Türkçe erişilebilirlik metinleri:** AppBars, Taste, Detail, Profile, Library, Search, About, Auxiliary, Operations, SeriesDetail, Explore, Home ve marka bileşeninde kullanıcıya gösterilen bazı `contentDescription` ve semantics metinleri string kaynakları yerine sabit Türkçeydi.

### 17.2 Uygulanan değişiklikler

- `CinethosTheme.kt`: `CinethosTypography` (Display 32 Bold → Caption 11 Medium, minimum 11sp), `CinethosShapes` (Small 8 / Medium 12 / Large 16 / XLarge 20 / Hero 24 / Pill), `CinethosSpacing` (4dp tabanlı ölçek + 48dp TouchTarget), `onAccent` ve beş uyum kategorisi rengi Light/Dark/OLED için eklendi. Feature paletleri bu merkezi değerlere bağlandı.
- Reduced-motion: Home/Detail sonsuz arka plan ve aperture animasyonları tercih açıkken hiç başlatılmıyor; Home/Detail/Operations `AnimatedContent`/`Crossfade`/renk geçişleri 0ms/statik; `AppNavHost` alt bar görünürlüğü `EnterTransition.None`/`ExitTransition.None`; Operations export açılımı anlık; Taste geri bildirimi hareket azaltılmışken daha uzun süre statik tutuluyor. BottomBar, navigasyon ve About akışındaki mevcut reduced-motion davranışı korundu.
- Tema/renk: `CinethosColors` ve `DetailColors` kaldırıldı; preview'lar merkezi `CinethosTheme` kullanıyor. `DetailScreen` uyum kategorileri palete bağlı; `CinethosImageFallback` varsayılanları palet türevli; Settings switch/seçili işaret/avatar ve Profile avatar/favori yüzeyi palete bağlandı; Operations tema sarmalayıcısı Light/Dark uyumlu.
- Tipografi/yüzeyler: Ekran başlıkları, bölüm başlıkları, kart/dialog başlıkları ve 11/12sp metinler ortak tokenlara bağlandı; min 11sp korundu. Kart yarıçapları 13/14/15/17/18dp → `CinethosShapes.Large` (16dp), küçük yüzeyler `Medium`/`Small`, chip/pill alanları `Pill` olarak standartlaştırıldı. Yalnız kompakt gösterge/ikon (4–10dp), drawer uçları ve gerekçeli artwork/poster/önizleme renkleri istisna bırakıldı.
- Erişilebilirlik: Yeni `a11y_*` string kaynakları İngilizce varsayılan ve Türkçe karşılıklarıyla eklendi; parametreli biçimler kullanıldı. Taste katman ve filtre çipleri seçili durumu semantics ile bildiriyor; Taste katman çipine 48dp hedef eklendi. `MainActivityNavigationTest` menü etiketini resource üzerinden okuyacak şekilde güncellendi; assertion'lar korundu.

### 17.3 Testler ve gönderim öncesi kontroller

- Yeni JVM testleri (`CinethosDesignSystemTest.kt`, 5 test): Light/Dark/OLED ayrımı ve OLED gerçek siyah zemin, uyum/status renk ayrımı; tipografi min 11sp ve sıralı hiyerarşi; radius/spacing 4dp ve 48dp hedef; reduced-motion 0ms süre yardımcısı; TR/EN `a11y_*` anahtar parity.
- Yeni Compose UI testleri (`DesignSystemUiTest.kt`, 4 test): PageTopBar geri açıklaması + 48dp; AboutTopBar 320dp/dar ekran + 2× font ölçeği; Taste seçili katman semantics/açıklama/48dp; BottomBar reduced-motion override ile genişleme.
- Yerel ön-gönderim: `gradle assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon` → `BUILD SUCCESSFUL`; 32 JVM testi, 0 hata (`CinethosDesignSystemTest` 5, `BottomBarMetricsTest` 4, `BottomBarThemeColorTest` 2, `NavigationActionsTest` 5, `NavigationTransitionTest` 2, `RoutesTest` 12, `TasteMatchCategoryTest` 2); androidTest kaynakları derlendi; lint başarılı; `git diff --check` temiz.
- Statik taramalar: `CinethosColors`/`DetailColors`/`badgeColor`/`toPaletteColor` 0; 13/14/15/17/18/22/30dp radius 0; açık `fontSize < 11sp` 0; sabit Türkçe `contentDescription` 0.
- Yerel emulator Compose UI testi çalıştırılamadı: ortamda `/dev/kvm` ve emulator yok. Bu kanıtı CI emulator işi sağladı.

### 17.4 Commit ve CI kanıtı

- Kod commit'i: `ce4d5c8610fab92fd7de36f0260a1acd3b353610` (`Android_final`)
- CI: [CI run 52878908269](https://github.com/SiriusBrahim/Cinethos/actions/runs/52878908269) — `Run JVM unit tests` **success**, `Run Compose UI tests on emulator` **success**, `Build native Home APK` **skipped** (manuel `workflow_dispatch`, beklenen).
- CI süresince kod değiştirilmedi.

### 17.5 Envanter, ilerleme ve kalan açık işler

- Gerçek ağaç: 130 recursive kayıt (84 blob + 46 klasör); `src/main` 41 Kotlin, `src/test` 7 Kotlin, `src/androidTest` 5 Kotlin. İki yeni test dosyası hedef paydaya eklenmez.
- Hedef envanter 162; dağılım H=117, M=39, G=2, K=0, T=4, E=0, X=0; eşit ağırlıklı ilerleme **%9.10** (hedef dosya ayrıştırması/taşınması yapılmadı).
- Açık kalanlar: fiziksel cihaz, TalkBack, tüm ekranlarda büyük font/landscape ve Light/Dark/OLED görsel doğrulaması; `Typography.kt`/`Shapes.kt`/`Dimensions.kt`/`Color.kt` hedef dosya ayrımı; kompakt radius/glyph istisnaları ile artwork/poster/önizleme swatch renklerinin görsel incelemesi; feature preview palet varsayılanları ve kalan yerel kompakt font boyutları.


## 18. Son doğrulama — bağımsız UI denetimi sonrası bütünleşik düzeltme paketi (1 Ocak 2027)

### 18.1 Başlangıç, kapsam ve kök nedenler

- Başlangıç HEAD: `284ba6a89e97ad8fadfda44c3b405c9e71c07191`; bitiş kod HEAD: `fa953da707a510fde665f3ed50b98a157ea22f33` (`Android_final`).
- Kök nedenler: responsive davranış yalnızca Kütüphane filtrelerinde parçalıydı; tablet/yatay ekranlarda tek kolon telefon düzeni büyüyordu. Tipografi çoğunlukla ekran içi `fontSize` sabitleriyle yönetiliyordu; radius ve spacing ortak role bağlı değildi. Reduced Motion politikası Home/Detail dekoratif sonsuz animasyonları dahil tüm alanlarda izlenmiyordu. Sabit erişilebilirlik metinleri ve composite navigasyon açıklaması string kaynakları dışındaydı. Light/Dark/OLED kontrastı otomatik doğrulanmıyordu; açık tema Midnight Violet accent açık yüzeyde 4.5:1 altında kalabiliyordu.

### 18.2 Uygulanan değişiklikler

- `core/designsystem/CinethosLayout.kt`: `CinethosLayout`, `CinethosLayoutInfo`, `CinethosWindowClass`, `resolveCinethosLayoutInfo`, `rememberCinethosLayoutInfo`, `CinethosResponsiveRoot`; 320/360/393/412/600/840dp sınıfları, içerik genişliği sınırları, landscape ve fontScale bilgisi.
- Tokenlar (`CinethosTheme.kt`): tipografi rolleri `ScreenTitle`, `SectionTitle`/`TitleMedium`, `CardTitle`, `Body`, `Secondary`, `Button`, `Overline`, marka `RankNumber` 64sp, `RatingValue` 28sp, `Monogram` 24sp ve `CinethosMaterialTypography`; radius `LargeCard`, `Card`, `SmallCard`, `Dialog`, `Button`, `Chip`, `IconControl`, `Drawer`, `Sheet`; spacing `Xxs`, `ScreenHorizontal`, `CardPadding`, `SectionGap`, `LargeSectionGap` (4dp tabanlı).
- Responsive düzen: Home, HomeCollection, Library, Profile, Taste, Explore, Search, SeriesDetail, Detail, Settings, About, Operations ve Auxiliary ekranlarında `CinethosResponsiveRoot`/genişlik sınırı; Library/Taste/Profile tür satırları ve Recent koleksiyonu çok kolonlu; Explore raf grid'i `GridCells.Adaptive(156.dp)`, Search grid'i adaptive 140dp; HomeCollection Recent genişlik sınıfına göre 2/3/4 kolon.
- 48dp ve semantics: 48×48dp hedefler (geri/arama/ikon butonları, kartlar, kapsüller, seçim kontrolleri, dialog eylemleri, liste satırları) kaynak taramasıyla gözden geçirildi; `Role`/`selected`/`stateDescription`/`contentDescription` eklendi. Bu Compose sürümünde çözülmeyen `expanded` semantics özelliği yerine genişletme durumu yerelleştirilmiş `stateDescription` ile verildi.
- Reduced Motion: mevcut `rememberReducedMotion()` korunarak Home ambient dalga/nokta arka planı, Detail ambient arka planı ve diyafram dönme/nefes animasyonu tercih açıkken hiç başlatılmıyor/statik kalıyor; BottomBar, navigasyon, Settings, Operations ve Taste mevcut davranışı korunuyor.
- Kaynaklar: yeni 10 `a11y_*` anahtarı İngilizce/Türkçe olarak eklendi; `a11y_nav_compact_state` composite açıklaması kaynaklaştırıldı; tüm ekran `fontSize` sabitleri tokenlara taşındı (yalnız `CinethosTheme.kt` token tanımlarında `fontSize` kaldı).
- Tema: açık tema Midnight Violet accent `#6B4EFF` → `#5B3FE0` ile açık yüzeyde 4.5:1 kontrasta çıkarıldı; OLED gerçek siyah korunarak metin/kart ayrımı korundu.

### 18.3 Testler ve yerel/gönderim kontrolleri

- JVM (`testDebugUnitTest`): **36 test, 0 hata**. `CinethosDesignSystemTest` 7 (palet farkları, 11sp/sıralı tipografi, 4dp radius/spacing, yeni semantik token eşleşmeleri, Light/Dark/OLED × 4 accent kontrast, reduced-motion 0ms, TR/EN `a11y_*` anahtar + format parity); `CinethosLayoutTest` 2 (6 genişlik sınıfı, yatay/large-font, içerik sınırları); `BottomBarMetricsTest` 4, `BottomBarThemeColorTest` 2, `NavigationActionsTest` 5, `NavigationTransitionTest` 2, `RoutesTest` 12, `TasteMatchCategoryTest` 2.
- Compose UI (`compileDebugAndroidTestKotlin` + CI emülatör): 7 dosyada **28 test**. Yeni `ResponsiveUiMatrixTest` 6 test; yeni `AccessibilityAndMotionUiTest` 6 test. Mevcut `DesignSystemUiTest` 4, `LibraryResponsiveLayoutTest` 1, `TastePillTouchTargetTest` 1, `BottomBarCompactTest` 4, `MainActivityNavigationTest` 6 korunarak geçti.
- Responsive matris kapsamı: Home collections 4 sayfa 320/360/393/412dp × 1.0/1.3/1.5/2.0 + 600×800@1.5, 840×400@2.0, 840×800@1.0 (Universes/Recent); Library 320/360/393/412 × 1.0/2.0 + 600×800@1.5 geniş 2 kolon + 320×720@2.0 boş durum; Home/Detail 320×720@2.0, 360×720@1.0, 412×720@1.5, 840×400@2.0; Taste/Explore/Profile/SeriesDetail/Search/Settings/Operations 320×720@2.0, 393×720@1.0, 840×400@2.0; About 320×720@2.0, 412×720@1.3, 840×400@2.0.
- 48dp/semantics: PosterCard durum hedefi 48dp + kaynaklı açıklama + click; Home collection chip 48dp + selected; mevcut topbar/taste/library 48dp assertion'ları korundu. Kaynak taraması: doğrudan ekran `fontSize` 0, hedef dışı `RoundedCornerShape(<sayı>)` kalanları yalnız gerekçeli küçük badge/önizleme parçaları.
- Reduced-motion testleri `LocalReducedMotionOverride` ile kontrollü izole edildi; `home-motion-static/animated`, `detail-ambient-static/animated`, `detail-aperture-static/animated` etiketleri tercihin davranışı değiştirdiğini doğruluyor.
- Yerel: `gradle assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug --no-daemon` → `BUILD SUCCESSFUL`; `git diff --check` temiz. Yerelde `/dev/kvm`/emülatör yok; Compose UI testleri CI emülatöründe çalıştı.

### 18.4 CI kanıtı, envanter ve kalan işler

- **CI:** [Run 53194515983](https://github.com/SiriusBrahim/Cinethos/actions/runs/53194515983) — `Run JVM unit tests` **success**, `Run Compose UI tests on emulator` **success**, `Build native Home APK` **skipped** (manuel `workflow_dispatch`; başarılı test yerine sayılmaz). CI süresince kod değiştirilmedi.
- **Kod commit'i:** `fa953da707a510fde665f3ed50b98a157ea22f33` (`Android_final`).
- **Envanter:** 134 recursive ağaç kaydı (88 blob + 46 klasör); `src/main` 42 Kotlin, `src/test` 8 Kotlin, `src/androidTest` 7 Kotlin. Hedef envanter 162; dağılım H=117, M=39, G=2, K=0, T=4, E=0, X=0; eşit ağırlıklı ilerleme **%9.10** (hedef dosya ayrımı yapılmadı).
- **Doğrulanamayan/kalan:** fiziksel cihaz ve TalkBack denetimi, gerçek ekran görüntüsüyle Light/Dark/OLED görsel karşılaştırması, dialog/BottomSheet/klavye açık matrisi, ReleaseNotes/Feedback/License alt ekranlarının bağımsız matrisi, divider ince çizgi kontrastı ve OEM davranışı yapılmadı. Otomatik test başarısı fiziksel cihaz görsel kabulü değildir.


Bu bölüm, ilerleme panosunun 2027-01-02 tarihli son durumunu ve kabul paketi kanıtlarını günceller.

## 2027-01-02 — Nihai responsive, erişilebilirlik ve görsel kabul paketi CI doğrulaması

- **Başlangıç / bitiş kod HEAD:** `dae058851f9fe05af148014a64431bf8271ea1b2` → `8ca5aacc3efa0316de60662a340aabdc5f4cb7ba` (`Android_final`). Ana paket kodu `67740a83` commit'iyle, CI/test/ölçüm ve görsel düzeltmeleri ise `f464b4f8`, `32100306`, `cd38a864`, `0faea50f`, `58d30593`, `43f6e0d5`, `3afdeeae`, `50d535e8` ve `8ca5aacc` commit'leriyle geldi. Bu belge güncellemesi kod değişikliği olmadan ayrı bir commit'tedir.
- **CI:** [Run 53222719520](https://github.com/SiriusBrahim/Cinethos/actions/runs/53222719520) (#410) — `Run JVM unit tests` = `success` (38 JVM testi, 8 dosya, 0 hata); `Run Compose UI tests on emulator` = `success` (34 enstrümantasyon testi, 10 test sınıfı + 1 ölçüm yardımcısı, 11 dosya, 0 hata); `Build native Home APK` = `skipped` (yalnız manuel `workflow_dispatch`; test başarısı sayılmaz).
- **CI artifact kanıtı:** `cinethos-theme-screenshots` (artifact 18435426108, 39 PNG: 13 ekran × Light/Dark/OLED) ve `cinethos-instrumentation-reports` (artifact 18434513198) aynı CI çalışmasında üretildi.
- **Gerçek ağaç ve envanter:** 140 recursive kayıt = 93 blob + 47 klasör; `android/app/src/main` 42 Kotlin, `src/test` 8 Kotlin, `src/androidTest` 11 Kotlin dosyası (10 test sınıfı + `LayoutAcceptance.kt`). Yeni dosyalar: `.github/scripts/run-android-instrumentation.sh`, `LayoutAcceptance.kt`, `LocalizationUiTest.kt`, `ScreenAcceptanceUiTest.kt`, `ThemeScreenshotTest.kt`; bunlar test/CI yardımcılarıdır, hedef envanter paydasına eklenmez. Hedef 162 girdi, durum dağılımı H=117, M=39, G=2, K=0, T=4, E=0, X=0 ve eşit ağırlıklı ilerleme **%9.10** olarak korunur (hedef dosya durumları bu pakette değişmedi).
- **Responsive matris (risk tabanlı, gerçek ölçüm):** Telefon genişlikleri 320/360/393/412dp, tablet 600/840dp; font ölçekleri 1.0/1.3/1.5/2.0; yatay 840×400dp dahil. `ResponsiveUiMatrixTest` (6 test) koleksiyon ekranlarını telefon genişliği × font ölçeği çaprazında; Library, Home/Detail, Taste/Explore/Profile/Series/Search/Settings/Operations ve About ekranlarını risk tabanlı seçilmiş konfigürasyonlarda (ör. 320×720/2.0, 393×720/1.0, 600×800/1.5, 840×400/2.0) ölçer. `ScreenAcceptanceUiTest` (4 test) yardımcı ekranlar + About alt ekranlarını (ReleaseNotes/Feedback/License/Terms/Privacy), Library kaldırma diyaloğu, Detail puanlama ve Taste eşleşme diyaloğunu ve Search/Feedback alanlarının 320×720dp + 2.0 fontta kullanılabilirliğini kapsar. Ölçüm yalnız kök görünürlüğüne bakmaz: `LayoutAcceptance.assertLayoutAcceptance` tüm bu ekranlarda tıklanabilir düğümlerin gerçek 48×48dp sınırlarını, yatay taşmayı (kaydırılabilir eksen hariç) ve metin kırpmasını gerçek satır uzanımları (`getLineRight/getLineLeft`, paragraf yüksekliği, `didExceedMaxLines`) ile denetler. BottomSheet, gerçek IME animasyonu ve tüm ekranların tüm genişlik × font çaprazı bu otomatik matrisin dışında olup açık kalan kabul maddeleridir.
- **48×48dp kapsamı:** Material `Button`/`TextButton` varsayılan 40dp yüksekliği, diyalog/aksiyon kullanımlarının tamamında (19 kullanım; OperationsCenter, SettingsFlow, CinethosScreenStates, Library, Detail, TasteComponents, AboutFlow, AboutSubscreens) `heightIn(min = 48.dp)` ile 48dp'ye çıkarıldı. Profil ayarları `IconButton`'ı da 40dp'den 48dp'ye çıkarıldı. Mevcut kompakt kontroller ve yeni eklenen kapsam ölçümü, test edilen ekran matrislerindeki tüm tıklanabilir düğümleri denetler; bu, her ekranın her durumunun fiziksel cihazda ayrı ayrı denetlendiği anlamına gelmez.
- **Erişilebilirlik ve yerelleştirme:** `DetailWatchState`, `LibraryWatchStatus`, `LibraryStatusFilter`, `SeriesEntryStatus`, `TasteMatchTier` başlığı, Search sıralama etiketleri, Library filtre başlıkları, Operations dışa aktarma etiketi ve Taste sıralama etiketi `labelRes()`/`titleRes()` + `@Composable localizedLabel()` üzerinden TR/EN kaynaklarına bağlandı. `values/strings.xml` ve `values-tr/strings.xml` dosyalarına 29 yeni anahtar eklendi (her iki dosyada 75 anahtar); JVM parite testi ve dinamik durum eşleme testleri (`dynamicAccessibilityLabelsMapToDistinctLocalizedResources`) ile `LocalizationUiTest.watchStateLabelsAndCombinedDescriptionFollowSelectedLanguage` bunu doğrular. Ortak alıntı sözcük `library_filter_format` "TR farklı olmalı" kontrolünden bilinçli olarak hariç tutulur. Dokunulan Kotlin dosyalarında kullanıcıya görünen erişilebilirlik/durum metinleri için sabit metin bırakılmadı; `rememberReducedMotion()` hareket azaltma davranışı testlerle korunur.
- **Spacing token kullanımı ve istisnalar:** `CinethosSpacing` token'ları 15 ana ekran dosyasında uygulandı; statik `primaryScreensUseCentralSpacingTokens` testi ana ekranlarda merkezi token kullanımını denetler. Tüm dp değerlerini 4'ün katına zorlamak yerine poster/backdrop gradyanları, dekoratif glyph/overlay boyutları, Canvas geometri oranları ve bileşene özel kompakt ölçüler bilinçli istisna olarak bırakıldı.
- **Görsel kanıt ve inceleme:** `ThemeScreenshotTest` 393×852dp, density 1, fontScale 1, reduced motion açık ve varsayılan İngilizce ile 13 ekranı (home, library, library_filtered, library_empty, taste, explore, profile, detail, series_detail, search, settings, operations, about) Light/Dark/OLED temalarında gerçek Compose render olarak üretir. 39 PNG indirildi; Home/Dark/OLED, Detail/Dark/OLED, Library, Taste, Series, About, Explore, Profile, Search, Settings ve Operations ekranları incelendi (görsel inceleme, aynı ekran içerikli önceki CI artifact 18434191358 üzerinden yapıldı; son çalıştırmada değişen tek ekran kodu Profile ayarları düğümüdür). İncelemede bulunan Home ve SeriesDetail hero kontrast sorunları, Taste tek kart genişliği ve Home hero'daki siyah radyal leke düzeltildi; son Home Light/Dark/OLED ve Library Light görüntüleri temiz doğrulandı. Bu görüntüler emülatör Compose test çıktısıdır; fiziksel cihaz görsel kabulü değildir.
- **Yerel ön kontroller:** `assembleDebug`, `testDebugUnitTest` (38 test, 0 hata), `compileDebugAndroidTestKotlin`, `lintDebug` ve `git diff --check` başarılı; yerel emülatör/KVM olmadığı için enstrümantasyon yalnız CI emülatöründe koştu.
- **Doğrulanmayan / açık kalanlar:** Fiziksel Android cihazda gerçek TalkBack oturumu, gerçek IME animasyonu, OEM klavye/geri tuşu davranışı ve cihaz üzerinde Light/Dark/OLED görsel kabulü yapılmadı. Otomatik emülatör testleri ve ekran görüntüleri bunların yerine geçmez. Hedef mimari dosya bölünmesi ve hedef envanterdeki diğer açık dosyalar bu paketin kapsamı dışındadır.
