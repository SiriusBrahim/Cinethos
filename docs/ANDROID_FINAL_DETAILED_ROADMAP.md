# Cinethos Android_final — Detaylı Uygulama Yol Haritası

> **Güncel uygulama durumu — 29.12.2026:** `Android_final` dalında Navigation Compose ile ana hedefler, Home koleksiyonları, Explore rafları, yardımcı sayfalar ve seri evreni detay rotası NavHost back stack'e bağlandı. Son HEAD: `044c2193a4980e21462615fc881287ef3c2c6a12`. [CI run 52604913772](https://github.com/SiriusBrahim/Cinethos/actions/runs/52604913772): JVM Unit Tests ve Compose UI Tests on emulator `success`; Native Home APK `skipped` (manuel tetiklemeli). Bu durum navigasyon entegrasyonunu doğrular; fiziksel cihaz kabulü veya tüm uygulama özelliklerinin tamamlandığını göstermez. Ayrıntılı dosya ve ilerleme kaydı: [CINETHOS_ANDROID_PROGRESS_TRACKER.md](../CINETHOS_ANDROID_PROGRESS_TRACKER.md).


**Belge türü:** Ana yol haritasına bağlı ayrıntılı uygulama planı  
**Depo:** `SiriusBrahim/Cinethos`  
**Dal:** `Android_final`  
**Önerilen dosya:** `docs/ANDROID_FINAL_DETAILED_ROADMAP.md`  
**Durum:** Detaylı plan — kullanıcı mimari/onay kapılarına tabidir  
**Ana plan:** [ANDROID_FINAL_ROADMAP.md](./ANDROID_FINAL_ROADMAP.md)  
**İlerleme kaynağı:** [CINETHOS_ANDROID_PROGRESS_TRACKER.md](../CINETHOS_ANDROID_PROGRESS_TRACKER.md)

> Bu belge ana yol haritasının yerine geçmez ve ikinci bir bağımsız plan oluşturmaz. Ana yol haritası yönü, kapsamı ve üst düzey aşamaları belirler; bu belge bu aşamaları iş paketlerine, bağımlılıklara, teknik çıktılara ve kabul kapılarına açar. İlerleme durumu yalnızca `Android_final` dalındaki gerçek kaynak, commit ve test kanıtlarıyla takip edilir.

---

## 1. Planlama ilkeleri ve bağlayıcı kararlar

### 1.1 Tek ana roadmap, bağlı teknik ekler

Doküman hiyerarşisi:

1. **Ana yol haritası:** `docs/ANDROID_FINAL_ROADMAP.md` — ürün yönü, üst düzey aşamalar ve kullanıcı onay protokolü.
2. **Bu detaylı yol haritası:** `docs/ANDROID_FINAL_DETAILED_ROADMAP.md` — iş paketleri, bağımlılıklar, teslimatlar ve kabul kriterleri.
3. **Teknik ekler:** Veri mimarisi, uygulama blueprint'i, Supabase senkronizasyonu, tasarım sistemi ve benzeri konular kendi belgelerinde ayrıntılı tutulur.
4. **İlerleme panosu:** `CINETHOS_ANDROID_PROGRESS_TRACKER.md` — yalnızca doğrulanmış ilerleme ve kanıtlar.

Sekiz planlama belgesi tek bir dev dosyada birleştirilmeyecektir. Ayrıntılı parity belgesinin kapsamı bu plana özellik/işlev envanteri olarak kaynaklık eder; 196 KB'lık belgeyi kopyalayarak veya tüm içeriğini ana plana gömerek bakım maliyeti artırılmaz.

### 1.2 Eski native kodu ve mimari kararları otomatik devralmama

`ANDROID_NATIVE` dalındaki 13 fazlı parity planı, ekran ve özellik kapsamını bulmak için önemli bir referanstır. Ancak bu dalın kodu, veri modeli, profil yaklaşımı, servis katmanı veya mimari kararları otomatik olarak `Android_final` hedefine taşınmayacaktır.

Her referans öğesi şu sınıflardan biriyle değerlendirilir:

- **Kapsam referansı:** Ürün özelliği veya kullanıcı akışı hedefte gerekli mi?
- **Mantık referansı:** Algoritma/iş kuralı korunabilir mi; Kotlin hedefinde yeniden test edilmeli mi?
- **Teknik fikir:** Tasarım ilkesi yararlı mı; yeni mimariye uyarlanmalı mı?
- **Taşınmayacak:** Eski profil modeli, hibrit runtime, WebView/Capacitor, React/HTML UI veya güncel kararlarla çelişen uygulama.

Hiçbir dosya, yalnızca native dalda bulunduğu için hazır ve güvenilir kabul edilmez. Her aktarım veya yeniden kullanım ayrı inceleme, dosya bazlı karar, test ve kullanıcı onayı gerektirir.

### 1.3 Test ve bakım planlarının ayrı tutulması

Test, CI, güvenlik ve bakım bu yol haritasında **kalite kapıları** olarak tanımlanır; ayrıntılı prosedürleri ana yol haritasına gömülmez.

- Web uygulamasına ait Node.js, npm, React, Vite veya Capacitor komutları Android test prosedürü olarak kullanılmayacaktır.
- Android doğrulaması Kotlin, Gradle, Android Gradle Plugin, Compose, Room, emulator ve gerçek cihaz testlerine dayanır.
- Eski bakım otomasyonu planı doğrudan taşınmayacaktır. Risk sınıflandırması ve insan onayı ilkeleri Android araç zincirine uyarlanacaktır.
- Ayrı ek belgeler oluşturulması planlanır:
  - `docs/ANDROID_FINAL_TEST_STRATEGY.md`
  - `docs/ANDROID_FINAL_MAINTENANCE_POLICY.md`
  - Gerekirse `docs/ANDROID_FINAL_SECURITY_CHECKLIST.md`
- Bu ekler oluşturulana kadar bu belgedeki kalite kapıları asgari gereklilik sayılır; ayrıntılı komutlar mevcut workflow ve gerçek Gradle task'ları doğrulanmadan kesinleştirilmez.

### 1.4 Mimari ve ürün kararları

Aşağıdaki kararlar mevcut `Android_final` belgelerinde kayıtlı kullanıcı kararlarıdır; yeni kanıt veya kullanıcı kararıyla değiştirilmedikçe planın sınırlarını oluşturur:

