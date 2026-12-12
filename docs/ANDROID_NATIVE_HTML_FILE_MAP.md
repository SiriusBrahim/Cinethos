# Cinethos HTML → Android Native FILE_MAP

**Baseline:** HTML `master@051a746068169f27ffad69e705b6c6e2ab81c59e`; Android `ANDROID_NATIVE@8307233bc9a9e55de013fb5b81af1a8e3fb3c31a`.  
**Amaç:** HTML istemci dosyalarının Android'de karşılanacak sorumluluklarını, mevcut native dosyaları ve aktarım kararını tekilleştirmek. Dosya varlığı parity kanıtı değildir.

## Sınıflandırma

- **NATIVE_PORT:** İş kuralı veya kullanıcı davranışı Kotlin/Compose ile yeniden uygulanmalı.
- **NATIVE_ADAPTER:** Web API/IndexedDB/LocalStorage gibi altyapı Android platform adaptörüyle değiştirilir.
- **NATIVE_DOMAIN:** Saf iş mantığı domain katmanında yeniden uygulanmalı.
- **SERVER_ONLY:** Sunucuya özgü; Android istemciye taşınmaz. Gerekirse yalnızca güvenli API sözleşmesi tüketilir.
- **PLATFORM_REPLACEMENT:** Web DOM/CSS/PWA/React lifecycle davranışının native platform karşılığı.
- **REVIEW:** Tam sınıflandırma için davranış/bağımlılık fixture incelemesi sürüyor.

## A. Daha önce eşlemesiz bildirilen dokuz HTML istemci dosyası

| HTML kaynak | Gerçek sorumluluk (kaynak başlığı/ithalatları) | Android hedef / mevcut karşılık | Sınıf | Karar / kabul |
|---|---|---|---|---|
| `src/app/persistence/local-write-scheduler.ts` | Debounce, sıralı local write, flush ve yazma hata raporu | Room transaction/Flow; `CinethosLocalRepository.kt` | NATIVE_ADAPTER | Browser timer/storage scheduler birebir taşınmaz. Room yazma atomikliği ve lifecycle dayanıklılığı test edilir. |
| `src/app/persistence/persistence-plan.ts` | LocalStorage key/value yazma planı, quota ve dirty-state kararı | Room DAO/repository, backup codec | NATIVE_ADAPTER | LocalStorage planı taşınmaz; kullanıcı verisi alanları ve hata/rollback semantiği kayıpsız eşlenir. |
| `src/app/persistence/remote-document-merge.ts` | Remote document merge + React state/ref uygulama + taste state yükleme | Native local-first repository; gelecekte cloud repository/use case | REVIEW / SERVER_CONTRACT | React state uygulama kısmı taşınmaz. Remote merge yalnızca bulut özelliği kararlaştırılıp sözleşmesi tanımlandığında native domain/use case olarak ele alınır; Supabase henüz uygulanmadı diye güvenlik açığı yazılmaz. |
| `src/app/persistence/use-app-persistence.ts` | React hook autosave, dirty flags, profile persistence ve scheduler | Room repository + lifecycle-aware ViewModel/Flow | PLATFORM_REPLACEMENT | React hook taşınmaz; Room kalıcılığı ve process recreation davranışı test edilir. |
| `src/app/profile/profile-coordinator.ts` | Aktif profil snapshot, profil oluşturma/değiştirme ve kimlik normalizasyonu | `CinethosLocalRepository.kt`, `ProfileEntity`, `CinethosDao.kt`, `ProfileScreen.kt` | NATIVE_DOMAIN | Profil değişimi ve outgoing snapshot semantiği tek native use case/repository içinde doğrulanır; aktif profil için A3 kanonik kaynak kararı uygulanır. |
| `src/core/ports/api-port.ts` | Core için HTTP fetch portu; retry ve API adaptör kaydı | `TmdbApi.kt`, `TmdbCatalogRepository.kt`, `CatalogGateway` | NATIVE_ADAPTER | Request/response portu Kotlin network gateway ile karşılanır; auth/secret politikası A9'a bağlıdır. |
| `src/core/ports/encoding-port.ts` | Relationship feature encoding resolver portu | Mevcut native eşdeğer yok | NATIVE_DOMAIN | Encoding ve cache sözleşmesi Zevk/İlişki domain aktarımı sırasında tanımlanmalı; HTML encoder çıktıları fixture olarak referans alınmalı. |
| `src/core/ports/kv-store-port.ts` | Core için IndexedDB/idb-keyval key-value portu | Room DAO / metadata / catalog cache | NATIVE_ADAPTER | IndexedDB store isimleri taşınmaz; kalıcı verinin sahibi ve saklama süresi alan bazında eşlenir. |
| `src/core/ports/series-catalog-port.ts` | Relationship engine için senkron series catalog read portu | Mevcut native series catalog yok | NATIVE_DOMAIN | Seri/evren modeli ve ilişki grafiği bağımlılığı Faz 9–10 kapsamında tasarlanır; server-only storage kodu taşınmaz. |

