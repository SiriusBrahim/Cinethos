# Cinethos — Yol Haritası (ANDROID_NATIVE)

Tarih: 2026-12-29 · Ayrıntılı denetim: `docs/TECHNICAL_AUDIT.md`

Bu dosya sıralı geliştirme planını özetler. Ayrıntılı modül durumları ve HTML
parity maddeleri `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md` içindedir;
burada yalnız sonraki aşamalar ve engeller özetlenir.

## Durum anahtarı

- **DONE:** tamamlandı ve doğrulandı.
- **PARTIAL:** bir kısmı doğrulandı, kalan var.
- **NOT RUN:** bu turda çalıştırılmadı.
- **BLOCKED:** dış sistem/yetki/erişim nedeniyle ilerleyemez.
- **PLANNED:** teknik hazırlığı yapıldı, uygulama bekliyor.

## Aşama 0 — Bu turda kapanan işler (DONE)

| İş | Durum | Kanıt |
| --- | --- | --- |
| Proxy handler parity (ortak limiter, status kotası, `_vercel_share`) | DONE | `f6b590d`, 5 yeni test |
| Upstream redirect engeli (`redirect: 'manual'`) | DONE | `f6b590d`, test |
| Android coroutine iptal yayılımı | DONE | `0fe43b1`, Robolectric testi |
| Standalone proxy temiz kurulum + audit + handler import | DONE | `ci.yml`, yerel `npm ci` |
| Dinamik/çift kopya drift koruması | DONE | `tmdb-proxy-round22.3-parity.test.mjs` |
| İstenen denetim/hazırlık dokümanları | DONE | `docs/*.md` |
| Yinelenen `coil-compose` bağımlılığı | DONE | `0fe43b1` |

## Aşama 1 — Yayın öncesi dış adımlar (BLOCKED)

| İş | Durum | Bağımlılık |
| --- | --- | --- |
| Vercel Production `TMDB_API_KEY` | BLOCKED | Kullanıcı paneli |
| Mobilin erişebileceği HTTPS proxy adresi (SSO/Protection kararı) | BLOCKED | Kullanıcı paneli |
| GitHub `TMDB_PROXY_BASE_URL` | BLOCKED | İlk iki madde |
| Vercel Firewall/WAF IP sınırı | BLOCKED | Kullanıcı paneli |
| Canlı `check-tmdb-proxy.mjs` çıkış 0 | BLOCKED | Yukarıdakiler |
| Android canlı test + cihaz/emülatör akışı | BLOCKED / NOT RUN | Proxy adresi + cihaz |

Ayrıntı ve 9 alanlı hazırlık: `docs/BLOCKED_EXTERNAL_TASKS.md`.

## Aşama 2 — Küçük kod kalitesi (P2-4/P2-5/P2-6 DONE; P3 PLANNED)

1. **DONE (Round 22.4):** P2-4 cooperative cancellation (`enqueue` +
   `suspendCancellableCoroutine` + `Call.cancel()`).
2. **DONE (Round 22.4):** P2-5 Android 4 MiB akışlı yanıt gövdesi sınırı
   (`CatalogError.ResponseTooLarge`).
3. **DONE (Round 22.4):** P2-6 `TmdbCatalogGateway`/UI suspend `runCatching`
   yerine `runSuspendCatching`.
4. **PLANNED:** P3-1 `maintenance.yml` push kapsamı (ANDROID_NATIVE) kararı.
5. **PLANNED:** P3-2 Vercel/Express env sıfır davranışı için tek normalizasyon
   yardımcısı.

Her biri en az bir gerileme testiyle yapılır; mevcut testler gevşetilmez.

## Aşama 3 — Üretim seviyesi proxy (PARTIAL; Redis/Upstash BLOCKED)

1. **DONE (Round 22.4):** `RateLimitStore` portu + `InMemoryRateLimitStore`
   sarmalayıcısı + fail-closed 503 sözleşmesi.
2. **DONE (Round 22.4):** Sözleşme testleri (`tests/tmdb-proxy-round22.4-rate-limit-store.test.mjs`);
   gerçek uzak adaptör testi adaptör eklenince koşulacak.
3. **BLOCKED:** Kullanıcı onayı ve hesap sağlanırsa Redis/Upstash adaptörü
   (atomik sayaç, IP özeti, zaman aşımı, fail-closed politikası).
4. **DONE (ayna) / PLANNED (tek paket):** Proxy kaynağı `scripts/sync-tmdb-proxy.mjs`
   ile aynalanır; fiziksel tek paket refaktörü yapılmadı.

Spec: `docs/TECHNICAL_AUDIT.md` §6.A, §10; `docs/PRODUCTION_READINESS.md` §2.

## Aşama 4 — Android zenginleştirme, performans, gözlemlenebilirlik (PARTIAL)

1. **DONE (sentetik):** `RecommendationMetrics` + 4 profilli altın fixture;
   `isLoved` düzeltmesi; detay paralel okuma. **BLOCKED:** Faz 5 gerçek TMDB
   ile 500/500 aday ölçümü ve HTML↔Android korelasyonu (Aşama 1 sonrası).
2. **NOT RUN:** Performans ölçümleri (büyük liste, poster cache, gereksiz
   istek, JSON parse, recomposition) — ölçüm olmadan iddia yok.
3. **DONE (kod + test):** PII'siz `CatalogDiagnosticEvent`/sink; varsayılan
   no-op; harici izleme servisi eklenmedi. Proxy tarafında güvenli hata
   sınıfı logu zaten mevcut.
4. **PLANNED:** Gerçek cihazda TalkBack/büyük yazı/rotasyon ve canlı akış
   doğrulaması.

Spec: `docs/TECHNICAL_AUDIT.md` §6.C–E, §10; `docs/RECOMMENDATION_ENGINE.md`;
`docs/PRODUCTION_READINESS.md`.

## Aşama 5 — Mağaza / dağıtım (BLOCKED, isteğe bağlı)

- Release imzalama, AAB, Play Console iç test → kapalı test → üretim.
- Gizlilik politikası, mağaza görselleri, alan adı/DNS (isteğe bağlı).

## Ayrı sahiplik — PR #71 / `master` (BLOCKED)

- `master` kaynaklı `CinethosExploreViewModel.kt:27` Kotlin kaçış hatası
  düzeltilmeden PR #71 merge-ref Android işleri yeşile dönmez. Bu dalda
  düzeltilmedi; ayrı sahiplikte ele alınmalı.