- Native Android UI ve runtime: **Kotlin + Jetpack Compose + Material 3**.
- HTML/React UI, WebView, Capacitor ve hibrit runtime kullanılmaz.
- Kullanıcı için tek yerel profil; hesap başına tek bulut profil.
- Local-first veri erişimi; Room yerel kaynak, Supabase bulut eşitleme katmanı.
- Offline kullanım, veri bütünlüğü, yedekleme ve kurtarma temel gereksinimlerdir.
- Supabase Free plan geliştirme başlangıç noktasıdır; kota ve operasyonel sınırlar ölçülmelidir.
- TMDB entegrasyonu katalog sağlayıcısıdır; API anahtarı APK içine gömülmez.
- Başlangıçta tek Android uygulama modülü; gerçek ihtiyaç kanıtlanmadan çok modüllü mimariye bölünmez.
- Feature-first organizasyon ve Clean Architecture sınırları; UI → ViewModel → use case/domain → repository → data source yönü.
- Coroutines/Flow, Room, DataStore ve WorkManager uygun sorumluluklarda kullanılır.
- Kullanıcı onayı olmadan aşama atlanmaz, korunan dal değiştirilmez veya PR birleştirilmez.

**Tek profil invariant'ı:** Kullanıcıya aynı anda birden fazla yerel profil seçimi sunulmaz. Eski çok profilli yedekleri otomatik birleştirme/dönüştürme bu planın kapsamı değildir. Bu invariant yalnız UI'da değil, domain/repository ve kalıcılık katmanında da uygulanıp test edilmelidir.

---

## 2. Belge ve teknik ek haritası

| Belge | Sorumluluk | Bu roadmap ile ilişkisi |
|---|---|---|
| [ANDROID_FINAL_ROADMAP.md](./ANDROID_FINAL_ROADMAP.md) | Tek ana yol haritası; üst düzey yön ve aşamalar | Üst otorite |
| [ANDROID_FINAL_APPLICATION_BLUEPRINT.md](./ANDROID_FINAL_APPLICATION_BLUEPRINT.md) | Ekranlar, kullanıcı akışları, bilgi mimarisi ve dosya sorumlulukları | Ürün/uygulama eki |
| [ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md](./ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md) | Native veri modeli, Room, Gradle/build incelemesi | Veri ve platform eki |
| [ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md](./ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md) | Supabase şema geçişi, CAS, outbox, sync ve build kapıları | Bulut/veri eşitleme eki |
| [CINETHOS_ANDROID_PROGRESS_TRACKER.md](../CINETHOS_ANDROID_PROGRESS_TRACKER.md) | Gerçek dal durumu, commit, test ve CI kanıtları | İlerleme panosu |
| [uygulama ağacı.txt](../uygulama%20a%C4%9Fac%C4%B1.txt) | Hedef dosya/katman organizasyonu | Hedef mimari referansı; gerçek kaynak ağacı değildir |

### Kaynakların öncelik sırası

Çelişki durumunda:
1. Kullanıcının en son açık kararı,
2. `Android_final` dalındaki onaylı mimari/teknik karar kayıtları,
3. Bu detaylı roadmap ve ana roadmap,
4. `Android_final` içindeki güncel uygulama kodu ve test kanıtı (mevcut davranışı belirlemek için),
5. Diğer dallardaki tarihsel referans belgeleri.

Bir plan belgesindeki tamamlandı kutusu, gerçek kod veya test kanıtının yerine geçmez. İlerleme durumunda tracker'ın kanıt ilkeleri uygulanır.

---

## 3. Faz yapısı ve genel geçiş modeli

Aşamalar ardışık kapılardır. Bazı hazırlık işleri paralel yürütülebilir; ancak bir fazın kritik bağımlılıkları tamamlanmadan sonraki fazın kullanıcıya dönük özelliği tamamlandı sayılmaz.

| Faz | Başlık | Ana çıktı | Kritik bağımlılık |
|---|---|---|---|
| 0 | Envanter, karar ve kapsam sabitleme | Onaylı karar kayıtları ve referans sınıflandırması | Salt okunur inceleme |
| 1 | Native uygulama temeli | Kotlin/Compose uygulama kabuğu ve Android CI | Faz 0 onayı |
| 2 | Local-first veri çekirdeği | Tek profil, Room, yedekleme ve veri güvenliği | Faz 1 |
| 3 | Ana Sayfa dikey dilimi | Gerçek veriyle çalışan ilk uçtan uca akış | Faz 2'nin gerekli alt kümesi |
| 4 | Katalog, TMDB ve arama | Film/dizi keşif ve arama altyapısı | Faz 1–2 |
| 5 | Detay ve kişisel kütüphane | İçerik detayları ve izleme akışları | Faz 2 ve 4 |
| 6 | Öneri V3 ve Zevkim | Açıklanabilir kişiselleştirme | Faz 2, 4 ve 5'ten güvenilir sinyal |
| 7 | İleri keşif | Oyuncu/ilişki keşfi, seriler ve evrenler | Faz 4–6 |
| 8 | Profil, istatistik ve İşlem Merkezi | Profil, Wrapped, yedekleme/işlem görünümü | Faz 2–7 |
| 9 | Supabase bulut ve senkronizasyon | Güvenli hesap, sync ve kurtarma | Faz 2 veri sözleşmesi |
| 10 | Sertleştirme ve yayın | Performans, erişilebilirlik, güvenlik ve release kabulü | Önceki kritik fazlar |

Supabase tasarımı Faz 0–2'de belgelenebilir; gerçek entegrasyon, migration ve staging doğrulaması uygun faz kapılarında yapılır. Bulut entegrasyonu, local-first akışın çalışmasını engelleyen bir ön koşul hâline getirilmez.

---

## 4. Faz 0 — Envanter, kararlar ve kapsam sabitleme

**Amaç:** Hangi davranışın hedefleneceğini, hangi kaynağın yalnız referans olduğunu ve hangi teknik kararların kullanıcı onayına ihtiyaç duyduğunu kesinleştirmek.

### İş paketleri

- F0.1 — `Android_final` HEAD, kaynak ağacı, Gradle yapılandırması, CI ve mevcut ekranların salt okunur envanteri.
- F0.2 — Ana roadmap, blueprint, teknik ekler ve ilerleme panosu arasındaki çelişkilerin kaydı.
- F0.3 — Eski 13 fazlı parity dokümanından özellik/ekran envanterinin çıkarılması; mimari kararlarının ayrı değerlendirilmesi.
- F0.4 — Kullanıcı akışlarının ve ekranların kapsam/öncelik haritası.
- F0.5 — Tek profil, Room local-first, Supabase, TMDB, backup/restore ve güvenlik kararlarının ADR biçiminde kaydı.
- F0.6 — Eski native koddan yeniden kullanılabilecek mantık/fixture/testlerin dosya bazında sınıflandırılması.
- F0.7 — Release kimliği, applicationId, signing ve upgrade belirsizliklerinin risk kaydına alınması.

