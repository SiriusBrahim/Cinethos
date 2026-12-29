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

## Aşama 2 — Küçük kod kalitesi (PLANNED, çevrimdışı testli)

1. P2-4: OkHttp çağrısında cooperative cancellation (`enqueue` +
   `suspendCancellableCoroutine`).
2. P2-5: Android yanıt gövdesi boyut sınırı.
3. P2-6: `TmdbCatalogGateway` içindeki suspend `runCatching` iptal kaçışları.
4. P3-1: `maintenance.yml` push kapsamı (ANDROID_NATIVE) kararı.
5. P3-2: Vercel/Express env sıfır davranışı için tek normalizasyon yardımcısı.

Her biri en az bir gerileme testiyle yapılır; mevcut testler gevşetilmez.

## Aşama 3 — Üretim seviyesi proxy (PLANNED)

1. `RateLimitStore` portu + `InMemoryRateLimitStore` sarmalayıcısı.
2. Ortak sözleşme testleri (bellek + sahte uzak adaptör).
3. Kullanıcı onayı ve hesap sağlanırsa Redis/Upstash adaptörü (atomik sayaç,
   IP özeti, zaman aşımı, fail-closed politikası).
4. Proxy kaynağını tek kaynağa indirme (root + standalone kopyaları).

Spec: `docs/TECHNICAL_AUDIT.md` §6.A.

## Aşama 4 — Android zenginleştirme, performans, gözlemlenebilirlik

1. Faz 5: altın veri kümesiyle HTML↔Android skor/sıra korelasyonu; canlı
   zenginleştirmede 500/500 film/dizi aday hedefinin ölçümü (canlı TMDB'ye
   bağlı — Aşama 1 sonrası).
2. Performans ölçümleri (büyük liste, poster cache, gereksiz istek, coroutine
   iptal) — ölçüm olmadan iddia yok.
3. Gözlemlenebilirlik: PII'siz yapılandırılmış proxy hata olayları + Android
   hata sınıfı raporlama adaptörü (harici izleme yok).

Spec: `docs/TECHNICAL_AUDIT.md` §6.C–E.

## Aşama 5 — Mağaza / dağıtım (BLOCKED, isteğe bağlı)

- Release imzalama, AAB, Play Console iç test → kapalı test → üretim.
- Gizlilik politikası, mağaza görselleri, alan adı/DNS (isteğe bağlı).

## Ayrı sahiplik — PR #71 / `master` (BLOCKED)

- `master` kaynaklı `CinethosExploreViewModel.kt:27` Kotlin kaçış hatası
  düzeltilmeden PR #71 merge-ref Android işleri yeşile dönmez. Bu dalda
  düzeltilmedi; ayrı sahiplikte ele alınmalı.
