# Cinethos — Mimari Özet (ANDROID_NATIVE)

Tarih: 2026-12-29 · Dal: `ANDROID_NATIVE`

Bu dosya güncel mimarinin hızlı haritasıdır. Ayrıntılı tarihsel denetim ve
mimari kararlar için kökteki `ARCHITECTURE.md`, `docs/audits/`,
`docs/ANDROID_NATIVE_MIGRATION_PLAN.md` ve
`docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md` belgelerine bakın.

## 1. Katmanlar

### Android istemcisi (`android/`)

- **UI (Jetpack Compose):** ekranlar ve navigasyon; `ui/screens`, `ui/model`,
  `ui/contract`. Tasarım sistemi `docs/ANDROID_NATIVE_DESIGN_SYSTEM_MAP.md`.
- **Durum yönetimi:** `androidx.lifecycle` ViewModel + `SavedStateHandle`;
  seçim, sayfa ve yükleme/boş/hata durumları süreç ölümüne dayanıklıdır
  (kapsam `docs/ANDROID_TEST_APK_SIGNING.md` ve parity matrisinde izlenir).
- **Domain:** `domain/model`, `domain/library`, `domain/recommendation`
  (motor V3, `LovedSimilarity`, `CandidateEnricher`, `CandidatePoolCollector`,
  `RecommendationSelector`, `SurfacedStore`), `domain/usecase`.
- **Veri:** `data/local` (Room: `CinethosDao`, şemalar, migration, backup),
  `data/repository` (`CinethosLocalRepository`, `TmdbCatalogRepository`),
  `data/migration` (eski WebView deposundan göç).
- **Ağ:** `core/network` — `TmdbConfig` (tek yapılandırma girişi, katı HTTPS),
  `TmdbApi` (OkHttp, yönlendirme izlemez, kimlik göndermez), `TmdbMapper`
  (DTO → domain), `CatalogError`/`CatalogException`/`CatalogResult`.
- **Yerel öncelik (local-first):** kullanıcı kütüphanesi, profiller, tercih ve
  zevk verileri cihazda Room/DataStore'da tutulur; uzak TMDB verisi yalnız
  katalog araması/keşfi/detayı içindir ve 7 gün TTL'li public cache'e yazılır.

### Sunucu (`src/server/`, `server.ts`)

- Node.js + Express uygulaması (`src/server/app.ts`): kişisel veri API'leri,
  yedekleme, GitHub senkronizasyonu, arka plan görevleri, içerik/zevk modülleri.
- **TMDB proxy modülü** (`src/server/tmdb-proxy.ts`): allowlist'li uçlar,
  upstream cache, in-flight paylaşımı, hata redaksiyonu, görsel proxy.
- **Güvenlik modülü** (`src/server/security.ts`): CSP, origin/token middleware,
  Express `trust proxy` semantiği, güvenilir istemci IP'si, kayan pencere
  hız sınırı.
- Proxy, ana uygulamadan bağımsız olarak API-only bir Vercel function'ı
  (`api/[...path].ts`) ve bağımsız `tmdb-proxy-service/` paketi olarak da
  çalışabilir.

### Dağıtım ve CI (`.github/workflows/`)

- `ci.yml`: lint/typecheck, birim testleri, taste testleri, production build,
  production smoke, privacy/secret gate, dependency audit, standalone proxy
  temiz kurulum + audit + handler import, Playwright E2E.
- `android.yml`: debug APK, Android lint, Room şema kontrolü, APK/DEX sır
  taraması, Robolectric testleri, koşullu canlı proxy testi, APK yayını.
- `android-emulator.yml`: gerçek WebView instrumentation ve legacy upgrade
  fixture işleri (push `ANDROID_NATIVE` / PR `android/**`).
- `tmdb-live.yml`: dağıtılmış proxy sözleşme kontrolü; adres yoksa dürüst
  `SKIPPED / NOT CONFIGURED`.
- `maintenance.yml`: salt okunur bakım analizi.

## 2. Veri akışı — TMDB

```
Compose ekranı
  → ViewModel (SavedStateHandle)
    → TmdbCatalogGateway (ekran durumları, hata eşleme)
      → TmdbCatalogRepository (cache, stale fallback, iptal yayılımı)
        → TmdbApi (OkHttp; HTTPS; redirect kapalı; api_key YOK)
          → [ /api/tmdb?path=... ]  (HTTPS proxy)
            → tmdb-proxy.ts (allowlist, rate limit, cache, redirect manual)
              → https://api.themoviedb.org/3/... (api_key sunucuda eklenir)
        → Room CatalogCacheEntity (başarılı yanıt; 7 gün prune)
```

Kullanıcı verisi (kütüphane, profil, zevk, cooldown, tombstone) bu akıştan
bağımsızdır ve cihazda kalır. Sunucuya yalnız kullanıcı isteğiyle yedek/senkron
gider; TMDB proxy'si kişisel veri saklamaz.

## 3. Güven sınırları

1. **İstemci ↔ proxy:** istemci güvenilmez; yalnız HTTPS, kimlik yok, istek
   parametreleri allowlist'ten geçer. Proxy anahtarı APK'da yoktur.
2. **Proxy ↔ TMDB:** hedef host sabit `https://api.themoviedb.org/3`; görsel
   hostları sabit; upstream redirect izlenmez; yanıt boyutu/zaman aşımı sınırlı.
3. **Proxy ↔ istemci IP:** Vercel handler'lar yalnız platform IP başlıklarına
   güvenir; genel Express yolu `trust proxy` ayarına/soket adresine göre çalışır.
4. **Yerel sunucu ↔ kullanıcı:** loopback dışına bağlanınca token zorunluluğu;
   origin guard; gövde boyutu sınırı; CSP; `allowBackup=false`.
5. **CI ↔ sırlar:** `TMDB_API_KEY` yalnız sunucuda; APK BuildConfig'inde yalnız
   adres ve bayrak; DEX taraması ve privacy gate CI'da.

## 4. Önemli kararlar

| Karar | Kaynak |
| --- | --- |
| TMDB anahtarı APK'ya girmez; istemci proxy-only | `docs/ANDROID_NATIVE_TMDB_CREDENTIAL_ADR.md` |
| Proxy ayrı Vercel function + standalone paket | `docs/ANDROID_NATIVE_TMDB_DIRECT_AND_VERCEL.md` |
| İstemci IP güven sınırı ve `trust proxy` | `docs/SECURITY.md`, `TMDB_PROXY.md` |
| Mobil erişim mimarisi A/B/C ve öneri | `docs/ANDROID_NATIVE_PROXY_SECURITY_REVIEW.md` §4 |
| Veri sahipliği, tombstone, birleştirme | `docs/audits/phase3-data-integrity-audit.md`, `docs/architecture/DATA_MERGE_POLICY.md` |
| Öneri motoru ve Faz 5 | `docs/mia/faz6-oneri-yoneticisi.md`, `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md` |

## 5. Bilinen sınırlar

- Canlı TMDB/Android zinciri bu turda doğrulanmadı (**BLOCKED**).
- Hız sınırı instance başına bellekte; küresel kota yok (**PLANNED**).
- Proxy kaynağı iki pakette aynı içerikle kopya; parity testi korur, tek
  kaynak değildir (**PLANNED**).
- PR #71 merge-ref derleme hatası `master` kaynaklıdır (**BLOCKED**).