### Teslimatlar

- Onaylanmış mimari karar kaydı (ADR).
- Güncel ekran/özellik matrisi.
- Referans dal ve dosya karar tablosu.
- Risk ve açık karar listesi.
- Faz 1 için dosya bazlı uygulama kapsamı.

### Kabul kapısı

- [ ] Kaynak dallar ve dokümanlar salt okunur incelenmiş.
- [ ] Eski native mimarinin otomatik devralınmayacağı açıkça kayıtlı.
- [ ] Tek profil ve local-first veri sözleşmesi karara bağlanmış.
- [ ] Uygulama kimliği/signing/upgrade belirsizlikleri görünür risk olarak kayıtlı.
- [ ] Kullanıcı mimari taslağı onaylamış.

**Not:** Faz 0 onayı kodlama izni değildir. Faz 1 kod değişiklikleri için ayrıca açık onay gerekir.

---

## 5. Faz 1 — Native Android uygulama temeli

**Amaç:** Android_final dalında sürdürülebilir, tamamen native, test edilebilir ve tekrarlanabilir biçimde derlenebilen uygulama temeli kurmak.

### İş paketleri

- F1.1 — Capacitor/WebView/React bağımlılıklarının hedef native mimariye etkisini belirle; kaldırma/değiştirme işlemini yalnızca onaylı dosya planıyla yap.
- F1.2 — Kotlin, AGP, Gradle Wrapper, JDK, compileSdk, minSdk ve targetSdk sürümlerini uyumlu ve sabit bir matris hâline getir.
- F1.3 — Compose, Material 3, Navigation Compose ve tema sistemini kur.
- F1.4 — Tek modüllü, feature-first kaynak organizasyonunu oluştur; gereksiz soyutlama ve erken modülerleştirmeden kaçın.
- F1.5 — Uygulama başlangıcı, lifecycle, navigation state ve sistem inset davranışını kur.
- F1.6 — DI yaklaşımını seç ve yalnız gerçek bağımlılık grafiği gerektiriyorsa uygula.
- F1.7 — Structured logging, hata modeli ve kullanıcıya gösterilen hata durumlarını standartlaştır.
- F1.8 — Android_final branch filtresi olan least-privilege CI workflow'u oluştur.
- F1.9 — Debug APK clean build, lint ve temel Compose smoke doğrulamasını kur.

### Teslimatlar

- Native Android uygulama kabuğu.
- Sürüm sabitleme ve build yapılandırması.
- Navigasyon/tema iskeleti.
- Android'e özgü CI ve test başlangıcı.

### Kabul kapısı

- [ ] Temiz checkout'tan Gradle build tekrarlanabilir.
- [ ] Workflow Android_final push/PR kapsamını doğru yakalar.
- [ ] UI runtime içinde WebView/Capacitor/React bağımlılığı kalmamış.
- [ ] Başlangıç ve temel gezinme Compose testleriyle doğrulanmış.
- [ ] Build/test/lint sonuçları commit SHA ile kaydedilmiş.

---

## 6. Faz 2 — Local-first veri çekirdeği ve tek profil

**Amaç:** Ekranlardan bağımsız, güvenilir yerel veri sözleşmesi ve kalıcılık katmanı oluşturmak.

### İş paketleri

- F2.1 — Domain modelleri: film, dizi, sezon/bölüm ilerlemesi, kullanıcı listesi, izleme durumu, kişisel puan, favori oyuncu, olumsuz sinyaller ve profil tercihleri.
- F2.2 — Tek profil invariant'ını domain ve repository seviyesinde uygula.
- F2.3 — Room entity, DAO, database, index ve transaction sınırlarını tasarla.
- F2.4 — Migration stratejisi kur; destructive migration yasak. Migration testleri her şema sürümü için tutulur.
- F2.5 — DataStore'u küçük ayarlar/tercihler için kullan; ilişkisel kütüphane verisini DataStore'a taşımama.
- F2.6 — JSON export/import sözleşmesi, schema versioning, checksum/validation ve atomik geri yükleme tasarla.
- F2.7 — Import sırasında geçici staging/transaction ve hata durumunda rollback davranışını uygula.
- F2.8 — Silme/tombstone, updatedAt/revision ve veri sahipliği semantiğini belirle.
- F2.9 — Repository sözleşmelerini offline-first olacak şekilde tanımla; UI doğrudan remote API'ye bağlanmaz.
- F2.10 — Eski formatlardan yalnız desteklenen tek profilli veriyi içe aktarma sınırlarını belirle. Çok profilli otomatik birleştirme/dönüştürme yapılmaz.

### Kabul kapısı

- [ ] Tek profil invariant'ı UI dışı katmanlarda da test edilmiş.
- [ ] Uygulama yeniden başlatıldığında yerel kütüphane ve tercihler korunuyor.
- [ ] Migration testleri eski ve yeni şemalar arasında veri kaybı olmadığını kanıtlıyor.
- [ ] Bozuk/eksik JSON yedeği güvenli biçimde reddediliyor.
- [ ] Başarısız import mevcut veriyi yarım bırakmıyor.
- [ ] Offline CRUD akışları Room üzerinden çalışıyor.

---

## 7. Faz 3 — Ana Sayfa dikey dilimi

**Amaç:** Uygulamanın ilk gerçek, uçtan uca çalışan ekranını tamamlamak. İlk teslimatta boş/işlevsiz sekmeler veya tamamlanmamış ekranlara yönlendirme bulunmamalı.

### İş paketleri

- F3.1 — Ana Sayfa ekran kapsamı ve UI state sözleşmesi.
- F3.2 — ViewModel, domain/use case ve repository akışı.
- F3.3 — Gerçek Room verisi ve başlangıç/boş durum davranışı.
- F3.4 — Yükleniyor, boş, hata, offline ve retry durumları.
- F3.5 — Kullanıcı işlemlerinin kalıcı veri yazması.
- F3.6 — Yeniden başlatma ve bağlantı kesilmesi senaryoları.
- F3.7 — Compose UI ve ViewModel testleri.

### Kabul kapısı

- [ ] Ana Sayfa preview/sample verisine zorunlu bağımlı değil.
- [ ] Ekran state'leri deterministik ve test edilebilir.
- [ ] Kullanıcı işlemleri Room'a yazılıyor ve yeniden başlatma sonrası korunuyor.
- [ ] Offline durumda ekran çökmüyor ve doğru durumu gösteriyor.
- [ ] Ana Sayfa dikey dilimi kullanıcı tarafından kabul edilmiş.