## B. HTML modül registry → Android route eşlemesi

| HTML ModuleId | HTML route/hash | Android route/screen mevcut mu? | Durum | Hedef |
|---|---|---|---|---|
| `home` | `#/home` | `home` / HomeScreen | YARIM | dashboard parity |
| `discover` | `#/discover` | `discover` / DiscoverScreen | YARIM | candidate/filter parity |
| `list` | `#/list` | `library` / LibraryScreen | YARIM | route alias + state parity |
| `taste-map` | `#/taste-map` | Yok; ProfileScreen bazı özetler içeriyor | EKSİK | Taste Map native module |
| `relationships` | `#/relationships` | Yok | EKSİK | Relationship Explorer native module |
| `series` | `#/series` | Yok | EKSİK | Series/Universes native module |
| `operations` | `#/operations` | Yok | EKSİK | Operations native module |
| (hub) | `MOBILE_OVERFLOW_ITEMS` | `more` / MoreScreen | TAMAMLANDI (kabuk) | Hub; planlı modüller "Yakında" olarak listelenir |
| (roadmap §6 alt hedefi) | `#/series` içinde sezon takvimi | `season-calendar` kaydı, ekran yok | EKSİK | Faz 10 |

HTML registry'de Profil ve Ayarlar birincil modül değildir; bunlar kabuk pencereleri/sistem alanlarıdır. Native Profile/Settings rotalarının bulunması bu yedi modülün parity'sini tek başına karşılamaz.

Android tarafında registry karşılığı `ui/navigation/ModuleRegistry.kt` dosyasıdır; kimlikler HTML ile birebir aynıdır (`season-calendar` yalnız yol haritası §6 alt hedefi olarak eklenmiştir). Her modül `AVAILABLE`/`PLANNED` durumu taşır; `PLANNED` olanlar `MoreScreen` içinde tıklanamaz "Yakında" satırı olarak görünür, boş ekran açılmaz.

Faz 3 kabuk dosyaları: `ui/theme/Tokens.kt`, `ui/navigation/ModuleRegistry.kt`, `ui/screens/MoreScreen.kt`; token eşlemesi `docs/ANDROID_NATIVE_DESIGN_SYSTEM_MAP.md`.

## C. Server-only ve doğrudan taşınmayan alanlar

Aşağıdakiler Android istemciye kaynak dosyası olarak taşınmaz:

- `src/server/persistence/**`
- `src/server/persistent-store/**`
- Express route, server lifecycle, server filesystem, server SQLite, server GitHub credential/sync yönetimi.
- React hooks, DOM, CSS, PWA install ve browser visibility/lifecycle API'leri doğrudan taşınmaz; yalnızca kullanıcıya dönük davranışları native karşılıkla sağlanır.

## D. Kritik domain eşleme grupları (sonraki fazlarda genişletilecek)

| HTML domain grubu | Android hedef | Bağlı faz | Zorunlu karşılaştırma |
|---|---|---|---|
| media types, normalize, keys, saved index, effective state | Room entities/DAO + domain model/library | 1 | JSON round-trip, profile/media key, hidden/disliked, tombstone |
| library actions, duplicate, merge | Local repository/use cases | 1–2 | save/update/remove/merge/rollback |
| recommendation scoring/pipeline/candidate pool | domain/recommendation | 5 | feature values, score components, ranking, top-N overlap |
| taste signals/evidence/ring lifecycle | domain/taste + Room | 7–8 | metric, confidence, evidence, ring lifecycle |
| relationship semantics/graph/encoding | domain/relationship | 9 | nodes, edges, confidence, provenance |
| series types/seeds/progress | domain/series | 6, 10 | universe membership, order, season/episode progress |
| operations/background task | domain/operations + WorkManager | 11 | queue state, retry/cancel, idempotency |

## E. Envanter notları

1. Bu dosya HTML kaynaklarının tamamının satır satır davranış analizi değildir; her faz kendi kaynak kümesini derinlemesine inceler.
2. `src/server/persistence/**` ve `src/server/persistent-store/**` server-only kalır.
3. HTML dosyasının Android karşılığı bulunmaması otomatik olarak aynı dosya yapısını yaratmayı gerektirmez; sorumluluk mevcut native mimaride doğru katmana yerleştirilir.
4. Bir satırın TAMAMLANDI sayılması için aynı fixture ile HTML/Android davranış testi zorunludur.
