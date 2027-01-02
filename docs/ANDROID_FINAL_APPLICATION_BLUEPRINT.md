> **Android_final uygulama durumu notu (29.12.2026):** Bu blueprint içindeki bazı başlangıç envanteri ve ANDROID_NATIVE referansları tarihsel analizdir; güncel kod kanıtı değildir. Güncel dalda Navigation Compose geçişi [CI run 52604913772](https://github.com/SiriusBrahim/Cinethos/actions/runs/52604913772) ile doğrulandı (JVM ve emulator UI testleri başarılı). Güncel uygulama dosyaları, kabul durumu ve açık işler için [CINETHOS_ANDROID_PROGRESS_TRACKER.md](../CINETHOS_ANDROID_PROGRESS_TRACKER.md) esas alınmalıdır.

# Android_final — Uygulama Bilgi Mimarisi ve Dosya Düzeyinde Uygulama Haritası

**Hedef dal:** `Android_final`  
**Belge türü:** Ürün kapsamı + ekran haritası + dosya sorumluluk planı  
**Durum:** Taslak / kullanıcı onayı bekliyor  
**Kodlama durumu:** Bu belge hazırlanırken uygulama kaynak kodunda değişiklik yapılmamıştır.

> Bu belge uygulamanın nasıl görünmesi ve davranması gerektiğini, her işlevin hangi dosya/katmanda yaşaması gerektiğini tarif eder. Dosya adları mevcut native kodda varsa mevcut dosyayı; yoksa önerilen yeni dosyayı belirtir. Bir dosyanın mevcut olması, ilgili özelliğin tamamlandığı anlamına gelmez.

> **Güncel uygulama durumu — 29 Aralık 2026:** Bu blueprint hedef mimari ve ürün davranışı belgesidir; mevcut kod envanterinin yerine geçmez. `Android_final` HEAD: `e099344a1dcc72f51ce6123f9a211aa0d0053e1f`. Native Kotlin/Compose ekranları ve CI debug APK hattı mevcuttur. Mevcut uygulamada `MainActivity.kt` (1.197 satır), `HomeScreen.kt` (836 satır) ve `DetailScreen.kt` (2.109 satır) birden fazla sorumluluğu birlikte taşımaktadır. Room, TMDB istemcisi, Supabase Auth/sync, WorkManager ve test kaynakları henüz mevcut ağaçta doğrulanmamıştır. Dosya bazlı gerçek/hedef eşleştirme için [ANDROID_FINAL_APPLICATION_FILE_TREE.md](../ANDROID_FINAL_APPLICATION_FILE_TREE.md) kullanılır. Son başarılı debug APK CI: [run 52506550366](https://github.com/SiriusBrahim/Cinethos/actions/runs/52506550366).

---

## 1. İncelenen dallar ve kaynakların değerlendirilmesi

Depoda bulunan çalışma dalları:

- `master`
- `ANDROID_NATIVE`
- `android-v2`
- `feature/android-v2-stage3-integration`
- `remediation/full-project-remediation`
- `uiux/premium-cinematic-layout-stage1`
- `cleanup/android-stale-template-files`
- `Android_final`
- `dependabot/github_actions/actions-ac39c799b5`
- `dependabot/npm_and_yarn/eslint-10.15.0`
- `dependabot/npm_and_yarn/minor-and-patch-30e024e34b`

### 1.1 Dal karar tablosu

| Kaynak | İncelemede görülen içerik | Android_final için karar |
|---|---|---|
| `master` | React/TypeScript web uygulaması; ürün davranışlarının, modül kayıt defterinin ve mevcut iş kurallarının ana referansı | Özellik ve davranış kaynağı olarak korunacak; React dosyaları Android'e kopyalanmayacak |
| `ANDROID_NATIVE` | Kotlin + Jetpack Compose, Room, TMDB bağlantısı, yedekleme, tasarım sistemi, ekran haritası ve parity belgeleri | Native mimari ve ekran uygulaması için en kapsamlı referans |
| `android-v2` | Native ekranlar, ViewModel'ler, öneri motoru v3, veri eşleme ve HTML → Android dosya eşleme belgeleri | Özellikle domain/öneri ve veri sözleşmeleri için referans |
| `feature/android-v2-stage3-integration` | Stage 3 kullanıcı verisi ve Room kalıcılığı; ayrıca React/Capacitor ile native bridge entegrasyonu | Room yazma, profil dayanıklılığı ve veri bütünlüğü kuralları referans alınacak; bridge/React UI yaklaşımı native uygulamanın ana mimarisi yapılmayacak |
| `remediation/full-project-remediation` | Dal konsolidasyon raporu ve önceki güvenilirlik/düzeltme kararları | Eski dallardan kod seçerken risk ve tekrarları anlamak için referans |
| `uiux/premium-cinematic-layout-stage1` | React kabuğu ve CSS görsel düzenlemeleri | Tasarım dili fikir olarak değerlendirilebilir; kodu ve kaldırdığı işlevler doğrudan alınmayacak |
| `cleanup/android-stale-template-files` | Native Android tabanı ve kullanılmayan Capacitor şablon temizliği | Temizlik kararları referans; hedef dalın tabanı yapılmadan önce diğer native kaynaklarla karşılaştırılacak |
| `Android_final` | Bu yol haritasının bulunduğu, master'dan oluşturulmuş temiz planlama dalı | Nihai plan ve onaylı uygulama çalışmaları burada tutulacak |
| `dependabot/*` | Otomatik bağımlılık güncelleme dalları | Ürün ekranı/mimari kaynağı değiller; bağımlılık değişiklikleri ayrıca doğrulanmadan aktarılmayacak |

### 1.2 PR ve entegrasyon notları

- PR #71 native Android geçişinin N-01–N-03 dikey dilimini, Kotlin/Compose, Room, JSON yedek ve yerel katalog/kütüphane akışını içeriyor. Gerçek cihaz doğrulaması eksik olarak raporlanmış. Kullanıcı onayı olmadan merge edilmeyecek.
- PR #75 Stage 3 profil ve kullanıcı verisi kalıcılığını güçlendiriyor. Room transaction, profil izolasyonu, yedek geri yükleme readback doğrulaması ve fail-closed davranışları önemli referanslar. Bu PR da kullanıcı onayı olmadan merge edilmeyecek.
- PR #74 eski Android şablon dosyalarını kaldırma çalışmasıdır; native temizlik kararları incelenirken dikkate alınmalı.
- PR #68 premium UI/UX çalışması React/CSS kabuğuna yöneliktir. Ayrıca bulut paneli ve yedekleme seçenekleri gibi davranışları kaldırdığı için doğrudan kopyalanmamalı.

### 1.3 Temel mimari sonucu

Android_final'in hedefi **Kotlin + Jetpack Compose + Material 3 + Room** tabanlı, local-first native Android uygulamasıdır. WebView/React ekranı Android arayüzünün yerine kullanılmayacak. Web uygulaması ürün davranışları ve parity referansı olarak kalacak.

Native referanslarda mevcut ekran haritası Ana Sayfa, Keşfet, Arama, Kütüphane, Detay, Profil, Ayarlar ve Yedekleme'yi kapsıyor. Web ürün envanterinde bunlara ek olarak Zevkim, İlişki Keşfi, Seriler ve Evrenler, İşlem Merkezi modülleri var. Android_final planı bu modülleri de ürün kapsamına alır.

### 1.4 Aşama 0 — depo, dallar, PR'lar ve mimari referans denetimi

**Denetim anı:** 12 Aralık 2026. **Yöntem:** GitHub dal/PR/commit/compare/tree verileri ve seçilmiş kaynak/dokümanların salt okunur incelenmesi. Bu çalışma kodu derleme veya cihazda çalıştırma değildir; aşağıdaki CI sonuçları ilgili PR commit'lerinin GitHub kayıtlarından alınmıştır.

#### 1.4.1 Depo ve dal durumu

- **Tarihsel denetim anlık görüntüsü (12 Aralık 2026):** O tarihte `Android_final` master tabanlı planlama dalıydı; recursive tree yalnızca dokümanları içeriyordu. Bu satır ve aynı alt bölümdeki dal karşılaştırmaları 12 Aralık tarihli tarihsel envanterdir; güncel Android_final kaynak ağacını veya güncel HEAD'i tanımlamaz. Güncel kaynak durumu bu belgenin başındaki 29 Aralık 2026 notunda ve takip dosyasında kayıtlıdır.
- Güncel GitHub dal listesinde 12 dal bulunuyor: `master`, `Android_final`, `ANDROID_NATIVE`, `android-v2`, `feature/android-v2-stage3-integration`, `cleanup/android-stale-template-files`, `remediation/full-project-remediation`, `uiux/premium-cinematic-layout-stage1`, üç Dependabot dalı ve `freebuff/2eccd0b06034781d6b0d3554`.
- `Android_final`, `master`'dan 10 commit ileride ve karşılaştırmada yalnızca iki dokümantasyon dosyası değişmiş görünüyor: `ANDROID_FINAL_APPLICATION_BLUEPRINT.md` ve `ANDROID_FINAL_ROADMAP.md`. Android kaynak kodu bu dala henüz taşınmamış.
- `master` Android ağacında 53 dosya ve iki örnek test dosyası var; Android uygulama modülü Capacitor/WebView kabuğu. Bu, Android_final için hedeflenen Kotlin/Compose native uygulama değildir.

| Dal | `master` ile ilişki / envanter | Aşama 0 değerlendirmesi |
|---|---|---|
| `ANDROID_NATIVE` | `master`'dan 283 commit ileride; karşılaştırmada 253 değişen dosya. Android ağacında 228 dosya, 90 test/instrumentation kaynak dosyası. | En kapsamlı bağımsız Kotlin/Compose native referansı; birincil teknik referans adayı, ancak ürün kararlarıyla uyarlanmalı. |
| `android-v2` | `master`'dan 207 commit ileride; 251 değişen dosya. Android ağacında 169 dosya, 53 test kaynak dosyası. | React + Capacitor bridge + Room hibrit yaklaşımı; native UI temelinin doğrudan kaynağı değil, veri/bridge deneyimi için karşılaştırmalı referans. |
| `feature/android-v2-stage3-integration` | `android-v2`'den 11 commit ileride; 29 değişen dosya. Android ağacında 172 dosya, 55 test kaynak dosyası. | Room tabanlı Stage 3 kayıt/upsert/silme/idempotency ve profil kalıcılığı için incelenmeli; çoklu profil ve hibrit bridge yaklaşımı ürün kararlarımızla çelişiyor. |
| `cleanup/android-stale-template-files` | `ANDROID_NATIVE`'e göre 3 commitlik, yalnızca üç eski şablon dosyasını silen fark. | PR #74 ile `ANDROID_NATIVE`'e merge edilmiş; eski XML/WebView layout ve örnek testler temizlenmiş. |
| `remediation/full-project-remediation` | `master` ile diverged; güncel karşılaştırmada iki doküman değişikliği. | PR #65 ile ana teknik iyileştirmelerin büyük bölümü zaten `master`'a girmiş; ek dal içeriği yeni native temel sayılmaz. |
| `uiux/premium-cinematic-layout-stage1` | Remediation dalından 15 commit ileri, 119 commit geride; altı React/CSS dosyası değişiyor, Android kaynak ağacı yok. | Mobil dock ve masaüstü sidebar UX fikirleri incelenebilir; native Compose kodu değildir ve doğrudan aktarılmamalı. |
| `freebuff/2eccd0b06034781d6b0d3554` | Güncel dal listesinde mevcut; önceki dal konsolidasyon raporunda incelenen çok sayıdaki eski `freebuff`/ajan dalı tarihsel olarak sınıflandırılmış. | Sadece benzersiz, halen kullanılmayan dosya/commit varsa incelenmeli; eski mimari topluca taşınmamalı. |
| `dependabot/*` | Üç bağımlılık güncelleme dalı. | Ürün mimarisi referansı değil; ilgili PR/bağımlılık bakımı kapsamında ele alınmalı. |

#### 1.4.2 Açık ve kapanmış önemli PR'lar

| PR | Durum / yön | Bulgular ve karar |
|---|---|---|
| [#71 Native Android migration](https://github.com/SiriusBrahim/Cinethos/pull/71) | Açık, `ANDROID_NATIVE` → `master`; 283 commit, 253 dosya. | N-01 native temel ve N-02 Room/JSON yedek altyapısı PR açıklamasında tamamlandı; N-03 yerel kullanım dikey dilimi sürüyor. Son HEAD `1906c187bc780f9d23b1b35ecb170b02e00e3ed9`. 12 Aralık kontrolünde Playwright, genel CI, salt okunur bakım analizi ve emulator fixture/WebView instrumentation işleri başarılı; iki native APK build işi hâlâ çalışıyordu. Gerçek fiziksel cihaz doğrulaması yapılmamış. Merge edilmedi. |
| [#75 Stage 3 persistence integration](https://github.com/SiriusBrahim/Cinethos/pull/75) | Açık, `feature/android-v2-stage3-integration` → `android-v2`; 11 commit, 29 dosya. | Room Stage 3 kayıtları, transaction, idempotency, kayıt bazlı silme ve profil kapsamı için değerli kanıt/test içeriyor. React uygulaması Capacitor köprüsüyle Room'a bağlanıyor; UI native değildir. PR çoklu profil oluşturma/seçmeyi açıyor ve bu, cihazda tek yerel profil kararımızla çelişiyor. CI status başarılı görünse de fiziksel cihaz doğrulaması yok; açıklamada bir tam Node test koşusunda 1 ilgisiz hata ve iptal edilen testler de raporlanmış. Merge edilmedi. |
| [#74 Capacitor template cleanup](https://github.com/SiriusBrahim/Cinethos/pull/74) | Kapanmış ve merge edilmiş, `cleanup/android-stale-template-files` → `ANDROID_NATIVE`. | Üç kullanılmayan XML/örnek test dosyasını kaldırmış. Native referansın mevcut HEAD'inde bu temizlik bulunuyor. |
| [#68 Premium cinematic UI](https://github.com/SiriusBrahim/Cinethos/pull/68) | Açık, `uiux/premium-cinematic-layout-stage1` → `remediation/full-project-remediation`; mergeable değil. | Altı React/CSS dosyasında masaüstü sidebar, mobil dock ve sinematik yüzeyler var. Android Compose uygulaması değildir; kullanıcı tarafından verilen cam kapsül alt bar görseli daha güncel ve bağlayıcı tasarım referansıdır. Merge edilmedi. |
| [#65 Project remediation](https://github.com/SiriusBrahim/Cinethos/pull/65) | Kapanmış ve `master`'a merge edilmiş (29 Kasım 2026). | Web uygulamasındaki veri bütünlüğü, bulut hesabı/senkronizasyon, yedekleme ve kalite iyileştirmeleri için mevcut ana referans. Canlı Supabase/RLS ve gerçek cihaz doğrulamaları PR raporunda eksik olarak belirtilmiş. |

**Koruma kuralı:** Açık PR #71, #75 ve #68 bu denetim sırasında değiştirilmedi; hiçbir PR merge/close/rebase/cherry-pick işlemine tabi tutulmadı.

**Bağlayıcı native mimari kararı:** Kullanıcı, uygulamanın tamamen Android native olacağını açıkça onayladı: Kotlin + Jetpack Compose. HTML/React UI, WebView, Capacitor veya hibrit ekran katmanı kullanılmayacak. Bu karar aşağıdaki dal değerlendirmelerinde ve sonraki tüm teknik tercihlerde üstündür.
#### 1.4.3 Ürün ve mimari bulguları

1. **Web ürün referansı:** `master` ürün davranışları, React/TypeScript iş kuralları, katalog, kütüphane, profil, yedekleme ve öneri mantığı için referans olarak kalmalı. Web UI/DOM/CSS doğrudan Compose'a taşınmamalı.
2. **Native uygulama referansı:** `ANDROID_NATIVE` Kotlin + Compose + Material 3 + Navigation Compose + Room + DataStore + WorkManager, TMDB istemcisi, backup codec/repository, domain recommendation v3 ve test altyapısını içeren en bütünlüklü native kaynaktır. PR #71 hâlâ açık olduğundan bu kodu `master`'da merge edilmiş gibi kabul etmemeliyiz.
3. **Hibrit veri referansı:** `android-v2` ve Stage 3 PR, Capacitor bridge üzerinden Room kalıcılığı, kayıt bazlı upsert/delete, idempotency ve Browser Storage → Room geçişi için önemli teknik kanıt taşır. Ancak React UI + Capacitor bridge hedef mimarimiz değildir.
4. **Tek profil kararı:** Native referansın mevcut akışlarında çoklu profil/aktif profil seçimi bulunur. Cinethos Android_final gereksinimi cihazda en fazla bir yerel/offline profildir. Tek profil kuralı domain, repository ve Room transaction/constraint seviyelerinde zorlanmalıdır. Kullanıcı kararıyla eski çok profilli yedek/bulut hesapları için profil seçme, birleştirme veya dönüştürme akışı tasarlanmayacaktır.
5. **Supabase kararı:** Native migration planı Supabase'i isteğe bağlı adaptör olarak tarif ediyor; `ANDROID_NATIVE` Android modülünde Supabase Auth/profile/library/sync adaptörü görünmüyor. Bizim onaylı ürün kararımız Supabase Free ile profil oluşturma/saklama ve kütüphane senkronizasyonudur. Web TypeScript Supabase kodu davranış/sözleşme referansıdır; Kotlin'e doğrudan taşınamaz. RLS, hesap bağlama, offline queue, çatışma, tombstone, çıkışta yerel veriyi koruma ve kota fallback'i ayrıca tasarlanmalıdır.
6. **Yerel veri göçü:** Native dalda eski WebView depolarını salt-okunur keşfetme, snapshot alma, atomik kurtarma dosyası ve Room import gate'i için ciddi korumalar ve emulator fixture testleri var. Beş korunan IndexedDB deposunun veri sınıflandırması ve gerçek kullanıcının eski APK/WebView verisinin fiziksel cihazda doğrulanması hâlâ kritik kapı. Kaynak WebView depoları doğrulanmadan silinmemeli/değiştirilmemeli.
7. **Yedekleme ve merge:** Web referansında v4 çok profilli yedek, tombstone, revision ve kayıpsız alan bazlı merge kararları belgelenmiş. Android_final yeni export/import için tek profilli veri sözleşmesini koruyacak; tek profilli eski v1–v4 yedek uyumluluğu fixture testleriyle doğrulanacak. Kullanıcı kararıyla çok profilli yedek seçme/birleştirme/dönüştürme akışı kapsam dışıdır.
8. **Ana Sayfa:** Native HomeScreen temel dashboard, istatistik, devam edenler, son eklenenler/aktiviteler ve izleme listesi raflarını içeriyor. HomeViewModel/HomeUiState ayrımı ve çarkıfelek, Sana Özel öneri, profil-online durumu, hatırlatmalar gibi kullanıcı tarafından belirlenen Ana Sayfa kapsamı ayrıca tamamlanmalı.
9. **Navigasyon:** Native kabukta mevcut NavigationBar ve More hub yaklaşımı bulunuyor; paylaşılan cam kapsül alt bar tasarımı ve minimal gizlenebilir sidebar henüz mevcut değil. Sidebar ana beş hedefin yerine geçmemeli; ikincil hedeflerin gizlenebilir tamamlayıcısı olmalı.
10. **Test kanıtı:** Native PR'da çok sayıda JVM/Robolectric/Compose ve emulator fixture testi mevcut. CI'da emulator fixture/WebView instrumentation başarılı olsa da gerçek fiziksel cihaz, gerçek eski kurulumdan yükseltme ve TalkBack/erişilebilirlik doğrulaması tamamlanmış kabul edilemez. Bu oturumda yeni build/test çalıştırılmadı.

#### 1.4.4 Aşama 0 dosya ve modül sınıflandırması

| Kaynak | Sınıf | Yeniden kullanım kararı |
|---|---|---|
| `master/src/core`, `src/modules`, `src/app`, `src/cloud`, `src/server` | Mantığı korunarak yeniden uygulanmalı | Ürün kuralları, veri sözleşmeleri, öneri ve bulut davranışı için kaynak; React/Node bağımlılıkları Android'e taşınmamalı. |
| `ANDROID_NATIVE/android/app/src/main/...` | İyileştirilerek yeniden kullanılmalı | Native başlangıç, Compose bileşenleri, Room, TMDB, domain ve backup dosyaları dosya bazında incelenmeli; tek profil ve yeni UX kararları uygulanmalı. |
| `ANDROID_NATIVE/android/app/src/test` ve `src/androidTest` | Doğrudan kullanılabilir test fikstürü / uyarlanmalı | Saf domain ve Room testleri korunabilir; ürün kararlarıyla çelişen multi-profile beklentileri güncellenmeli. |
| `android-v2` / Stage 3 bridge dosyaları | Seçici teknik referans | Idempotency, kayıt bazlı persistence, bridge hata sözleşmeleri ve Browser Storage envanteri incelenmeli; hibrit mimari taşınmamalı. |
| `uiux/premium-cinematic-layout-stage1` React/CSS | Yalnız tasarım referansı | Yerleşim ve etkileşim fikirleri; Compose kodu veya mevcut navigasyon sözleşmesi olarak kullanılmamalı. |
| `cleanup/android-stale-template-files` | Zaten native dalda uygulanmış | Ayrı aktarım gerekmiyor. |
| `remediation/full-project-remediation` ve tarihsel audit belgeleri | Dokümantasyon/kanıt referansı | Bulgular tarih ve commit tabanıyla birlikte kullanılmalı; 21 Kasım Aşama 0 web denetimi güncel Android denetimi yerine geçmez. |
| Android_final'daki mevcut Capacitor modülü | Yeniden kurulum/taşıma kararı bekliyor | Native temel kurulurken mevcut Gradle wrapper, app identity, manifest, ikon/splash ve CI entegrasyonlarının hangilerinin korunacağı ayrı dosya planında kararlaştırılmalı. |

#### 1.4.5 Mimari karar kaydı

- **ADR-01 — Tamamen native Android (KULLANICI TARAFINDAN ONAYLANDI):** Cinethos Android uygulaması Kotlin + Jetpack Compose ile geliştirilecek. Hibrit mimari, HTML tabanlı uygulama arayüzü, WebView ve Capacitor kullanılmayacak. Android_final için native Android proje yapısı esas alınacak. `master` dalındaki React/TypeScript uygulaması yalnızca ürün davranışı, iş kuralları ve veri sözleşmeleri için okunabilir referanstır; runtime'a veya Android UI katmanına taşınmayacaktır.
- **ADR-02 — Native kaynak dalı:** `ANDROID_NATIVE` birincil native kod referansıdır; dosyalar tek tek incelenip Android_final'e kontrollü biçimde uyarlanacaktır. PR #71 merge edilmiş kabul edilmeyecek; toplu merge/kopyalama yapılmayacaktır.
- **ADR-03 — Tek yerel profil:** Android cihazında en fazla bir yerel profil bulunur; çoklu profil UI/aktif profil seçimi taşınmaz. Eski çok profilli yedeklerin özel içe aktarma/dönüştürme akışı tasarlanmayacaktır. Tek profilli yedeklerin round-trip uyumluluğu korunur.
- **ADR-04 — Cloud:** Supabase Free, profil + kütüphane bulut altyapısıdır; Room local-first yerel veri kaynağıdır. Web TypeScript kodu sözleşme/davranış referansıdır; Android için native Kotlin adaptörü yazılacaktır.
- **ADR-05 — UI shell:** İlk dikey dilimde yalnız Ana Sayfa sunulur; beş hedefli cam kapsül alt bar ve minimal gizlenebilir yardımcı sidebar Compose ile native olarak uygulanır.
- **ADR-06 — Legacy data:** Eski uygulamadan veri taşıma gerekirse yalnızca açıkça tanımlanmış, doğrulanmış ve güvenli bir içe aktarma süreci tasarlanır. WebView/Capacitor uygulama mimarisinin veya runtime bağımlılığının parçası olmayacaktır.
- **ADR-07 — Build/identity:** `app.cinethos.mobile`, min/target SDK, Gradle/JDK, signing, CI ve APK yükseltme stratejisi native proje temelinde doğrulanacaktır.

**Tarihsel A0 ara sonucu (önceki inceleme):** Dal/PR/commit envanteri ve temel mimari ayrımı doğrulanmıştı; o tarihte veri alan eşlemesi ve Supabase tasarımı henüz tamamlanmamıştı. Sonraki bölümlerde bu belgeler eklendi. Güncel A0 kapanış kapısı beş belgenin kullanıcı tarafından incelenip mimari kararların onaylanmasıdır; bu onay kodlama izni değildir. Aşama 0 bu kararlar yazılı ve kullanıcı tarafından onaylı hale gelmeden tamamlanmış sayılmayacaktır.

### 1.5 Aşama 1 ön incelemesi — 12 Aralık 2026 tarihli tarihsel kaynak fotoğrafı

> Bu alt bölüm 12 Aralık 2026'da yapılan ilk ön incelemenin kaydıdır. Android_final dalında daha sonra oluşturulan Kotlin/Compose uygulama kaynaklarını tanımlamaz; güncel durum için baştaki 29 Aralık kaynak denetimini esas alın.

**İnceleme kapsamı:** Android_final, ANDROID_NATIVE ve android-v2 dallarının Android uygulama modülü; Ana Sayfa, uygulama kabuğu, navigasyon, profil, Room veri katmanı, repository, Gradle bağımlılıkları ve ilgili mevcut testler. Bu çalışma statik kaynak incelemesidir; bu oturumda Gradle build, test veya gerçek cihaz çalıştırması yapılmamıştır.

**Android_final dalının mevcut durumu**
- Güncel Android_final uygulaması Kotlin + Jetpack Compose kullanıyor ve Navigation Compose yapılandırılmış durumda; Room, Supabase ve canlı TMDB entegrasyonları bu dalda tamamlanmış olarak doğrulanmış değildir. Önceki ANDROID_NATIVE referansları tarihsel kaynak incelemesidir; güncel Android_final durumu için ilerleme tracker'ındaki son HEAD kaydını esas alın.
- Uygulama giriş noktası MainActivity.java ve BridgeActivity üzerinden çalışıyor.
- android/settings.gradle Capacitor Android ve Cordova plugin modüllerini dahil ediyor.
- Android uygulama modülünde Kotlin/Compose Ana Sayfa, Room veritabanı, DAO, repository, ViewModel veya native navigasyon kabuğu bulunmuyor.
- Sonuç: Android_final mevcut haliyle hedeflenen native Android temelini henüz içermiyor. Aşama 1'in ilk teknik işi, native tabanı hangi doğrulanmış kaynaktan ve hangi kontrollü kapsamla oluşturacağımızı belirlemek olmalı; mevcut Capacitor modülüne native ekran ekliyormuş gibi ilerlenmemeli.

**Native referansların değerlendirmesi**
- ANDROID_NATIVE, Kotlin + Jetpack Compose + Material 3 + Navigation Compose + Room + DataStore + WorkManager kullanan en kapsamlı native kaynak. Uygulama başlangıcı MainActivity.kt / CinethosApplication.kt; UI kabuğu CinethosApp.kt; Ana Sayfa HomeScreen.kt; dashboard hesapları HomeDashboard.kt; kalıcılık CinethosDatabase.kt, CinethosDao.kt ve CinethosLocalRepository.kt içinde.
- android-v2 aynı native alanın daha sonraki Stage 3 kalıcılık/idempotency çalışmalarını içeriyor; ancak bridge/Capacitor parçaları da bulunduğundan bu dalın tamamı doğrudan temel alınmamalı.
- Öneri: ANDROID_NATIVE dosya yapısını birincil native inceleme kaynağı olarak tut; android-v2 ve ilgili kalıcılık çalışmasını yalnızca dosya bazında karşılaştır. Hiçbir dalı topluca kopyalama veya merge etme.

**Ana Sayfa — mevcut native uygulamanın güçlü tarafları**
- HomeScreen.kt profil adı, kütüphane sayaçları, devam edenler, son eklenenler, son aktiviteler ve izleme listesi raflarını gösteriyor.
- HomeDashboard.kt sayaçları, ortalama puanı, tahmini izleme süresini ve raf sıralamasını UI'dan bağımsız saf fonksiyonla hesaplıyor.
- HomeDashboardTest.kt boş kütüphane, sayaçlar, puan ortalaması, süre tahmini ve tarih sıralamasını kapsıyor.
- HomeActivityUiTest.kt Ana Sayfa aktivite listesinin Compose UI testini içeriyor.
- Room Flow → CinethosLocalRepository → LocalStore → Compose akışı mevcut; katalog gateway'i de uygulama kabuğuna bağlanmış.

**Ana Sayfa — ürün kararlarımızla çelişen veya eksik noktalar**
- Ana Sayfa için ayrı HomeViewModel ve HomeUiState bulunmuyor; dashboard doğrudan HomeScreen içinde remember(items) ile hesaplanıyor. Dikey dilimde bu sorumluluk UI'dan ayrıştırılmalı.
- Mevcut ekran çarkıfelek/rastgele izleme listesi seçimi, Sana Özel öneri rafı, öneriyi kütüphaneye ekleme, profil avatarı/online bağlantı göstergesi ve yaklaşan bölüm/vizyon hatırlatmalarını içermiyor.
- CinethosApp.kt, profil listesi boşsa ensureDefaultProfile() çağırarak otomatik profil oluşturuyor. Ürün kararımız ise profili olmayan kullanıcının kişisel veri yazma eylemine kadar katalogu inceleyebilmesi ve profilin açık kullanıcı eylemiyle oluşturulması. Bu otomatik oluşturma davranışı korunmamalı.
- CinethosLocalRepository.createProfile() profil oluşturuyor; DAO/repository akışında cihaz genelinde tek profil sınırını garanti eden atomik bir politika görünmüyor. Aktif profil seçimi ve birden fazla profil destekleyen eski akışlar mevcut. Tek profil kuralı yalnız UI'da değil, Room transaction/constraint ve domain/repository katmanında enforce edilmeli.
- Ana Sayfa içindeki mevcut profil kartı Profilini değiştir diyor; bu metin ve akış tek profil kararımızla uyumlu değil.
- Mevcut native navigasyon hedefleri Ana Sayfa, Keşfet, Kütüphane, Profil ve Daha Fazla. Hedefimiz Ana Sayfa, Keşfet, Kütüphanem, Zevkim ve Daha Fazla. Ayrıca mevcut kabuk standart Material 3 NavigationBar kullanıyor; paylaşılan cam kapsül tasarım henüz uygulanmamış.
- CinethosApp.kt içinde gizlenebilir yardımcı sidebar/drawer altyapısı görünmüyor.
- İncelenen ANDROID_NATIVE Android modülünde Supabase SDK, Auth repository, remote profile/library repository veya sync worker bulunmuyor. Supabase entegrasyonu yeni ve ayrı bir altyapı işi olarak tasarlanmalı; mevcut native modülün Supabase hazır olduğu varsayılmamalı.

**Aşama 1 için dosya karar matrisi (inceleme sonucu, henüz uygulama kararı değildir)**

| Alan / mevcut kaynak | Sınıflandırma | Önerilen işlem |
|---|---|---|
| Android_final MainActivity.java, Capacitor app wiring ve Capacitor Gradle modülleri | KARAR BEKLİYOR | Native temel kurulurken bu modülün korunması/kaldırılması entegrasyon planında açıkça kararlaştırılmalı; native uygulamanın ana giriş noktası olarak kullanılmamalı |
| ANDROID_NATIVE MainActivity.kt, CinethosApplication.kt | MEVCUT — İYİLEŞTİRİLEREK YENİDEN KULLAN | Uygulama yaşam döngüsü ve dependency wiring incelenerek tek profil ve yeni modül sınırlarına uyarlanmalı |
| ANDROID_NATIVE CinethosApp.kt | MEVCUT — GENİŞLET / AYRIŞTIR | İlk sürümde yalnız Ana Sayfa; yeni cam alt bar ve sidebar; otomatik profil oluşturma kaldırılmalı; navigation shell sorumlulukları ayrıştırılmalı |
| ANDROID_NATIVE HomeScreen.kt | MEVCUT — GENİŞLET | Mevcut poster/istatistik/aktivite bileşenleri değerlendirilmeli; ekran UI'sı ViewModel/UI state'e bağlanmalı; eksik Ana Sayfa özellikleri eklenmeli |
| ANDROID_NATIVE HomeDashboard.kt, ProfileStats.kt | MEVCUT — KORU / GENİŞLET | Saf hesaplama yaklaşımı ve testler korunmalı; Ana Sayfa ihtiyaçlarına göre profil/öneri ayrımı yapılmalı |
| ANDROID_NATIVE CinethosDatabase.kt, CinethosDao.kt, entity'ler | MEVCUT — İYİLEŞTİRİLEREK YENİDEN KULLAN | Mevcut şema/migration ve profil çokluğu davranışı denetlenmeli; tek profil politikası ve gerekiyorsa yeni tablolar migration ile eklenmeli |
| ANDROID_NATIVE CinethosLocalRepository.kt, LocalStore | MEVCUT — GENİŞLET | Tek profil invariant'ı, profil yokken salt-okuma katalog akışı ve güvenli kişisel yazma kuralları uygulanmalı |
| HomeViewModel.kt, HomeUiState.kt, Ana Sayfa use case'leri | YENİ | Dashboard, çarkıfelek, öneri akışı ve profil durumunu composable dışına almak için oluşturulmalı |
| WatchlistRoulette, öneri feed bileşenleri ve profil avatarı | YENİ | Yalnız Ana Sayfa dikey diliminde gerekli oldukları ölçüde eklenmeli |
| Supabase Auth/profile/library/sync katmanı | YENİ | Room local-first kalırken ayrı remote sözleşme, RLS, offline queue ve çatışma politikasıyla tasarlanmalı |
| Glass bottom bar ve gizlenebilir sidebar bileşenleri | YENİ veya mevcut shell'den AYRIŞTIR | Native navigation shell incelemesinden sonra yalnız gereken ortak dosyalar değiştirilerek uygulanmalı |

**İnceleme sonucu / karar kapısı**
1. Android_final'in mevcut Capacitor Android modülü hedef native uygulama için hazır temel değildir.
2. ANDROID_NATIVE en uygun kapsamlı native referanstır; ancak profil ve navigasyon davranışları ürün kararlarımızla çeliştiği için doğrudan kopyalanamaz.
3. İlk kodlama öncesinde native temel taşıma/yeniden kurma stratejisi, uygulama kimliği ve Gradle/CI geçişi ayrı bir dosya-etki planıyla kesinleştirilmeli.
4. Bu incelemede hiçbir uygulama kaynak dosyası değiştirilmedi; yalnızca blueprint güncellenecektir.

---

## 2. Uygulamanın ana navigasyonu

### 2.1 Aşamalı ana gezinme

**İlk teslimat / ilk çalışan arayüz:** Uygulama yalnızca Ana Sayfa modülünü içerir. Keşfet, Kütüphanem, Zevkim, Daha Fazla ve bunların alt ekranları henüz oluşturulmaz; boş/işlevsiz sekmeler gösterilmez.

Ürün kapsamı tamamlandıkça hedeflenen ana gezinme sırası:
1. **Ana Sayfa**
2. **Keşfet**
3. **Kütüphanem**
4. **Zevkim**
5. **Daha Fazla**

Daha Fazla ilerleyen aşamalarda İlişki Keşfi, Seriler ve Evrenler, İşlem Merkezi, Profil, Ayarlar ve Yedekleme girişlerini barındırır. Arama, kendi ekranı tamamlanana kadar görünür bir navigasyon hedefi olarak eklenmez; tamamlandığında üst bardan veya kararlaştırılan ortak girişten açılır. İçerik Detayı, ilgili ekran modülüyle birlikte eklenen alt rotadır.

**Instagram'dan esinlenen alt bar tasarımı — kullanıcının paylaştığı görsel referans alınacak (birebir kopya değil):**
- Alt navigasyon yatay, kapsül/pill biçimli; yarı saydam cam yüzey (glassmorphism), yumuşak arka plan bulanıklığı, ince açık kenarlık ve kontrollü parlama kullanır.
- Bar, koyu/açık tema ile uyumlu tasarım token'ları üzerinden uygulanır; görseldeki koyu cam görünümü tek tema için sabitlenmez.
- Beş ana hedef eşit aralıklı, ikon ağırlıklı ve sade biçimde yerleştirilir: Ana Sayfa, Keşfet, Kütüphanem, Zevkim, Daha Fazla.
- Seçili hedef ikon/zemin/dolgu veya ölçülü bir vurgu ile belirginleşir; seçili durum yalnızca renge bağlı kalmaz.
- Görsel referanstaki gibi ikonlar görsel önceliği taşır; etiketler gerekiyorsa erişilebilirlik açıklamalarında korunur ve dar alanda görsel kalabalık yaratmaz.
- Bar içerikten ayrışır ancak poster/içerik alanını gereksiz kaplamaz; Android edge-to-edge, gesture/navigation inset ve güvenli alanlarla uyumlu olur.
- Dokunma hedefleri erişilebilir boyutta kalır; animasyonlar kısa ve ölçülü olur, hareket azaltma tercihi dikkate alınır.
- İlk teslimatta yalnızca tamamlanmış Ana Sayfa hedefi görünür. Diğer hedefler, ilgili modülün ekranı, veri akışı ve testleri tamamlanınca eklenir; boş/işlevsiz sekme gösterilmez.

**Minimal ve gizlenebilir yan menü (sidebar):**
- Sidebar varsayılan olarak kapalı/gizli olur; ana içerik alanını sürekli daraltmaz ve alt navigasyonla görsel rekabete girmez.
- Kullanıcı belirlenmiş bir menü tetikleyicisiyle açtığında kompakt bir panel olarak görünür; kapatıldığında ana içerik alanı eski düzenine döner.
- Sidebar, ana alt navigasyonun yerine geçmez. Daha Fazla kapsamındaki ikincil/yardımcı hedefler için tamamlayıcı gezinme yüzeyidir.
- İlk Ana Sayfa diliminde yalnızca gerçekten tamamlanmış hedefler gösterilir; henüz geliştirilmemiş ekranlar için placeholder bağlantı bulunmaz.
- Açılma tetikleyicisi, panelin soldan/sağdan gelmesi, genişliği, açılış animasyonu ve nihai menü öğeleri mevcut native navigasyon incelemesinde kararlaştırılır; bu aşamada görsel davranışa ilişkin gereksiz varsayım yapılmaz.
- Erişilebilir klavye/geri tuşu davranışı, odak yönetimi, dokunma hedefleri ve ekran okuyucu etiketleri test edilir.

Geniş ekranda (tablet/katlanabilir, önerilen eşik 840dp) alt navigasyon yerine NavigationRail veya uyarlanabilir yan navigasyon değerlendirilebilir. Bu geniş ekran navigasyonu, gizlenebilir yardımcı sidebar ile aynı bileşen olmak zorunda değildir; gerçek cihaz testleriyle kararlaştırılır.

### 2.2 Navigasyon dosyaları

| Dosya | Sorumluluk | Durum |
|---|---|---|
| `ui/CinethosApp.kt` | Uygulama kabuğu, Scaffold, ekranların bağlanması | Native referansta mevcut; hedefte sade ve tek sorumluluklu tutulacak |
| `ui/navigation/AppDestination.kt` | Route kimlikleri, parametreli detay rotası | Mevcut native navigation dosyaları incelenerek tekilleştirilecek |
| `ui/navigation/ModuleRegistry.kt` | Daha Fazla içindeki modüllerin tek kayıt noktası | Mevcut |
| `ui/navigation/BackPressExit.kt` | Sistem geri tuşu davranışı | Mevcut |
| `ui/navigation/NavigationShell.kt` | Alt bar / NavigationRail / üst bar kabuğu | Gerekirse yeni; mevcut CinethosApp içinden ayrıştırılabilir |
| `ui/navigation/Routes.kt` | Route üretimi ve güvenli parametre encode/decode | Mevcut Routes tanımı varsa genişletilecek |
| `ui/navigation/NavigationUiState.kt` | Seçili sekme ve kabuk görünüm durumu | Gerekirse yeni |
| `ui/navigation/SidebarState.kt` | Gizlenebilir yardımcı sidebar'ın açık/kapalı durumu ve erişilebilir etkileşimleri | Gerekirse yeni |

---

## 3. Ekran bazında ürün ve dosya planı

Her ekran kendi başına tamamlanabilir bir dikey dilim (vertical slice) olarak ele alınır: kullanıcıya gösterilecek alanlar, işlemler, veri kaynağı, domain kuralları, UI/ViewModel, repository, hata/boş/yükleme durumları ve testleri birlikte tamamlanır. Başlangıçta yalnızca Ana Sayfa geliştirilir. Sonraki ekranlar sırayla eklenir; henüz başlamamış modüllerin UI'ı veya iş mantığı önceden yarım bırakılmaz.

### 3.1 Ana Sayfa

**Amaç:** Uygulama açıldığında kullanıcının profilini, izleme durumunu, devam ettiği içerikleri ve kişisel keşif alanlarını tek ekranda sunmak. Kullanıcı henüz profil oluşturmamışsa katalogu inceleyebilir; kişisel veriye yazan işlemler için önce profil oluşturması istenir.

**Ekran içeriği**
1. Karşılama başlığı.
2. Profil avatarı ve profil alanı:
   - Tek bir yerel/offline profil oluşturulabilir.
   - Profil avatarı, profil adı ve online bağlantı durumu gösterilir.
   - Supabase hesabı bağlanmışsa profilin çevrimiçi hesabıyla ilişkilendirildiği belirtilir.
   - Birden fazla yerel profil oluşturma veya profil seçici bulunmaz.
3. Kütüphane özeti: toplam içerik, film, dizi, tamamlanan, izleniyor ve izlenecek sayıları.
4. İzlemeye devam et: kullanıcının devam eden film/dizi kayıtları; dizilerde sıradaki bölüm bilgisi.
5. İzleme listemden seçilmiş içerikler: izlenecek listesinden rastgele film/dizi seçen çarkıfelek deneyimi. Film/dizi filtresi ve yeniden çevirme bulunur. Seçilen içerik detaya açılır.
6. Sana Özel öneriler: öneri kartları, film/dizi filtresi ve öneriyi kütüphaneye ekleme eylemi.
7. Yaklaşan bölüm/vizyon hatırlatmaları (güvenilir tarih verisi mevcutsa).
8. Profil henüz oluşturulmamışsa Keşfet/katalog içerikleri gösterilir. Kullanıcı bir içeriği listesine eklemek veya izleme durumunu kaydetmek istediğinde “Profil oluştur” uyarısı gösterilir.

**Etkileşimler**
- İçerik kartından detaya gitme.
- Devam et / bölüm ilerletme.
- İzleme listesinden çarkıfelek ile rastgele içerik seçme.
- Çarkıfelek sonucunu detaya açma.
- Sana Özel önerileri film/dizi olarak filtreleme.
- Öneriyi kütüphaneye ekleme; profil yoksa önce profil oluşturma akışını açma.
- Profil avatarına dokunarak Profil alanına gitme.
- Profil alanından online hesaba giriş/çıkış yapma veya mevcut online hesabı bağlama.
- Offline profil oluşturma; cihazda en fazla bir yerel profil bulunabilir.
- Online hesaptan çıkış yapıldığında yerel profilin ve yerel verilerin silinip silinmeyeceği ayrıca açık kullanıcı onayıyla belirlenmeli; varsayılan davranış veri silmemek olmalı.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/HomeScreen.kt` | Ana sayfa görünümü; mevcut native dosya genişletilecek |
| `ui/viewmodel/HomeViewModel.kt` | Dashboard, öneriler, devam et, çarkıfelek ve boş profil durumlarını yönetir |
| `ui/model/HomeUiState.kt` | Sayaçlar, raflar, çarkıfelek sonucu, öneriler ve profil durumu |
| `domain/profile/HomeDashboard.kt` | Kütüphane özeti, raf sıralaması ve devam et hesapları |
| `domain/profile/ProfileStats.kt` | Profil istatistikleri |
| `domain/profile/ProfileActivity.kt` | Son etkinlik zaman çizelgesi; ihtiyaç varsa |
| `domain/library/WatchlistRoulette.kt` | İzlenecek listesinden filtreli rastgele seçim; yeni |
| `domain/recommendation/RecommendationFeed.kt` | Ana sayfaya uygun öneri akışı; öneri motorundan ayrı UI sıralama sözleşmesi |
| `domain/recommendation/RecommendationExclusions.kt` | Kütüphanedeki, gizlenen ve ilgilenilmeyen içerikleri dışlama |
| `ui/components/ProfileAvatar.kt` | Avatar ve online/offline bağlantı göstergesi; yeni veya mevcut profil bileşeni |
| `ui/components/WatchlistRoulette.kt` | Çarkıfelek görseli, filtre ve seçim eylemi; yeni |
| `ui/components/RecommendationRail.kt` | Öneri kartları ve ekleme eylemi; yeni veya PosterRail üzerinden |
| `ui/components/PosterRail.kt` | Yatay poster rafı; mevcut ortak bileşen |
| `ui/components/StatTile.kt` | İstatistik kartı; mevcut ortak bileşen |
| `ui/components/SectionHeader.kt` | Bölüm başlığı ve tümünü gör eylemi |
| `ui/components/CreateProfileRequiredDialog.kt` | Profil yokken kişisel işlem isteyen kullanıcıya profil oluşturma uyarısı; yeni |
| `domain/usecase/ObserveHomeDashboard.kt` | Yerel repository akışlarından dashboard üretimi |
| `domain/usecase/DrawWatchlistItem.kt` | Filtreli izlenecek listesinden rastgele içerik seçimi; yeni |

**Kabul ölçütü**
- Tek yerel profil sınırı hem UI hem domain/repository katmanında zorlanmalı; paralel isteklerle ikinci profil oluşturulamamalı.
- Profil yokken Ana Sayfa boş kalmamalı; Keşfet/katalog içeriği göstermeli.
- Profil yokken kişisel kayıt gerektiren her eylem profil oluşturma uyarısına yönlendirmeli.
- Sayaçlar ve raflar tek aktif profile göre hesaplanmalı; online bağlantı durumu avatar alanında görünmeli.
- Çarkıfelek yalnızca İzleyeceğim durumundaki kayıtları seçmeli, film/dizi filtresine uymalı ve boş listeyi güvenli ele almalı.
- Öneriyi ekleme işlemi profil yoksa veri yazmamalı; profil oluşturma akışına yönlendirmeli.
- Uygulama yeniden açıldığında profil ve yerel kayıtlar korunmalı.
- Online bağlantı kesildiğinde offline kullanım devam etmeli.
- Çıkış işlemi yerel veriyi kendiliğinden silmemeli.

### 3.2 Keşfet

**Amaç:** Film ve dizi kataloğunda gezinmek, filtrelemek ve kişisel önerileri keşfetmek.

**Ekran içeriği**
1. Film / Dizi / Tümü seçimi.
2. Popüler, en yüksek puanlı, vizyonda, yakında gibi katalog sekmeleri.
3. Tür, yıl aralığı ve sıralama filtreleri.
4. İsteğe bağlı ruh hâli keşfi (algoritma bağlam sinyali olarak; kullanıcı seçimi yoksa nötr).
5. Sana Özel öneri rafı ve öneri kartlarında uyum puanı.
6. Poster ızgarası ve sayfalama.
7. Listeye ekle, izledim, izliyorum, izleyeceğim, ilgilenmiyorum ve gizle hızlı eylemleri.
8. Listemdeki içerikleri gizleme tercihi.
9. Öneri açıklaması: hangi sinyallerin katkı verdiği.

**Önemli algoritma sınırları**
- Platform uygunluğu öneri skorundan çıkarılacak.
- Yapım şirketi öneri skorunda kullanılmayacak.
- Yönetmen/yaratıcı sinyalinin önceki etkisi %50 azaltılacak.
- Oyuncu etkisi, izlenen yapımlarda tekrar sıklığına göre artacak.
- Bir öneride birden fazla tanıdık oyuncunun birlikte bulunması, ortak kadro etkisini güçlendirecek.
- İzlenmiş, gizlenmiş, ilgilenilmeyen ve tombstone ile silinmiş içerikler öneri dışı bırakılmalı.
- Film ve dizi aday havuzları birbirine karışmamalı.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/DiscoverScreen.kt` | Keşfet ekranı; mevcut native dosya genişletilecek |
| `ui/viewmodel/DiscoverViewModel.kt` | Filtre, sayfalama, katalog ve öneri isteklerinin orkestrasyonu; mevcut |
| `ui/state/DiscoverSessionState.kt` | Detaya gidip dönünce keşif oturumunun korunması; mevcut |
| `ui/store/DiscoverPreferencesStore.kt` | Profil bazlı keşif tercihleri; mevcut |
| `ui/contract/CatalogContract.kt` | UI'nin katalog/öneri gateway sözleşmesi; mevcut |
| `ui/model/MediaUi.kt` | Katalog öğesinin UI modeli; mevcut |
| `data/repository/TmdbCatalogRepository.kt` | TMDB katalog ve arama verisi |
| `domain/catalog/TmdbGenres.kt` | Tür kimlikleri ve adları |
| `domain/catalog/DiscoverGems.kt` | Keşif koleksiyonları / özel keşif listeleri |
| `domain/recommendation/TasteProfileBuilder.kt` | Kullanıcı zevk profilini kurar |
| `domain/recommendation/RecommendationEngineV3.kt` | V3 puanlama ve aday sıralaması |
| `domain/recommendation/CandidateEnricher.kt` | Aday metadata/kadro zenginleştirme |
| `domain/recommendation/RecommendationSelector.kt` | Çeşitlilik, ring ve aday seçimi |
| `domain/recommendation/RecommendationExclusions.kt` | Kütüphane/gizli/ilgisiz/tombstone dışlama |
| `domain/recommendation/RecommendationExplainer.kt` | Öneri gerekçesini UI'ye uygun açıklama modeline dönüştürür |
| `domain/recommendation/ActorAffinity.kt` | Oyuncu sıklığı ve ortak kadro katkısı; mevcut değilse yeni |
| `domain/recommendation/RecommendationWeightsV3.kt` | Ağırlıkların tek yerde tanımlanması; mevcut sabitler varsa burada tekilleştirilecek |
| `ui/components/MediaPosterGrid.kt` | Poster ızgarası |
| `ui/components/FilterPill.kt` | Filtre chip'i |
| `ui/components/RecommendationReasonSheet.kt` | Öneri nedenleri alt paneli; yeni |
| `ui/components/DiscoverFilterSheet.kt` | Gelişmiş filtre paneli; yeni veya mevcut filtreler ayrıştırılacak |

**Kabul ölçütü:** Aynı kullanıcı profili ve aynı aday kümesi her çalıştırmada deterministik sıralama üretmeli. Film/dizi filtreleri, sayfalama, filtre temizleme, öneri dışlama ve öneri gerekçesi test edilmeli. Platform ve yapım şirketi puan bileşenlerinin bulunmadığı testle kanıtlanmalı.

### 3.3 Kütüphanem

**Amaç:** Kullanıcının eklediği tüm film/dizi kayıtlarının yönetildiği ana alan.

**Ekran içeriği**
1. Tümü.
2. İzliyorum.
3. İzleyeceğim.
4. Tamamlandı / İzledim.
5. Gizlenenler.
6. İlgilenmediklerim.
7. Yaklaşanlar (yayın tarihi verisi olan içerikler).
8. Film / Dizi filtresi.
9. Sıralama: eklenme, başlık, yayın yılı, puan, son güncelleme.
10. Çoklu seçim ve toplu işlemler.
11. Özel içerik ekleme/düzenleme.
12. Yinelenen kayıtları bulma ve kullanıcı onayıyla birleştirme.
13. Dizi sezon/bölüm ilerlemesi.
14. Kayıt silme ve tombstone davranışı.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/LibraryScreen.kt` | Kütüphane görünümü; mevcut |
| `ui/viewmodel/LibraryViewModel.kt` | Filtre, tür, sıralama ve seçim durumu; mevcut |
| `ui/model/LibraryState.kt` | Kütüphane UI durumu; mevcut |
| `ui/model/LibrarySorting.kt` | Sıralama seçimi; mevcut |
| `ui/model/LibraryPayload.kt` | Kayıt UI payload modeli; mevcut |
| `ui/components/LibraryActions.kt` | Kart aksiyonları; mevcut |
| `ui/components/CustomItemDialog.kt` | Özel içerik ekleme/düzenleme; mevcut |
| `ui/state/OptimisticLibraryEdits.kt` | Yazma sırasında geçici UI güncellemesi ve hata geri alma; mevcut |
| `domain/library/EffectiveItemState.kt` | Çakışan durumların önceliği |
| `domain/library/MediaKeys.kt` | Film/dizi kimlik anahtarı |
| `domain/library/LibrarySort.kt` | Saf sıralama kuralları |
| `domain/library/DuplicateDetector.kt` | Yinelenen kayıt tespiti ve eşleştirme |
| `domain/library/TombstoneVisibility.kt` | Silinen kaydın geri görünmesini engelleme |
| `domain/series/EpisodeProgress.kt` | Sezon/bölüm ilerleme kuralları |
| `data/local/dao/CinethosDao.kt` | Room okuma/yazma transaction'ları |
| `data/repository/CinethosLocalRepository.kt` | Kütüphane repository'si |
| `ui/components/DuplicateMergeDialog.kt` | Yinelenen kayıt birleştirme onayı; mevcut değilse yeni |

**Kabul ölçütü:** Her işlem Room'a kalıcı yazılmalı; başarısız yazma UI'daki iyimser değişikliği geri almalı. Aynı TMDB ID'li film ve dizi ayrı kayıt kalmalı. Silme tombstone üretmeli. Profil verileri birbirinden yalıtılmalı.

### 3.4 İçerik Detayı

**Amaç:** Film/dizi hakkında karar vermek ve kullanıcının kendi izleme durumunu yönetmek.

**Ekran içeriği**
1. Hero görseli, poster, başlık, orijinal başlık, yıl, süre ve genel puan.
2. Özet ve türler.
3. İzleme durumu: İzleyeceğim / İzliyorum / Tamamlandı.
4. Kişisel puan (1–10) ve puanı temizleme.
5. İlgilenmiyorum ve Gizle.
6. Oyuncular ve ekip; kişi detayına gidebilme.
7. Benzer içerikler.
8. Önerildiyse “Neden önerildi?”.
9. Dizi için sezon/bölüm listesi ve ilerleme.
10. Kütüphaneye ekle / listeden kaldır.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/DetailScreen.kt` | Detay ekranı; mevcut |
| `ui/components/DetailHero.kt` | Hero/poster başlık alanı; mevcut fonksiyon ayrıştırılabilir |
| `ui/components/CastSection.kt` | Oyuncu/ekip yatay listesi; yeni |
| `ui/components/RelatedMediaSection.kt` | Benzer içerikler; mevcut PosterRail ile bağlanabilir |
| `ui/viewmodel/DetailViewModel.kt` | Detay metadata ve kullanıcı işlemleri; yeni |
| `ui/model/MediaDetailUiState.kt` | Detay ekranının birleşik UI durumu; yeni |
| `domain/usecase/GetMediaDetails.kt` | Katalog + yerel kullanıcı durumunu birleştirme; yeni |
| `domain/usecase/UpdateMediaStatus.kt` | İzleme durumunu güncelleme; yeni |
| `domain/usecase/RateMedia.kt` | Kişisel puan işlemi; yeni |
| `domain/usecase/SetMediaSpecialStatus.kt` | Gizle/ilgilenmiyorum işlemi; yeni |

### 3.5 Arama

**Amaç:** Kullanıcının hem yerel kütüphanesinde hem TMDB kataloğunda içerik bulması.

**Ekran içeriği**
- Film / Dizi / Kişi arama türü.
- Yazdıkça arama ve temizleme.
- Yerel sonuçlar ve uzak katalog sonuçları ayrı gruplar.
- Son aramalar.
- Sonuçtan detaya geçiş.
- Ağ yoksa yerel sonuçların çalışmaya devam etmesi.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/SearchScreen.kt` | Arama görünümü; mevcut |
| `ui/viewmodel/SearchViewModel.kt` | Debounce, sorgu ve sonuç durumları; yeni veya mevcut akıştan ayrıştırılacak |
| `ui/model/SearchUiState.kt` | Arama UI modeli; yeni |
| `data/repository/TmdbCatalogRepository.kt` | Uzak arama |
| `data/repository/CinethosLocalRepository.kt` | Yerel kayıt araması |
| `ui/components/SearchResultSection.kt` | Yerel/uzak sonuç grupları; yeni |

### 3.6 Zevkim

**Amaç:** Kullanıcıya kendi izleme alışkanlıklarının ve öneri algoritmasının ne öğrendiğinin anlaşılır bir görsel özetini sunmak.

**Ekran içeriği**
1. Zevk DNA özeti.
2. Tür, dönem, tema ve oyuncu eğilimleri.
3. Ring0 / Ring1 / Ring2 öneri yaşam döngüsü.
4. Poster duvarı ve filtreler.
5. Her eğilim için kanıt içerikleri.
6. Zaman içinde zevk değişimi.
7. Manuel tercihleri düzenleme/sıfırlama.
8. Film/dizi ayrımı ve puan/uyum filtreleri.

**Algoritma notu:** Yönetmen etkisi azaltılmış, platform ve yapım şirketi sinyalleri çıkarılmış, oyuncu sıklığı ve ortak oyuncu birlikteliği güçlendirilmiş yeni v3 sözleşmesi burada da aynı domain hesaplarıyla gösterilmeli. UI kendi başına skor hesaplamamalı.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/TasteMapScreen.kt` | Zevk haritası ekranı; yeni |
| `ui/viewmodel/TasteMapViewModel.kt` | Filtreler, kanıt ve dönem seçimi; yeni |
| `ui/model/TasteMapUiState.kt` | Metrik ve kanıt UI modeli; yeni |
| `domain/taste/TasteProfileBuilder.kt` | Zevk profilini üretme; öneri motoruyla ortak domain servisi olacak şekilde tekilleştir |
| `domain/taste/TasteMetric.kt` | Metrik türleri ve değerleri; yeni |
| `domain/taste/TasteEvidence.kt` | Bir metriği oluşturan kanıtlar; yeni |
| `domain/taste/TasteTimeline.kt` | Zaman içindeki değişim; yeni |
| `domain/recommendation/RingLifecycle.kt` | Ring0/1/2 yaşam döngüsü; mevcut kod varsa taşımadan eşlenecek |
| `ui/components/TasteMetricCard.kt` | Metrik kartı; yeni |
| `ui/components/TasteEvidenceSheet.kt` | Kanıt listesi; yeni |
| `ui/components/TastePosterWall.kt` | Poster duvarı; yeni |

### 3.7 İlişki Keşfi

**Amaç:** İçerikler arasındaki evren, oyuncu, tür ve anlamsal ilişkileri keşfetmek.

**Ekran içeriği**
- Bir başlangıç içeriği seçme.
- Grafik görünümü ve erişilebilir liste görünümü.
- İlişki türleri: aynı evren/seri, ortak oyuncu/kişi, tür/anlatı benzerliği, kişisel ilgi.
- Kenar detayında skor, güven ve kanıt.
- Film/dizi ve ilişki türü filtreleri.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/RelationshipsScreen.kt` | İlişki keşif ekranı; yeni |
| `ui/viewmodel/RelationshipsViewModel.kt` | Odak içerik, filtre ve seçili ilişki; yeni |
| `ui/model/RelationshipUiState.kt` | Grafik/liste UI modeli; yeni |
| `domain/relationships/RelationshipExplorer.kt` | İlişki grafiği üretimi; yeni veya mevcut domain eşdeğeri |
| `domain/relationships/RelationshipSemantics.kt` | İlişki türleri ve anlamları; yeni |
| `domain/relationships/RelationshipEvidence.kt` | İlişki kanıtı; yeni |
| `data/local/entity/RelationshipCacheEntity.kt` | Hesaplanan ilişkilerin önbelleği; ihtiyaç doğrulanırsa yeni |
| `data/local/dao/RelationshipDao.kt` | İlişki önbelleği erişimi; yeni |
| `ui/components/RelationshipGraph.kt` | Grafik görünümü; yeni |
| `ui/components/RelationshipList.kt` | Erişilebilir liste alternatifi; yeni |
| `ui/components/RelationshipDetailsSheet.kt` | Seçili ilişkinin ayrıntısı; yeni |

### 3.8 Seriler ve Evrenler

**Amaç:** Birbirine bağlı film/dizi serilerini takip etmek ve izleme sırasını anlamak.

**Ekran içeriği**
- Evren/seri kartları.
- Sahip olunan parça, eksik parça, kapsam yüzdesi.
- Vizyon sırası ve kronolojik izleme sırası.
- Eksik parçayı izleme listesine ekleme.
- Seri önerileri.
- Kaynak eşleşmesi belirsizse kullanıcı onayı.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/SeriesScreen.kt` | Evrenler ana ekranı; yeni |
| `ui/screens/SeriesDetailScreen.kt` | Evren/seri detay ve izleme sırası; yeni |
| `ui/viewmodel/SeriesViewModel.kt` | Seri listesi ve ilerleme durumu; yeni |
| `domain/series/SeriesUniverse.kt` | Evren/seri domain modeli; yeni |
| `domain/series/WatchOrder.kt` | Vizyon/kronolojik/özel sıra kuralları; yeni |
| `domain/series/SeriesCoverage.kt` | Sahip olunan/eksik parça ve kapsam hesabı; yeni |
| `data/repository/SeriesRepository.kt` | Seri seed/katalog ve kullanıcı kayıtlarını birleştirme; yeni |
| `ui/components/UniverseCard.kt` | Evren kartı; yeni |
| `ui/components/WatchOrderList.kt` | İzleme sırası listesi; yeni |

### 3.9 İşlem Merkezi

**Amaç:** Arka plan işlerinin, çevrimdışı kuyruğun ve katalog sağlığının kullanıcıya şeffaf gösterilmesi.

**Ekran içeriği**
- Bekleyen, çalışan, yeniden denenecek, başarısız, tamamlanan işler.
- İş ayrıntısı ve hata açıklaması.
- Güvenli yeniden dene/iptal et.
- Katalog/poster/metadata stok sağlığı.
- Çevrimdışı işlemler ve son senkronizasyon durumu (senkronizasyon özelliği etkinse).

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/OperationsScreen.kt` | İşlem merkezi ekranı; yeni |
| `ui/viewmodel/OperationsViewModel.kt` | Görev ve sağlık durumu; yeni |
| `ui/model/OperationUiState.kt` | Görev UI modeli; yeni |
| `domain/operations/OperationStatus.kt` | Görev durum geçişleri; yeni |
| `data/operations/WorkManagerScheduler.kt` | Android arka plan işlerini planlama; yeni |
| `data/local/entity/OfflineOperationEntity.kt` | Gerekirse kalıcı kuyruk kaydı; mevcut offlineQueue modeliyle karşılaştırılacak |
| `data/local/dao/OperationsDao.kt` | Görev/kuyruk sorguları; yeni |
| `ui/components/OperationStatusCard.kt` | Görev kartı; yeni |
| `ui/components/StockHealthPanel.kt` | Katalog sağlık paneli; yeni |

### 3.10 Profil ve Online Hesap Bağlantısı

**Amaç:** Uygulamada tek bir yerel profil tutmak; Supabase'i Cinethos'un bulut altyapısı olarak kullanıp profil oluşturma/saklama ve kullanıcının kütüphanesini cihazlar arasında senkronize etmek. Geliştirme aşamasında Supabase'in ücretsiz planı kullanılacak.

**Ürün kuralları**
- Cihazda aynı anda en fazla bir yerel/offline profil bulunur.
- Profil seçme veya çoklu profil listesi yoktur.
- Kullanıcı offline profil oluşturabilir; bu profil cihazda yerel olarak çalışır.
- Kullanıcı Supabase üzerinden hesap oluşturabilir/giriş yapabilir ve yerel profilini online hesaba bağlayabilir.
- Supabase, online kimlik doğrulamanın yanında bulut veri katmanıdır: kullanıcı profili ve kütüphane verileri burada saklanır ve senkronize edilir.
- İlk geliştirme aşamasında Supabase Free planı kullanılacaktır. Kota, depolama, bant genişliği ve kullanım sınırları izlenmeli; limit aşımı uygulamanın yerel kullanımını engellememelidir.
- Room cihazdaki yerel çalışma ve çevrimdışı erişim için birincil yerel veri kaynağıdır; Supabase bulut kopyası/senkronizasyon hedefidir.
- Kütüphane senkronizasyonu en azından film/dizi kayıtlarını, izleme durumlarını, kişisel puanları, bölüm ilerlemesini ve gizle/ilgilenmiyorum gibi kullanıcı durumlarını kapsar. Nihai alan eşlemesi veri sözleşmesinde tanımlanır.
- Senkronizasyon artımlı ve tekrar çalıştırılabilir olmalı; bağlantı kesintisi, uygulamanın kapanması veya aynı kaydın iki cihazda değişmesi veri kaybına yol açmamalıdır. Çatışma çözümü ve silme/tombstone kuralları ayrıca tanımlanmalıdır.
- Online hesaptan çıkış, yerel profilin otomatik silinmesi anlamına gelmez. Yerel veriyi silme veya hesabın bağlantısını kaldırma ayrı ve açık onay gerektirir.
- Başka bir online hesaba giriş yapılacaksa mevcut profilin bağlılık durumu ve veri çakışması kullanıcıya açıklanmalı; otomatik üzerine yazma yapılmamalı.

**Ekran içeriği**
- Tek profil avatarı, adı ve düzenleme alanı.
- Profilin Offline / Online bağlı durumu.
- Supabase ile hesap oluşturma, giriş ve çıkış.
- E-posta doğrulama ve parola sıfırlama (Supabase yapılandırmasına bağlı).
- Profil bağlantısı ve son senkronizasyon bilgisi.
- Offline profil oluşturma (yalnızca yerel profil henüz yoksa).
- Online hesaba bağlama / mevcut hesaba giriş.
- Hesaptan çıkış, hesabı ayırma ve yerel veriyi silme işlemlerinde ayrı onay adımları.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/ProfileScreen.kt` | Tek profilin görüntülenmesi ve yönetimi; mevcut dosya yeniden kapsamlandırılacak |
| `ui/viewmodel/ProfileViewModel.kt` | Profil, oturum ve bağlantı durumunun UI orkestrasyonu |
| `ui/model/ProfileUiState.kt` | Profil ve online/offline bağlantı durumu; yeni veya mevcut model genişletilecek |
| `ui/screens/AccountConnectionScreen.kt` | Supabase hesap giriş/bağlama ekranı; yeni |
| `ui/viewmodel/AccountConnectionViewModel.kt` | Giriş, kayıt, çıkış ve bağlantı işlemleri; yeni |
| `domain/profile/LocalProfilePolicy.kt` | Tek yerel profil kuralı; yeni |
| `domain/auth/AccountSession.kt` | Online oturum domain modeli; yeni |
| `domain/auth/AccountLinkState.kt` | Offline / bağlı / bağlantı hatalı durumları; yeni |
| `domain/usecase/CreateLocalProfile.kt` | Yalnızca profil yoksa yerel profil oluşturma; yeni |
| `domain/usecase/LinkOnlineAccount.kt` | Yerel profili online hesaba bağlama akışı; yeni |
| `domain/usecase/SignOutAccount.kt` | Online oturumdan çıkış; yerel veriyi koruma politikasıyla |
| `data/auth/SupabaseAuthRepository.kt` | Supabase Auth entegrasyonu; yeni |
| `data/remote/SupabaseProfileRepository.kt` | Online profil kaydı ve profil metadata'sı; yeni |
| `data/remote/SupabaseLibraryRepository.kt` | Kullanıcının kütüphane kayıtlarını bulutta okuma/yazma; yeni |
| `data/sync/LibrarySyncWorker.kt` | WorkManager ile çevrimiçi/çevrimdışı kuyruk senkronizasyonu; yeni |
| `data/sync/SyncCheckpointStore.kt` | Son başarılı senkronizasyon ve artımlı değişiklik işaretçileri; yeni |
| `data/remote/SupabaseSchemaContract.md` | Supabase tablo, RLS, indeks ve veri sözleşmesi; yeni teknik belge |
| `data/sync/ProfileSyncCoordinator.kt` | Yerel/uzak veri senkronizasyonu ve çatışma yönetimi; yeni |
| `data/local/entity/ProfileEntity.kt` | Tek yerel profil kaydı; mevcut entity tek profil politikasına göre değerlendirilecek |
| `data/local/dao/CinethosDao.kt` | Profilin atomik oluşturulması ve tek profil kuralı |
| `data/repository/CinethosLocalRepository.kt` | Yerel profil repository'si |

**Kabul ölçütü**
- İkinci yerel profil oluşturma denemesi domain ve veri katmanında reddedilmeli.
- Offline profil Supabase bağlantısı olmadan oluşturulup kullanılabilmeli.
- Supabase erişimi yokken yerel profil ve kütüphane çalışmaya devam etmeli.
- Çıkış, açıkça onaylanmadıkça yerel profil veya kütüphane verisini silmemeli.
- Online hesaba bağlama ve yeniden giriş senaryoları veri kaybı ve hesaplar arası veri sızıntısı testlerinden geçmeli.
- Aynı yerel profilin yanlışlıkla iki farklı online hesaba bağlanması engellenmeli veya güvenli bir hesap değiştirme akışı gerektirmeli.

### 3.11 Ayarlar

**Ekran içeriği**
- Sistem / Açık / Koyu tema.
- Bildirim ve hatırlatma tercihleri.
- Varsayılan katalog türü ve keşif tercihleri.
- Veri/yedekleme alanına geçiş.
- Uygulama sürümü ve lisanslar.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/SettingsScreen.kt` | Ayarlar görünümü; mevcut |
| `ui/viewmodel/SettingsViewModel.kt` | Ayarların UI durumu; yeni veya mevcut akış |
| `ui/store/ThemeStore.kt` | Tema saklama; mevcut |
| `data/local/datastore/AppPreferencesDataStore.kt` | Küçük uygulama ayarları; mevcut DataStore yapısı incelenerek |
| `domain/preferences/AppPreferences.kt` | Ayar modeli; yeni |

### 3.12 Yedekleme ve Geri Yükleme

**Amaç:** Kullanıcının kendi verisini dışa aktarabilmesi ve güvenli biçimde geri yükleyebilmesi.

**Ekran içeriği**
- JSON yedeği dışa aktar.
- Dosya seçerek içe aktar.
- Dosya sürümü, profil sayısı, kayıt sayısı ve değişiklik önizlemesi.
- MERGE veya REPLACE_ALL seçimi.
- Üzerine yazma öncesi açık kullanıcı onayı.
- İşlem sonucu ve hata açıklaması.

**Dosyalar**

| Dosya | Sorumluluk |
|---|---|
| `ui/screens/BackupScreen.kt` | Yedekleme ekranı; mevcut |
| `ui/contract/AndroidBackupGateway.kt` | UI/yedekleme servis sınırı; mevcut |
| `data/backup/BackupFileGateway.kt` | Android Storage Access Framework dosya erişimi; mevcut |
| `data/backup/JsonBackupService.kt` | Önizleme, doğrulama, import/export ve rollback; mevcut |
| `data/local/backup/CinethosBackupCodec.kt` | JSON v1–v4 codec; mevcut |
| `data/local/backup/CinethosBackupRepository.kt` | Room transaction ile yedek uygulama |
| `data/local/dao/CinethosDao.kt` | Atomik import ve doğrulama sorguları |
| `ui/model/BackupUiState.kt` | Önizleme ve işlem durumu; yeni |

**Kabul ölçütü:** İçe aktarma önizleme olmadan yazmamalı. REPLACE_ALL açık onay gerektirmeli. Hata halinde eski veri korunmalı. Başarı bildirimi ancak Room readback doğrulamasından sonra gösterilmeli. v1–v4 uyumluluğu korunmalı.

---

## 4. Ortak bileşen ve tasarım sistemi dosyaları

| Dosya | Sorumluluk |
|---|---|
| `ui/theme/Theme.kt` | Açık/koyu tema; mevcut |
| `ui/theme/Tokens.kt` | Renk, boşluk, radius, poster ve dokunma token'ları; mevcut |
| `ui/components/Components.kt` | Ortak bileşenlerin dışa açılan yüzeyi; mevcut |
| `ui/components/PosterCard.kt` | Poster kartı; mevcut bileşenle tekilleştir |
| `ui/components/PosterRail.kt` | Yatay poster listesi; mevcut |
| `ui/components/MediaPosterGrid.kt` | Poster ızgarası; mevcut |
| `ui/components/StatePanel.kt` | Boş/yapılandırılmamış durum paneli; mevcut |
| `ui/components/ErrorPanel.kt` | Hata ve tekrar dene paneli; mevcut |
| `ui/components/FilterPill.kt` | Filtre chip'i; mevcut |
| `ui/components/StatusPill.kt` | İzleme durumu rozeti; mevcut |
| `ui/components/SectionHeader.kt` | Bölüm başlığı; mevcut |
| `ui/components/BrandMark.kt` | Marka işareti; mevcut |
| `ui/components/CinethosTopBar.kt` | Üst bar; mevcut |
| `ui/components/LoadingSkeleton.kt` | Yükleme iskeleti; yeni veya mevcut durum bileşenlerine ek |
| `ui/components/OfflineBanner.kt` | Çevrimdışı uyarısı; yeni veya mevcut bileşen |
| `ui/components/ConfirmActionDialog.kt` | Yıkıcı işlem onayı; yeni veya mevcut AlertDialog kullanımı |

Tasarım kuralları: 48dp minimum dokunma hedefi, 2:3 poster oranı, erişilebilir içerik açıklamaları, açık/koyu tema eşliği, 360dp küçük ekran ve 840dp geniş ekran kontrolü. Hareket azaltma tercihi dikkate alınmalı.

---

## 5. Veri, domain ve altyapı dosyaları

### 5.1 Uygulama başlangıcı

| Dosya | Sorumluluk |
|---|---|
| `CinethosApplication.kt` | Uygulama bağımlılıklarının kurulumu; mevcut |
| `MainActivity.kt` | Compose uygulamasını başlatma; mevcut |
| `core/di/AppContainer.kt` | Repository ve gateway bağımlılıklarını kurma; mevcut DI yaklaşımıyla uyumluysa |
| `core/time/IsoTime.kt` | Zaman/ISO dönüşümleri; mevcut |
| `core/result/AppResult.kt` | Ortak başarı/hata modeli; yeni veya mevcut hata sözleşmesi |

### 5.2 Yerel veri

| Dosya | Sorumluluk |
|---|---|
| `data/local/CinethosDatabase.kt` | Room veritabanı ve migration kaydı; mevcut |
| `data/local/dao/CinethosDao.kt` | Temel DAO işlemleri; mevcut |
| `data/local/entity/ProfileEntity.kt` | Profil tablosu; mevcut |
| `data/local/entity/SavedItemEntity.kt` | Film/dizi kullanıcı kaydı; mevcut |
| `data/local/entity/FavoriteActorEntity.kt` | Favori oyuncu; mevcut |
| `data/local/entity/TombstoneEntity.kt` | Silme işareti; mevcut |
| `data/local/entity/CatalogCacheEntity.kt` | Katalog önbelleği; mevcut |
| `data/local/entity/CinemaKunyeEntity.kt` | Ortak katalog/ek veri; mevcut |
| `data/local/entity/DocumentMetadataEntity.kt` | Aktif profil ve belge metadata'sı; mevcut |
| `data/local/migration/DatabaseMigrations.kt` | Sürümlü Room migration'ları; yeni dosyaya ayrıştırılabilir |

Room tek kullanıcı verisi kaynağı olmalı. UI DAO'ya doğrudan erişmemeli. Destructive migration kullanılmamalı. Her profil kapsamlı kayıt sorgusu profil kimliğiyle sınırlandırılmalı.

### 5.3 TMDB ve görseller

| Dosya | Sorumluluk |
|---|---|
| `core/network/TmdbApi.kt` | HTTP istekleri; mevcut |
| `core/network/TmdbConfig.kt` | API yapılandırması; mevcut |
| `core/network/TmdbDtos.kt` | TMDB DTO'ları; mevcut |
| `core/network/TmdbMapper.kt` | DTO → domain/UI dönüşümü; mevcut |
| `core/network/CatalogError.kt` | Çevrimdışı, yapılandırılmamış, rate-limit ve servis hataları; mevcut |
| `data/repository/TmdbCatalogRepository.kt` | Katalog, detay, arama ve sayfalama; mevcut |
| `data/local/entity/CatalogCacheEntity.kt` | Yerel katalog cache; mevcut |
| `data/repository/ImageCachePolicy.kt` | Poster/backdrop cache ve görsel URL politikası; yeni veya Coil yapılandırmasına ek |

TMDB anahtarı APK içine güvenli kabul edilerek gömülmemeli. Dağıtımda güvenli proxy veya açıkça tasarlanmış anahtar koruma modeli gereklidir. Ağ yokken yerel kütüphane ve önbellek çalışmaya devam etmeli.

### 5.4 Domain / iş kuralları

Domain katmanı ekranlardan bağımsız olmalı. Önerilen temel alanlar:

- `domain/model/Catalog.kt` — film/dizi ve katalog modelleri.
- `domain/model/MediaIdentity.kt` — medya türü + ID kimliği.
- `domain/library/*` — izleme durumu, sıralama, duplicate, tombstone.
- `domain/profile/*` — profil, dashboard ve istatistikler.
- `domain/sync/*` — senkronizasyon sözleşmeleri, değişiklik takibi, çatışma çözümü ve tombstone kuralları.
- `domain/recommendation/*` — V3 zevk profili, sinyal ağırlıkları, oyuncu etkisi, aday seçimi ve açıklama.
- `domain/series/*` — sezon/bölüm ilerlemesi, seri/evren ve izleme sırası.
- `domain/relationships/*` — içerik ilişkileri ve kanıtları.
- `domain/usecase/*` — ekranların çağırdığı iş akışları.

Aynı hesaplama iki farklı ekranda kopyalanmamalı. UI yalnızca use case/ViewModel sonucunu göstermeli.

---

## 6. Test dosyası planı

Her ekran için yalnızca “ekran açılıyor” testi yeterli değildir. Kullanıcı akışı, veri kalıcılığı, hata ve boş durumlar doğrulanmalıdır.

| Test alanı | Önerilen dosyalar |
|---|---|
| Navigasyon | `ui/navigation/NavigationUiTest.kt` |
| Ana Sayfa | `ui/screens/HomeScreenTest.kt`, `domain/profile/HomeDashboardTest.kt` |
| Keşfet | `ui/screens/DiscoverScreenTest.kt`, `ui/viewmodel/DiscoverViewModelTest.kt` |
| Öneri motoru | `domain/recommendation/RecommendationEngineV3Test.kt`, `ActorAffinityTest.kt`, `RecommendationExclusionsTest.kt`, `RecommendationExplainerTest.kt` |
| Kütüphane | `ui/screens/LibraryScreenTest.kt`, `domain/library/LibraryRulesTest.kt` |
| Detay | `ui/screens/DetailScreenTest.kt` |
| Arama | `ui/screens/SearchScreenTest.kt`, `data/repository/CatalogSearchTest.kt` |
| Zevkim | `domain/taste/TasteProfileTest.kt`, `ui/screens/TasteMapScreenTest.kt` |
| İlişkiler | `domain/relationships/RelationshipExplorerTest.kt`, `ui/screens/RelationshipsScreenTest.kt` |
| Seriler | `domain/series/SeriesCoverageTest.kt`, `ui/screens/SeriesScreenTest.kt` |
| İşlem Merkezi | `data/operations/WorkManagerSchedulerTest.kt`, `ui/screens/OperationsScreenTest.kt` |
| Profil | `data/repository/ProfileIsolationTest.kt`, `ui/screens/ProfileScreenTest.kt` |
| Yedekleme | `data/backup/JsonBackupServiceTest.kt`, `data/local/backup/CinethosBackupRepositoryTest.kt` |
| Room | `data/local/CinethosDatabaseTest.kt`, her migration için migration testi |
| Supabase senkronizasyonu | `data/sync/ProfileSyncCoordinatorTest.kt`, `LibrarySyncWorkerTest.kt`, `SyncConflictResolverTest.kt`, RLS/erişim entegrasyon testleri |
| Erişilebilirlik/responsive | `ui/DesignSystemTest.kt`, `ui/ResponsiveLayoutTest.kt` |

Testlerde 360dp, 840dp+, açık/koyu tema, fontScale 1.3, çevrimdışı kullanım, uygulama yeniden başlatma ve birden fazla profil senaryoları bulunmalı. Canlı TMDB testleri ayrı raporlanmalı; atlanan testler başarılı sayılmamalı.

---

## 7. Mevcut dosya / yeni dosya / taşınmayacak dosya ayrımı

Her dosya envanterinde aşağıdaki etiketler kullanılacak:

- **MEVCUT — KORU:** Native dalda doğru sorumlulukla var; test/eksik davranış tamamlanır.
- **MEVCUT — GENİŞLET:** Var ama ürün kapsamını karşılamıyor.
- **YENİ:** Native karşılığı yok; yeni dosya açılması gerekiyor.
- **BİRLEŞTİR:** Aynı sorumluluğu yapan birden fazla dosya var; tek sahiplik belirlenir.
- **TAŞINMAZ:** React, DOM, CSS, Express, IndexedDB veya PWA'ya özel altyapı. Aynı işlev gerekiyorsa native karşılığı tasarlanır.
- **KARAR BEKLİYOR:** Ürün davranışı veya teknik tercih kullanıcı onayı gerektiriyor.

HTML kaynak dosyaları davranış referansı olarak tutulur; HTML dosyaları Kotlin'e kopyalanmaz. Sunucuya özel dosyalar Android istemciye taşınmaz.

---

## 8. Uygulama sırası önerisi

1. **Ana Sayfa dikey dilimi:** İlk arayüz yalnızca Ana Sayfa olur. Ana Sayfa'nın UI, ViewModel, state, domain/use case, gerekli Room tabloları/repository'leri, gerekli Supabase profil/kütüphane senkronizasyonu, hata/boş/yükleme durumları ve testleri uçtan uca tamamlanır.
2. **Ana Sayfa sağlamlaştırma:** uygulama yeniden başlatma, offline/online geçiş, senkronizasyon hatası, veri bütünlüğü, erişilebilirlik ve gerçek cihaz kontrolleri tamamlanır.
3. **Keşfet dikey dilimi:** yalnızca Keşfet için gereken katalog/API, ekran ve test altyapısı eklenir.
4. **İçerik Detayı ve Kütüphaneye ekleme dikey dilimi.**
5. **Kütüphanem dikey dilimi:** listeleme, filtreleme, izleme durumları ve senkronizasyon.
6. **Arama dikey dilimi.**
7. **Öneri V3 ve ardından Zevkim dikey dilimi.**
8. **İlişki Keşfi, Seriler ve Evrenler, İşlem Merkezi, Profil/Ayarlar/Yedekleme:** her biri ayrı ayrı planlanıp tamamlanır.
9. **Her dikey dilimde sürekli kalite:** birim/UI/integrasyon testleri, erişilebilirlik, responsive düzen ve gerçek cihaz doğrulaması.

Sıra, kullanıcı onayıyla güncellenebilir. Her yeni dilim başlamadan önce yalnızca o dilimin dosya listesi, bağımlılıkları, entegrasyon noktaları ve kabul ölçütleri hazırlanır.

---

## 9. Açık ürün kararları

Kodlamaya geçmeden önce aşağıdaki kararlar netleştirilmeli:

1. Ana navigasyonda Zevkim ayrı ana sekme mi olacak, yoksa Daha Fazla altında mı kalacak?
2. İlişki Keşfi, Seriler ve Evrenler ve İşlem Merkezi ilk sürümde tam özellikli mi olacak, yoksa sonraki aşamaya mı bırakılacak?
3. Ana Sayfa'daki Sana Özel öneri rafı kaç içerik gösterecek ve yenileme davranışı nasıl olacak?
4. Hatırlatmalar yalnızca uygulama içi mi olacak, Android bildirimleri de kullanılacak mı?
5. Kütüphane senkronizasyonunda eşzamanlı değişiklikler nasıl çözülecek (sunucu zamanı, sürüm/etag, alan bazlı birleştirme veya kullanıcıya seçim sunma)?
6. Supabase şemasında hangi kullanıcı verileri ayrı tablolarda tutulacak; RLS politikaları ve hesap silme/veri dışa aktarma akışları nasıl uygulanacak?
7. Supabase Free planının kota ve operasyon sınırlarına yaklaşınca hangi izleme/uyarı ve ölçekleme planı izlenecek? Ücretsiz planın güncel limitleri uygulama koduna sabit varsayım olarak gömülmemeli.

---

## 10. Onay ve çalışma protokolü

- Bu belge hedef mimari/ürün davranışı çıktısıdır; mevcut uygulamanın dosya envanteri ve tamamlanma kanıtı değildir.
- Bu belge hazırlanırken `Android_final` dışındaki hiçbir dal değiştirilmemiştir.
- Hiçbir PR merge edilmemiştir.
- Yeni kodlama/refactor adımlarında kapsam, etkilenecek dosyalar, testler ve riskler önceden raporlanır; onay gerektiren kapsamlar için kullanıcı onayı alınır.
- Mevcut Android_final Compose kaynakları doğrudan güncel uygulama tabanıdır. Diğer dallardaki kod otomatik devralınmaz; yalnızca açıkça seçilen davranış/teknik referanslar incelenir.
- Her geliştirme adımı önce inceleme, sonra değişiklik, test, rapor ve kullanıcı onayı sırasıyla yürütülür.
- Geliştirme ekran/modül bazında dikey dilimler halinde yapılır; ilk çalışan arayüz yalnızca Ana Sayfa'dır.
- Bir modülün dosyaları kendi sorumluluklarıyla tamamlanır. Başka modüllere ait dosyalar, o modülün geliştirme sırası gelmeden önceden oluşturulmaz.
- Ortak dosyalar yalnızca yeni modülün entegrasyonu için gerçekten gerektiğinde ve mümkün olan en küçük kapsamda değiştirilir; değişiklik etkisi ve regresyon testleri raporlanır.
- Alt navigasyona yalnızca tamamlanmış ve kullanılabilir ekran hedefleri eklenir.


---

## 1.6 Aşama 0 devamı — native veri modeli ve build yapılandırması (12 Aralık 2026)

Bu bölüm, salt okunur kaynak incelemesinde doğrulanan yeni bulguları kaydeder. Ayrıntılı dosya/alan analizi: [Aşama 0 Teknik Ek: Native Veri Modeli ve Build İncelemesi](ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md).

### Doğrulanan native teknik bulgular

- `ANDROID_NATIVE/android/app/build.gradle`: namespace/applicationId `app.cinethos.mobile`, compileSdk 35, minSdk 23, targetSdk 35, Java/JVM target 21; Compose, Navigation Compose, Room 2.6.1, DataStore 1.1.1 ve WorkManager 2.10.0 kullanılıyor.
- Gradle wrapper 8.11.1. `:app` yanında `:legacy-fixture` modülü bulunuyor; fixture modülünün release/upgrade test sınırı ayrıca doğrulanmalı.
- Manifest INTERNET izni içeriyor ve Android Auto Backup kapalı. Kullanıcı verisi için JSON backup akışı ayrı doğrulanmalı.
- Native Gradle bağımlılıklarında Supabase istemcisi veya native Auth/profile/library/sync katmanı görünmüyor. Supabase entegrasyonu yeni Kotlin altyapısı olarak tasarlanmalı.
- TMDB gizli anahtarını APK'ya gömmeme kararı korunmalı; native proxy/yapılandırılmamış katalog davranışı güvenlik referansı olarak alınmalı.
- Room veritabanı sürüm 2; Profile, SavedItem, FavoriteActor, Tombstone, CinemaKunye, DocumentMetadata ve CatalogCache entity'leri mevcut. Destructive migration yapılandırılmamış.
- `SavedItemEntity` bileşik anahtarı `profileId + mediaType + mediaId`; film ve dizi kimlikleri ayrışıyor. Profil FK'si mevcut.
- `ProfileEntity` tek profil garantisi sağlamıyor: profileId primary key olsa da birden fazla farklı profil satırı mümkün. DAO çoklu profil insert/upsert/list/count ve toplu silme API'leri sunuyor.
- Backup uygulaması en az bir profil şartı koyuyor ancak çok profilli yedeği kabul ediyor. Bu davranış tek profil ürün kuralına göre yeniden tasarlanmalı.
- Web TypeScript profil deposu profil tanımları, tercihler, film/dizi kayıtları, favori oyuncular ve silme işaretleri taşıyor. Tam TypeScript → Kotlin alan eşlemesi henüz tamamlanmadı.

### Mimari sonuç / yeni zorunluluklar

1. Tek profil kuralı yalnız UI'da değil, domain + repository + atomik Room transaction/DB invariant seviyesinde uygulanmalı; paralel profil oluşturma yarışı test edilmeli.
2. Profil yokken katalog salt okunur kullanılabilmeli; kişisel yazma işlemi açık profil oluşturma akışına yönlenmeli.
3. Çok profilli eski yedekler otomatik birleştirilmemeli veya sessizce düşürülmemeli. İçe aktarma önizlemesi ve kullanıcı kararı gereklidir.
4. Room local-first kaynak; Supabase profil/kütüphane bulut kopyasıdır. RLS, offline queue, idempotency, tombstone, conflict ve hesap değiştirme politikaları ayrıca tasarlanmalıdır.
5. Android_final için native Gradle/CI temeli belirlenirken applicationId, imza, mevcut kurulumdan yükseltme ve legacy data aktarımı birlikte doğrulanmalıdır.

**Durum:** Aşama 0 devam ediyor. Bu incelemede uygulama kodu, Gradle yapılandırması veya korunan dallar değiştirilmedi; build/test/cihaz doğrulaması çalıştırılmadı.


## 1.7 Aşama 0 devamı — TypeScript → Kotlin/Room veri sözleşmesi

Ayrıntılı alan eşleme ve fixture planı: [Aşama 0 Teknik Ek, Bölüm 10](ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md).

### Doğrulanan yeni bulgular
- Web kanonik veri tipleri `src/core/media/types.ts` içinde: `Profile`, `Preferences`, `SavedItem`, `FavoriteActorInfo`, `DataDocument`.
- Profil: id, name, createdAt, preferences, items, favoriteActors, deleted_keys ve demo işareti taşır.
- Tercihler: disliked, hidden, providers, mood, reminders, notified. `providers` kullanıcı tercihi olarak saklanabilir; ancak ürün kararımız gereği platform uygunluğu öneri algoritması puanına katılmayacak.
- SavedItem yalnızca film/dizi kimliği ve durumdan ibaret değil: 1–10 kişisel puan ve puan temizleme işareti, durum/puan/izleme zaman damgaları, sezon bazlı bölüm ilerlemesi, sırasız izlenen bölüm işaretleri, bölüm ilerleme zamanları, cast/crew ve katalog metadatası içeriyor.
- Native `SavedItemEntity` bu alanların bir kısmını kolonlarda, kalanını `payloadJson` içinde tutuyor. Bu round-trip koruması sağlar; typed Kotlin mapper ve gerçek yedek fixture testlerinin yerini tutmaz.
- Favorite actor kimliği actorId; ad tek başına kimlik değildir. Tombstone yapısı profileId + mediaKey + deletedAt olarak eşleşiyor.
- Web v4 yedeği çok profilli tam belge ve aktif profil kopyası taşır. Native codec v1–v3 tek profil ve v4 çok profil okuyabilir; yeni ürün ise yalnızca bir yerel profil tutacak.

### Mimari gereksinimler
1. Kotlin typed Preferences/SavedItem domain modelleri ve tek normalizasyon/mapper sınırı hazırlanmalı.
2. Dizi ilerlemesi sezon haritası, izlenen bölüm işaretleri ve zaman damgalarıyla korunmalı; yalnız toplam bölüm sayısına indirgenmemeli.
3. Bilinçli puan silme ile hiç puan verilmemiş olma ayrıştırılmalı.
4. **Önceki öneri — geçersiz:** Çok profilli v4 yedek içe aktarımında profil seçimi önerilmişti. Kullanıcının sonraki kapsam kararıyla bu özel akış kapsam dışına çıkarıldı; uygulanmayacak.
5. Yeni export tek profil içerse de v4 sözleşmesini koruyabilir; eski okuyucularla uyumluluğu fixture testleriyle doğrulanmalı.
6. Eski alan backfill ve medya anahtarı normalizasyonu gerçek TypeScript fixture'larıyla parity testine alınmalı.

**Durum:** Aşama 0 sürüyor; bu çalışma yalnızca dokümantasyon güncellemesidir.


## 1.8 Aşama 0 devamı — mevcut Supabase/web senkronizasyon denetimi

Ayrıntılı bulgu ve risk kaydı: [Aşama 0 Teknik Ek, Bölüm 11](ANDROID_FINAL_STAGE0_DATA_ARCHITECTURE.md).

Depoda `master/supabase/schema.sql` ve web tarafında `src/cloud/*` altında mevcut Supabase tasarımı bulundu. Bu kod Android'e taşınmayacak; native veri sözleşmesi için referans olarak denetlendi.

### Olumlu bulunanlar
- RLS ve FORCE ROW LEVEL SECURITY ile `auth.uid() = user_id` sahiplik politikaları.
- İstemcide service-role anahtarını reddetme ve kullanıcı kimliğini oturumdan türetme.
- Tombstone ile silme, deterministik kayıt kimliği ve idempotent yazma hedefi.
- Çakışmayı kullanıcıya gösterme, offline retry ve Room benzeri local-first yaklaşıma uygun veri akışı.

### Native hedefe taşınmadan önce çözülmesi gereken riskler
1. Mevcut tabloda `id` global primary key, fakat kayıt kimliği user_id içermiyor. Native hedefte `(user_id, id)` benzersizliği ve aynı conflict target ile upsert gerekir.
2. Web upsert'i beklenen revision'ı atomik karşılaştırmıyor; pull ile push arasındaki eşzamanlı yazma yarışında veri ezilebilir. Sunucu tarafı compare-and-swap/revision kontrolü gerekir.
3. Tombstone üstünlüğü cihaz saatleriyle kıyaslanıyor; saat sapması veri kaybı yaratabilir. Silme/düzenleme çift taraflı değişiminde kullanıcı kararı ve sunucu revision'ı esas alınmalı.
4. Pull tüm kayıtları tek istekte alıyor; sayfalama/cursor ve checkpoint atomikliği yok. Büyük kütüphaneler için sayfalı ilk indirme ve cursor tabanlı artımlı pull gerekir.
5. Web senkronizasyon eşlemesi bulutta gördüğü her profileId için profil oluşturabiliyor. Android tek profil kuralı nedeniyle RPC yalnızca hesaba ait tek profil kaydını ve o profile bağlı item kayıtlarını kabul etmeli; çok profilli hesap envanteri seçme/dönüştürme akışı yapılmayacak. Desteklenmeyen çok profilli bulut durumu güvenli biçimde reddedilip kullanıcıya açıklanmalı.
6. Web localStorage token saklama yaklaşımı Android'e taşınmayacak; Android Keystore korumalı oturum depolaması kullanılmalı.
7. Hesap silme RPC'si yüksek etkili işlem olarak canlı güvenlik, yeniden kimlik doğrulama ve oturum geçersizleştirme testlerinden geçmeli.

**Durum:** Bu bulgular tasarım gereksinimidir; canlı Supabase migration'ı uygulanmadı ve native kod yazılmadı.


## 1.9 Aşama 0 devamı — native Supabase hedef sözleşmesi

Native Supabase hedef veri/senkronizasyon taslağı hazırlandı: [ANDROID_FINAL_SUPABASE_DATA_SYNC_DESIGN.md](ANDROID_FINAL_SUPABASE_DATA_SYNC_DESIGN.md).

Kesinleştirilen ürün kapsamı: Android tek yerel profil ve hesap başına tek profil kaydı. Çok profilli bulut/yedek içe aktarma, profil seçimi ve dönüştürme Aşama 0 kapsamı dışındadır; bu başlık için ayrı akış tasarlanmayacaktır.

Native hedefin ana kararları:
- `cloud_records` kullanıcı kapsamlı `PRIMARY KEY (user_id, id)` ve `UNIQUE(user_id, profile_id, kind, record_key)`.
- Blind upsert yerine sunucu tarafı revision compare-and-swap RPC.
- Tombstone ve conflict çözümünde cihaz saatine göre otomatik karar yok.
- Sayfalı ilk pull, server sequence high-water mark ve Room transaction ile atomik checkpoint.
- Room outbox + WorkManager retry; logout Room verisini silmez.
- Keystore korumalı refresh token.
- Supabase Kotlin v4 şu an alpha ve Android min SDK 26 gerektirdiğinden mevcut minSdk 23 için doğrudan sabitlenmedi; kararlı 3.x adayının sürüm matrisi kodlama öncesi doğrulanacak.

Bu taslak henüz uygulanmadı. Canlı Supabase migration'ı veya Android kod değişikliği yapılmadı.


### 1.10 Aşama 0 devamı — teknik ek

Aşama 0 migration, CAS RPC, Room outbox, SDK/Keystore ve CI bulguları için tek kaynak: [ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md](ANDROID_FINAL_STAGE0_SUPABASE_MIGRATION_OUTBOX.md).


## Son kapsam kararı — tek yerel profil ve yedek kapsamı

Kullanıcı kararıyla tek yerel profil hedefi geçerlidir. Çok profilli yedeklerin özel dönüştürme/taşıma akışı önemli değildir ve bu konuya ek çalışma ayrılmayacaktır.

Bu karar tek profilin Room/domain seviyesinde zorunlu olmasını değiştirmez. Eski çok profilli backup/cloud hesapları için yeni seçim, birleştirme veya dönüştürme akışı tasarlanmayacaktır. Referans uygulama dosyaları kendi dallarında kalır; Android_final dalına kopyalanmaz.

## 2027-01-01 — Shared responsive layout and token note

The post-audit UI package adds `core/designsystem/CinethosLayout.kt` as the shared responsive helper (`CinethosLayout`, `CinethosLayoutInfo`, `CinethosWindowClass`, `resolveCinethosLayoutInfo`, `rememberCinethosLayoutInfo`, `CinethosResponsiveRoot`) and extends `CinethosTheme.kt` with semantic typography/shape/spacing role aliases plus `CinethosMaterialTypography`. Screens use these shared helpers/tokens rather than local breakpoints and direct `fontSize` constants; no target architecture files were split or moved. Validated code commit `fa953da707a510fde665f3ed50b98a157ea22f33`, [CI Run 53194515983](https://github.com/SiriusBrahim/Cinethos/actions/runs/53194515983) (JVM and Compose UI emulator passed; Native Home APK skipped manual). Physical-device/TalkBack and screenshot-based Light/Dark/OLED visual verification remain open.


Bu bölüm, uygulama bilgi mimarisi ve kabul paketi notlarında 2027-01-02 doğrulamasını günceller.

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