---

## 8. Faz 4 — Katalog, TMDB ve arama

**Amaç:** Film ve dizi keşfini güvenilir harici katalog verisiyle sağlamak.

### İş paketleri

- F4.1 — TMDB API sözleşmeleri, DTO ve domain mapper'ları.
- F4.2 — API erişiminde güvenli anahtar yönetimi; anahtar APK içine gömülmez. Uygun proxy/secret yaklaşımı ayrıca onaylanır.
- F4.3 — Film ve TV arama, popüler/keşif katalogları, sayfalama ve filtreler.
- F4.4 — Poster ve kişi görselleri için cache politikası.
- F4.5 — Rate limit, timeout, retry/backoff ve bozuk/eksik yanıt yönetimi.
- F4.6 — Yerel katalog cache ile remote katalog verisinin ayrılması.
- F4.7 — Arama geçmişi/filtre state'inin ürün kararına göre kalıcılığı.
- F4.8 — API contract ve mapper fixture testleri.

### Kabul kapısı

- [ ] Film ve dizi sonuçları tür olarak doğru ayrılıyor.
- [ ] Sayfalama tekrar kayıt üretmiyor.
- [ ] Ağ hatası ve rate limit kullanıcı verisini etkilemiyor.
- [ ] Katalog verisi kullanıcı kütüphanesini yanlışlıkla değiştirmiyor.
- [ ] API secret APK içinden çıkarılamıyor.

---

## 9. Faz 5 — İçerik detayı ve kişisel kütüphane

**Amaç:** Kullanıcının bir içeriği keşfetme, listesine ekleme ve izleme durumunu yönetme akışlarını tamamlamak.

### İş paketleri

- F5.1 — Film/dizi detay ekranı; özet, tür, yıl, oyuncular, ekip ve görseller.
- F5.2 — İzledim, İzleyeceğim, İzliyorum, İlgilenmiyorum durumları.
- F5.3 — Durum değişikliklerinde tekil ve tutarlı domain kuralları.
- F5.4 — Kişisel puan verme, puanı temizleme ve tarihçe semantiği.
- F5.5 — Dizi sezon/bölüm ilerlemesi; sırasız bölüm işaretleme ve timestamp davranışları.
- F5.6 — Favori oyuncu, gizleme ve ilgilenmiyorum sinyalleri.
- F5.7 — Liste filtreleme, sıralama ve yinelenen kayıtların önlenmesi.
- F5.8 — Tüm yazma işlemleri için repository/Room transaction testleri.

### Kabul kapısı

- [ ] Aynı içerik için çakışan durumlar belirlenmiş kurala göre çözülüyor.
- [ ] Durum/puan/bölüm ilerlemesi uygulama yeniden başlatıldığında korunuyor.
- [ ] Puan temizleme ve olumsuz sinyaller doğru saklanıyor.
- [ ] Film ve dizi listeleri birbirine karışmıyor.
- [ ] Hata veya hızlı tekrarlı kullanıcı işlemi veri tutarsızlığı oluşturmuyor.

---

## 10. Faz 6 — Öneri V3 ve Zevkim

**Amaç:** Kullanıcının izleme ve etkileşim geçmişinden açıklanabilir, test edilebilir kişiselleştirme üretmek.

### İş paketleri

- F6.1 — Girdi sinyalleri ve ağırlıklandırma sözleşmesi.
- F6.2 — Pozitif ve negatif sinyallerin ayrıştırılması.
- F6.3 — Oyuncu tekrarları ve birlikte görülen oyuncuların etkisi.
- F6.4 — Yönetmen/yaratıcı etkisinin tanımlı ağırlığı.
- F6.5 — Yapım şirketi bileşeninin kaldırılması ve ağırlıkların yeniden dağıtılması.
- F6.6 — Platform uygunluğunu öneri puanından hariç tutma; uyumluluk verisi saklanıyorsa yalnız bilgi amaçlı kullanma.
- F6.7 — Film ve TV kapsamını açıkça kontrol etme; film-only sonuçlarda dizi sızıntısını engelleme.
- F6.8 — Aday havuzu, çeşitlilik, tekrar önleme ve yeterli sonuç üretilemediğinde açıklama/fallback.
- F6.9 — Her skorun hangi kullanıcı kayıtlarından etkilendiğini açıklama.
- F6.10 — Sabit fixture veri kümeleriyle sıralama/parity testleri.

### Kabul kapısı

- [ ] Film-only modunda dizi sonucu dönmüyor.
- [ ] Olumsuz sinyaller ve gizleme tercihleri doğru uygulanıyor.
- [ ] Tekrarlar ve aday çeşitliliği test edilmiş.
- [ ] Skor açıklaması hangi kayıtların etkili olduğunu gösterebiliyor.
- [ ] Profil/öneri hesaplaması backup ve restore sonrası tutarlı.

---

## 11. Faz 7 — İleri keşif ve ilişki grafiği

**Amaç:** Katalog ve kullanıcı zevki arasında daha derin keşif yolları sağlamak.

### İş paketleri

- F7.1 — Oyuncu/yaratıcı detay ve filmografi bağlantıları.
- F7.2 — İçerikler arası oyuncu, yönetmen, tema ve tür ilişkileri.
- F7.3 — Relationship Explorer grafiği için düğüm/kenar veri modeli.
- F7.4 — Büyük grafikte performans, sınırlandırma ve kademeli yükleme.
- F7.5 — Seriler, franchise ve evren bağlantıları.
- F7.6 — İlişki verisinin kaynağı ve güven düzeyinin gösterilmesi.

### Kabul kapısı

- [ ] Grafikte yanlış/boş bağlantılar kontrollü biçimde ele alınıyor.
- [ ] Büyük veri kümesi ekran performansını bozmaz.
- [ ] Kullanıcı bir ilişkiden ilgili içeriğe geçebilir.
- [ ] Kaynağı belirsiz çıkarımlar kesin bilgi gibi gösterilmez.

---

## 12. Faz 8 — Profil, istatistik, Wrapped ve İşlem Merkezi

**Amaç:** Kullanıcıya kendi izleme davranışını ve uygulama veri durumunu anlaşılır biçimde sunmak.

### İş paketleri

- F8.1 — Profil özeti, ilk 10 liste ve temel istatistikler.
- F8.2 — İzleme süresi, tür dağılımı, en çok izlenen oyuncular ve dönemsel eğilimler.
- F8.3 — Wrapped benzeri dönemsel özetler; hesaplama metodolojisini belgelemek.
- F8.4 — İstatistiklerin hangi kayıtları içerdiğini açıklamak.
- F8.5 — İşlem Merkezi: yedekleme, geri yükleme, senkronizasyon ve hata durumları.
- F8.6 — Dışa aktarma, veri silme ve hesap kapatma akışları.
- F8.7 — Uzun süren işlemlerde progress, iptal ve yeniden deneme.

### Kabul kapısı

- [ ] İstatistikler aynı veri kümesinden deterministik olarak hesaplanıyor.
- [ ] Eksik katalog metadata'sı kullanıcı istatistiklerini yanlış şişirmiyor.
- [ ] Backup/restore kullanıcıya işlem sonucu ve hata nedenini gösteriyor.
- [ ] Veri silme ve hesap kapatma işlemleri açık onay ve güvenli doğrulama içeriyor.

---

## 13. Faz 9 — Supabase bulut, kimlik ve senkronizasyon

**Amaç:** Yerel veriyi kaybetmeden tek profili güvenli biçimde buluta bağlamak ve cihaz/hesap senkronizasyonunu yönetmek.

### İş paketleri

- F9.1 — Supabase Auth oturum yönetimi; token saklama için Android Keystore destekli güvenli çözüm.
- F9.2 — Tek yerel profilin tek hesaba bağlanması; desteklenmeyen çoklu profil durumunu fail-closed reddetme.
- F9.3 — RLS ile kullanıcılar arası veri izolasyonu.
- F9.4 — Kullanıcı kapsamlı composite key ve mantıksal kayıt kimlikleri.
- F9.5 — Revision/CAS ile eşzamanlı yazma çakışmalarını önleme.
- F9.6 — Outbox tabanlı güvenilir gönderim; idempotency ve retry/backoff.
- F9.7 — Cursor/high-water mark tabanlı artımlı pull; kesinti sonrası güvenli devam.
- F9.8 — Tombstone/silme ve conflict resolution.
- F9.9 — Logout, token süresi dolması, hesap silme ve ağ kesintisi senaryoları.
- F9.10 — Kota, egress, rate limit ve Supabase Free sınırlarının ölçülmesi.
- F9.11 — Staging migration, RLS, pgTAP ve entegrasyon testleri.

### Güvenlik koşulları

- Service-role key istemciye veya APK'ya konmaz.
- RLS tüm kullanıcı verisi tablolarında etkin ve test edilmiş olmalıdır.
- Kullanıcı verisi sahipliği yalnız istemci tarafından beyan edilen user_id'ye güvenemez.
- CAS/revision doğrulaması olmadan blind upsert ile kullanıcı verisi üzerine yazılmaz.
- Logout, ağ kesintisi veya cloud hata durumunda yerel veri otomatik silinmez.
- Bulut eşitleme başarısızlığı yerel uygulamanın temel kullanımını engellemez.

### Kabul kapısı

- [ ] Cross-account erişim testleri başarısız erişimi kanıtlıyor.
- [ ] Eşzamanlı yazma revision çakışması veri kaybı oluşturmuyor.
- [ ] Kesintili pull/push tekrarlandığında kayıt kaybı veya çoğalma olmuyor.
- [ ] Logout yerel veriyi koruyor.
- [ ] Staging migration/rollback ve RLS testleri başarılı.
- [ ] Kota/egress varsayımları ölçülmüş ve kayıtlı.

---

## 14. Faz 10 — Tasarım, kalite, güvenlik ve yayın

**Amaç:** Ürünü farklı cihazlarda güvenilir, erişilebilir, performanslı ve dağıtıma hazır hâle getirmek.

### İş paketleri

- F10.1 — Premium sinematik tasarım sistemi ve ekranlar arası tutarlılık.
- F10.2 — Küçük/büyük ekran, font scale, sistem inset, yatay yön ve karanlık tema kontrolleri.
- F10.3 — TalkBack semantics, kontrast, klavye/focus ve dokunma hedefleri.
- F10.4 — Compose recomposition, list virtualization, image cache ve startup performansı.
- F10.5 — Room query/index, transaction süresi ve bellek kullanımı ölçümleri.
- F10.6 — Ağ/pil/background work davranışı.
- F10.7 — Güvenlik, gizlilik, veri dışa aktarma/silme ve lisans kontrolleri.
- F10.8 — Release signing, versionCode/versionName ve uygulama yükseltme politikası.
- F10.9 — Gerçek Android cihazda temiz kurulum, yeniden başlatma, offline, backup/restore ve upgrade kabulü.
- F10.10 — Release APK/AAB ve son CI kanıt paketi.

### Kabul kapısı

- [ ] Kritik akışlar otomatik test ve gerçek cihazda doğrulanmış.
- [ ] Veri kaybı, upgrade ve backup/restore senaryoları kabul edilmiş.
- [ ] Güvenlik ve gizlilik kontrol listesi kapatılmış.
- [ ] Release imza/kimlik sürekliliği doğrulanmış veya ayrı applicationId/temiz kurulum kararı kullanıcıya onaylatılmış.
- [ ] Release artifact ve commit/test kanıtları kayıtlı.

---

## 15. Android test ve kalite kapıları

Bu bölüm test kapsamını tanımlar; tam komut listesi ayrı Android test stratejisi ekinde tutulacaktır. Komutlar yalnız mevcut Gradle task'ları ve workflow ile doğrulandıktan sonra kesinleştirilir.

| Test katmanı | Amaç | Örnek kanıt |
|---|---|---|
| Kotlin unit tests | Domain/use case/mapper kuralları | JUnit test raporu |
| Repository tests | Cache ve data source davranışı | Fake source ve contract testleri |
| Room tests | DAO, transaction ve constraint | Instrumented/Robolectric test |
| Migration tests | Şema geçişinde veri korunumu | Eski DB fixture → yeni DB doğrulaması |
| Backup/restore tests | JSON doğrulama, atomik import ve rollback | Round-trip ve bozuk dosya testleri |
| Compose UI tests | State, navigation ve etkileşim | Compose test raporu |
| Instrumentation tests | Android runtime ve platform entegrasyonu | Emulator/device test raporu |
| API contract tests | TMDB/Supabase DTO ve hata davranışı | Sabit fixture ve staging testleri |
| Sync/concurrency tests | CAS, idempotency, outbox, cursor | Tekrarlı ve eşzamanlı işlem testleri |
| Security tests | RLS, secret, auth ve veri izolasyonu | Negatif erişim ve secret scan raporu |
| Performance tests | Startup, scrolling, DB ve bellek | Ölçüm raporu |
| Device acceptance | Gerçek cihaz ve lifecycle | Cihaz/API seviyesi + sonuç |

**Kanıt ilkeleri**

- Build başarısı test başarısı değildir.
- Preview/mock verisi canlı servis entegrasyonu değildir.
- Test edilmemiş iş “tamamlandı” olarak işaretlenmez.
- Her test sonucu commit SHA, workflow run ve gerçek komutla ilişkilendirilir.
- Başarısız test geçmişi silinmez; düzeltme sonrası başarılı run önceki başarısızlığı gizlemez.
- Emulator testi gerçek cihaz testinin yerine geçmez; gerçek cihaz testi de otomatik testlerin yerine geçmez.

---

## 16. Bakım, otomasyon ve değişiklik risk politikası

Ayrıntılı bakım prosedürü ayrı `ANDROID_FINAL_MAINTENANCE_POLICY.md` belgesinde tutulacaktır. Bu roadmap için bağlayıcı risk modeli:

| Seviye | Örnek | İzin |
|---|---|---|
| R0 — Mekanik ve geri alınabilir | Formatlama, rapor üretimi, salt okunur envanter | Önceden tanımlı otomasyon; diff raporu zorunlu |
| R1 — Davranışı etkileyebilir | Bağımlılık güncelleme, refactor, test düzeltme, migration taslağı | Ayrı branch/PR, test ve insan incelemesi |
| R2 — Yüksek risk | Veri silme/dönüştürme, production migration, signing, auth/RLS, release, korunan dal değişimi | Açık kullanıcı onayı ve geri dönüş planı |

- Otomasyon hiçbir zaman veri kaybı riski taşıyan migration'ı kendiliğinden production'a uygulamaz.
- CI token/secret izinleri minimum kapsamda tutulur.
- Korunan dallara doğrudan yazma ve PR merge için kullanıcı onayı gerekir.
- Büyük refactor yerine küçük, test edilebilir değişiklikler tercih edilir.
- Her değişiklik için etkilenen dosyalar, veri etkisi, testler, risk ve rollback açıklanır.

---

## 17. Aşama kabulü ve ilerleme durumları

Her iş paketi şu durumlardan biriyle izlenir:

- **PLANLANDI:** Kapsam tanımlı; uygulama başlamadı.
- **DEVAM EDİYOR:** Kod/iş var; kabul ölçütleri tamamlanmadı.
- **KOD TAMAM / TEST BEKLİYOR:** Uygulama var; gerekli doğrulama eksik.
- **KOD TAMAM / CİHAZ BEKLİYOR:** Otomatik doğrulama başarılı; gerçek cihaz kabulü bekliyor.
- **TAMAMLANDI:** İlgili kabul kriterleri kanıtlarla karşılandı.
- **ENGELLİ:** Somut teknik/erişim/karar engeli mevcut.
- **KAPSAM DIŞI:** Kullanıcı kararıyla bu sürümden çıkarıldı.

Bir faz ancak:
1. kapsamı tamamlandığında,
2. zorunlu testleri geçtiğinde,
3. veri/güvenlik etkileri doğrulandığında,
4. tracker'a kanıtları işlendiğinde,
5. kullanıcı kabulü gereken noktada onay verdiğinde
kapatılır.

---

## 18. Güncel başlangıç durumu ve sonraki adım

Bu belge oluşturulurken referans alınan `Android_final` ilerleme panosu 2026-12-29 tarihli doğrulamaya göre:
- Android_final dalında Kotlin/Compose kaynak kodu ve Android Home APK workflow'u bulunmaktadır.
- En az bir başarılı debug APK workflow run'ı raporlanmıştır.
- Room, Supabase Auth/sync, TMDB ve test kaynaklarının tamamlanmış entegrasyonları tracker'da henüz doğrulanmamıştır.
- Fiziksel cihaz, release imzası ve upgrade kabulü doğrulanmış sayılmaz.
- Ana roadmap'in bazı tarihsel ifadeleri gerçek dal durumuyla uyuşmayabilir; bu belge ana roadmap'i sessizce değiştirmez. Bu tutarsızlık ana roadmap için ayrı, kontrollü bir doküman güncellemesi gerektirir.

**Başlangıç sırası**
1. Bu detaylı planı ve mevcut teknik ekleri kullanıcı onayına sun.
2. Ana roadmap ile tracker arasındaki durum/terminoloji farklarını ayrı bir doküman tutarlılığı işi olarak ele al.
3. Faz 0 karar kaydını güncel Android_final kaynaklarıyla doğrula.
4. Kullanıcı Faz 1 kapsamını ayrıca onayladıktan sonra kod değişikliğine başla.
5. Her fazı tracker'da gerçek commit/test/CI kanıtıyla güncelle.

**Değişiklik sınırı:** Bu belge tek başına kodlama, eski native dosyaları taşıma, Supabase migration çalıştırma, release üretme, PR merge etme veya başka dalları değiştirme izni vermez.

---

## 19. Değişiklik günlüğü

| Sürüm | Tarih | Değişiklik |
|---|---|---|
| 1.0 | 2026-12-29 | Tek ana roadmap + bağlı teknik ekler yaklaşımı; eski parity belgesini özellik kapsamı referansı olarak sınırlandırma; eski native mimariyi otomatik devralmama; Android'e özgü test/CI ve ayrı bakım politikası; güncel Android_final kanıt durumuna göre faz ve kabul kapıları. |


## 2026-12-31 uygulama doğrulama eki — responsive UI

Bu ek, Faz 10 kalite başlıklarının bir kısmındaki gerçek Android_final uygulama/CI kanıtını kaydeder; Faz 10'ı veya genel UI kabulünü kapatmaz.

| İş | Uygulama | Kanıt | Durum |
|---|---|---|---|
| Sidebar scroll | Marka başlığı ve profil kartı sabit; menü öğeleri dikey kaydırılabilir | [CI #377 / 52761398881](https://github.com/SiriusBrahim/Cinethos/actions/runs/52761398881) | Otomatik testlerle doğrulandı |
| Responsive drawer width | Kompakt ekran genişliğini aşmayan hesaplama; tablet breakpoint'leri | [CI #379 / 52763986021](https://github.com/SiriusBrahim/Cinethos/actions/runs/52763986021) | Unit + Compose UI başarılı |
| Library filter row | 520dp altında count üst satırda, filtreler yatay kaydırılabilir; 48dp min yükseklik | [CI #382 / 52777940379](https://github.com/SiriusBrahim/Cinethos/actions/runs/52777940379) | Unit + Compose UI başarılı |

#382'de JVM unit testleri ve emulator Compose UI testleri `success`; Native Home APK işi `skipped` (manuel tetikleme) durumundadır. Testte Activity'nin zaten kurduğu içeriğe ikinci kez `setContent` uygulanmaması için bağımsız `createComposeRule()` kullanılmıştır. Uzun tür etiketi ve 320dp test genişliği ile yatay kaydırma senaryosu hedeflenmiştir.

**Açık kabul kapıları:** tüm ekranlarda dar/standart/landscape/büyük font kombinasyonları; 48×48dp hedeflerin kapsamlı denetimi; TalkBack/semantics; gerçek cihaz/OEM davranışı; reduced-motion ve tema matrisi. Sıradaki UI paketi dokunma hedefleri ve tipografi olacaktır. Bu planlı sıra, açık mimari risklerin ayrıca izlenmesi gereğini ortadan kaldırmaz.


## 2026-12-31 — Verification addendum: touch targets and typography

| Item | Change / acceptance | Evidence | Status |
|---|---|---|---|
| Sidebar touch target | Navigation row minimum interactive bounds 48dp | [CI #396 / 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132) | JVM + Compose UI passed |
| Home touch targets | Section action, hero details, genre chips and clear action minimum 48dp | [CI #396 / 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132) | JVM + Compose UI passed |
| Library touch targets | Taste explore, status and filter controls minimum 48dp | [CI #396 / 52855836132](https://github.com/SiriusBrahim/Cinethos/actions/runs/52855836132) | JVM + Compose UI passed |
| Small typography | Home 7sp→10sp; Detail/Profile 9sp→11sp | Commit `e8321d4b58497d04556647a1196ac604a7c70bea` and its ancestors | CI passed |

The Home genre test explicitly scrolls the outer lazy list to the genre section before resolving the chip node, then retains the 48dp width/height assertions. The earlier failures (#392, #394, #395) are retained as history; the final correction passed in #396. JVM unit tests and emulator Compose UI tests succeeded; Native Home APK was skipped because it is manually dispatched.

Local Gradle execution was unavailable in the working environment. Pre-push source/diff/static checks were completed. This evidence does not close physical-device, TalkBack, full font-scale/orientation, reduced-motion, or theme validation. Next UI package: collapsed bottom-navigation discoverability.


## 2026-12-31 — Verification addendum: collapsed bottom navigation discoverability

| Item | Change / acceptance | Evidence | Status |
|---|---|---|---|
| Compact affordance | Selected icon plus expand chevron in a 76dp pill bounded by available width; height remains 56dp | [CI #397 / 52859983745](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745) | JVM + Compose UI passed |
| Compact semantics | Role.Button, expand onClickLabel, combined selected+expand content description, collapsed state description | [CI #397 / 52859983745](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745) | JVM + Compose UI passed |
| Expanded state | `primary-navigation-expanded` container exposes expanded state description; tab roles/selection unchanged | [CI #397 / 52859983745](https://github.com/SiriusBrahim/Cinethos/actions/runs/52859983745) | JVM + Compose UI passed |
| Selection retention | Selected destination survives collapse, expand and tab changes | `BottomBarCompactTest` in CI #397 | Compose UI passed |
| Reduced motion | Bottom bar visibility tween, pill index, tab bounce and tint/scale honor `rememberReducedMotion()` | `BottomBarMetricsTest` + source review in CI #397 | JVM passed |
| Narrow layout | 280dp host keeps expanded tabs and compact pill at least 48dp without overflow | `BottomBarCompactTest` in CI #397 | Compose UI passed |

Source commit: `92e60d9afd2ae9822fd89b346ad848a9eb2770b2`. JVM unit tests and emulator Compose UI tests succeeded; Native Home APK was skipped because it is manually dispatched. Pre-push local checks (`testDebugUnitTest` with 23 tests, `compileDebugAndroidTestKotlin`, `lintDebug`, `git diff --check`) passed; local emulator execution was not possible without KVM. Target inventory remains 162 entries and **9.10%** progress.

This evidence does not close physical-device, TalkBack, full font-scale/orientation, reduced-motion coverage outside the bottom bar, or theme validation. Next UI package: design system and component consistency.


## 2026-12-31 — Verification addendum: design system and component consistency

| Item | Change / acceptance | Evidence | Status |
|---|---|---|---|
| Bottom navigation tokens | Selected/unselected tab tints use `palette.accent`/`palette.textSecondary`; capsule and pill highlights are theme-aware in Light/Dark/OLED and all four accents | `BottomBarThemeColorTest` + [CI #398 / 52873048340](https://github.com/SiriusBrahim/Cinethos/actions/runs/52873048340) | JVM + Compose UI passed |
| About theme roles | `CinethosAboutTheme` chooses light/dark `ColorScheme` from active palette and maps `surfaceVariant`/`outline` | Source review + CI compile | Passed |
| Readable text floor | 48 `10.sp` declarations in 12 files raised to 11sp; tight line heights adjusted | Source scan + CI | Passed |
| Remaining touch targets | Explore, Taste, Settings, Operations, Home, About and Detail compact controls enforce at least 48×48dp | `TastePillTouchTargetTest` + CI emulator | Compose UI passed |
| Dialog consistency | Shared elevated container, title/content colors and 18sp SemiBold title across Detail/Library/Taste/About/Settings/Operations dialogs | Source review + CI compile | Passed |
| Reduced motion | `navigationTransitionDurations` gives 0ms slide/fade for auxiliary/universe routes; Settings inner transitions also 0ms | `NavigationTransitionTest` + CI | JVM passed |

Source commit: `6279c3cee7fdaa1109b3e05d3ab2867400d18bb6`. JVM unit tests (27 tests, 0 failures) and emulator Compose UI tests succeeded; Native Home APK was skipped because it is manually dispatched. Pre-push local checks (`testDebugUnitTest`, `compileDebugAndroidTestKotlin`, `lintDebug`, `git diff --check`) passed; local emulator execution was not possible without KVM. Target inventory remains 162 entries and **9.10%** progress.

Remaining open: shared typography scale and title hierarchy token adoption, card radius outliers, theme-independent match/placeholder colors, legacy preview palettes, continuous animation reduced-motion in Home/Detail/Taste, hardcoded accessibility strings, physical-device, TalkBack, full font-scale/orientation, and Light/Dark/OLED visual validation.


## 2026-12-31 — Verification addendum: design system, motion and accessibility package

| Item | Change / acceptance | Evidence | Status |
|---|---|---|---|
| Central tokens | `CinethosTypography` (min 11sp), `CinethosShapes`, 4dp `CinethosSpacing`; headline/body/label/caption and card/dialog radii use shared tokens | `CinethosDesignSystemTest` + CI compile/lint | JVM passed |
| Theme consistency | `onAccent` and five match colors for Light/Dark/OLED; OLED true-black background; `CinethosColors`/`DetailColors` removed; fallback/match/Settings/Profile colors palette-aware; Ops preview theme light/dark aware | `CinethosDesignSystemTest` + source scan | JVM passed |
| Reduced motion | Home/Detail infinite and state animations, Operations transitions/export expand, AppNavHost bottom-bar visibility and Taste feedback timing honor `rememberReducedMotion()`; existing BottomBar/navigation/About behavior preserved | Source review + `DesignSystemUiTest` reduced-motion case + CI emulator | Compose UI passed |
| Accessibility strings | `a11y_*` labels in default English and Turkish; parameter formats; fixed Turkish labels replaced across AppBars, Taste, Detail, Profile, Library, Search, About, Auxiliary, Operations, SeriesDetail, Explore, Home and BrandMark | `DesignSystemUiTest` + TR/EN parity test + `MainActivityNavigationTest` | JVM + Compose UI passed |
| Touch/large-font safety | Taste tier chips have 48dp targets and selected semantics; filter pills expose selected state; narrow 320dp + 2× font test for AboutTopBar | `DesignSystemUiTest` | Compose UI passed |
| Regression base | Existing 27 JVM tests preserved; new 5 JVM + 4 Compose UI tests; no assertions weakened | Local 32 JVM tests + [CI run 52878908269](https://github.com/SiriusBrahim/Cinethos/actions/runs/52878908269) | Passed |

Source commit: `ce4d5c8610fab92fd7de36f0260a1acd3b353610`. Local pre-push `assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug` succeeded: 32 JVM tests, 0 failures; lint passed; `git diff --check` clean. Local emulator execution was not possible without KVM; CI emulator job passed. Native Home APK skipped as expected. Target inventory remains 162 entries and **9.10%** progress (statuses unchanged); real tree is 130 records = 84 blobs + 46 folders, with 41 main / 7 unit-test / 5 androidTest Kotlin files.

Remaining open: physical-device, TalkBack, all-screen large-font, landscape and Light/Dark/OLED visual verification; target `Typography.kt`/`Shapes.kt`/`Dimensions.kt`/`Color.kt` file split; visual review of compact radius/glyph exceptions and deliberate artwork/poster/preview swatch colors; feature preview palette defaults and remaining local compact font sizes.


## 2027-01-01 — Verification addendum: post-audit integrated UI remediation

| Item | Change / acceptance | Evidence | Status |
|---|---|---|---|
| Responsive layouts | Shared `CinethosLayout.kt` with 6-width classes, content limits, landscape/fontScale; centered/adaptive/multi-column layouts across Home, Collections, Library, Profile, Taste, Explore, Search, SeriesDetail, Detail, Settings, About, Operations, Auxiliary | `ResponsiveUiMatrixTest` (6) + `CinethosLayoutTest` (2) + [CI Run 53194515983](https://github.com/SiriusBrahim/Cinethos/actions/runs/53194515983) | JVM + Compose UI passed |
| Typography tokens | Semantic aliases `ScreenTitle`, `SectionTitle`/`TitleMedium`, `CardTitle`, `Body`, `Secondary`, `Button`, `Overline`, brand `RankNumber`/`RatingValue`/`Monogram`; `CinethosMaterialTypography`; all screen-level `fontSize =` declarations removed | `CinethosDesignSystemTest` (7 JVM) + source scan | Passed |
| Radius/spacing roles | `LargeCard`, `Card`, `SmallCard`, `Dialog`, `Button`, `Chip`, `IconControl`, `Drawer`, `Sheet`; `Xxs`, `ScreenHorizontal`, `CardPadding`, `SectionGap`, `LargeSectionGap` on 4dp scale | `CinethosDesignSystemTest` | Passed |
| 48dp targets | Audit/source updates across screens; new PosterCard status target and collection chip assertions; existing topbar/taste/library tests preserved | `AccessibilityAndMotionUiTest` (6) + existing Compose UI tests + CI emulator | Compose UI passed |
| TalkBack/semantics | `Role`, selected, stateDescription, localized contentDescription; decorative icons null; expand state via localized stateDescription (no resolved `expanded` property in this Compose version) | Compose semantics tests + source scan | Automated semantics passed; physical TalkBack not run |
| Reduced Motion | Existing `rememberReducedMotion()` preserved; Home ambient, Detail ambient and aperture infinite animations stop; existing BottomBar/nav/Settings/Operations/Taste handling retained | `AccessibilityAndMotionUiTest` + `DesignSystemUiTest` + `BottomBarCompactTest` | Compose UI passed |
| TR/EN strings | 10 new `a11y_*` keys including `a11y_nav_compact_state`; all `a11y_*` key and format-arg parity | `CinethosDesignSystemTest.accessibilityStringsHaveEnglishAndTurkishParity` | Passed |
| Light/Dark/OLED | JVM contrast matrix over 3 appearance modes × 4 accent palettes for core text/accent/status colors ≥4.5:1; light Midnight Violet accent darkened to `#5B3FE0`; OLED true black preserved | `CinethosDesignSystemTest.lightDarkAndOledCoreColorsMeetContrastTargets` | Automated contrast passed; visual comparison not done |

Starting HEAD `284ba6a89e97ad8fadfda44c3b405c9e71c07191`; code commit `fa953da707a510fde665f3ed50b98a157ea22f33`. CI Run 53194515983: `Run JVM unit tests` success (36 tests, 0 failures), `Run Compose UI tests on emulator` success (28 tests in 7 files, including new `ResponsiveUiMatrixTest` 6 and `AccessibilityAndMotionUiTest` 6), `Build native Home APK` skipped (manual `workflow_dispatch`). Local `assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin lintDebug` succeeded; `git diff --check` clean. Inventory 134 tree records (88 blobs + 46 folders); target 162 entries, H=117, M=39, G=2, K=0, T=4, E=0, X=0, **9.10%** progress. Remaining: physical-device/TalkBack, real screenshot Light/Dark/OLED comparison, full dialog/BottomSheet/keyboard and standalone aux/about subscreen matrix, divider visual contrast and OEM checks. Automated emulator success is not physical-device visual acceptance.


Bu bölüm, ayrıntılı yol haritasında nihai kabul paketi ve doğrulama sonuçlarını kayda geçirir.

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
