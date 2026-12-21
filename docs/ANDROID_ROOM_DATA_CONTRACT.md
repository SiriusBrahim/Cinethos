# Android Room Veri Sözleşmesi — N-02

**Durum:** İlk şema taslağı; henüz üretim import/export veya migration tamamlanmış değildir.  
**Kaynak dal:** `ANDROID_NATIVE`  
**Kapsam:** Yerel Android Room veri modeli. Web istemcisinin mevcut JSON/IndexedDB/SQLite davranışı değiştirilmez.

## 1. Kaynak veri sözleşmesi

Kodda doğrulanan kanonik tanımlar:

- `DataDocument`: `version: 3`, `schemaVersion`, isteğe bağlı `engineVersion`, `activeProfileId`, `profiles[]`, isteğe bağlı `revision` ve `updatedAt`.
- `Profile`: `id`, `name`, `createdAt`, `preferences`, `items[]`, isteğe bağlı `favoriteActors[]`, `deleted_keys` ve `isDemo`.
- `SavedItem`: `id` sayı veya metin olabilir; `media_type` movie/tv; durum watching/watchlist/completed; puan number veya boş metin. İzleme tarihleri, alan-değişim damgaları, sezon/bölüm ilerlemesi, TMDB metadata, cast/crew, öneri sinyalleri ve daha birçok isteğe bağlı alan içerir.
- `FavoriteActorInfo`: sayısal kimlik, ad ve opsiyonel alanlar; tipte ek anahtarlara izin verilir.
- `Preferences`: disliked, hidden, providers, mood, reminders, notified alanları.
- `deleted_keys`: profil kapsamlı `mediaKey -> timestamp` tombstone haritası.
- `CinemaKunyeDocument`: belge seviyesinde `schemaVersion`, `updatedAt`, `entries`; girişlerde contentId, title, year, mediaType, TMDB id, türler, oyuncular ve updatedAt bulunur.

Kimlik normalizasyonu `normalizeProfileId` ile yapılır. Profil kimlikleri ASCII/transliterasyon sonrası PROFILE-, PROFIL- veya P biçiminde doğrulanır. Import sırasında kimlik üretimi/normalizasyonu Kotlin tarafında ayrıca test edilmeden taklit edilmemelidir.

## 2. Yedek biçimi ve uyumluluk

Yerel JSON yedeği sürüm 4'tür (`LATEST_BACKUP_VERSION = 4`, desteklenen 1–4). Tam yedek bütün profilleri ve aktif profil kimliğini taşır. Eski okuyucular için aktif profilin alanları ayrıca üst seviyede tekrar yazılır. Yedek ayrıca CinemaKunye, şema/engine sürümü ve export zamanı taşır.

**Import kuralı:** `profiles[]` varsa tam belge olarak okunur; eski tek profil yedekleri de desteklenir. Geçersiz profil/kayıt kimliği veya izin verilen kayıt sayısı aşımı sessizce atlanmaz; mevcut parser içe aktarmayı hata ile durdurur. Native import da aynı fail-closed davranışı izlemelidir.

## 3. Room v1 eşleme tablosu

| Kaynak kavramı | Room tablosu | Eşleme / koruma |
|---|---|---|
| Profile kimlik/ad/tarih/demo | `profiles` | Alanlar ayrı sütun |
| Profile.preferences | `profiles.preferencesJson` | Orijinal JSON semantiği korunur |
| SavedItem kimlik/tür/başlık/durum/puan/tarih | `saved_items` | Filtreleme için sütun; profil + tür + kimlik bileşik PK |
| SavedItem tüm orijinal alanları | `saved_items.payloadJson` | Henüz native modele taşınmayan alanların kayıpsız korunması |
| FavoriteActorInfo | `favorite_actors` | Profil + actorId bileşik PK; ek alanlar payloadJson |
| deleted_keys | `tombstones` | Profil + mediaKey bileşik PK; tarih ayrı sütun |
| CinemaKunyeEntry | `cinema_kunye` | Belge seviyesinde contentId PK; tam kayıt payloadJson |
| revision/schemaVersion/engineVersion/activeProfileId | `document_metadata` | Anahtar-değer metadata |

### Bilinçli tasarım kararları

1. `SavedItem.id` hem number hem string olabildiğinden Room'da metin olarak saklanır. `mediaType` de bileşik kimliğin parçasıdır; film 42 ile dizi 42 çakışmaz.
2. Sık sorgulanan alanlar sütunlaştırılır; tüm SavedItem JSON payload'u da korunur. Böylece henüz modellenmeyen alanlar kaybolmaz.
3. Favori oyuncular ayrı tabloda tutulur; tipin izin verdiği ek alanlar payload JSON'da korunur.
4. Tombstone kayıtları fiziksel silme yerine saklanır; ileride sync geldiğinde eski kaydın geri dirilmesini engellemek için gereklidir.
5. CinemaKunye mevcut web belgesinde profil dışı/belge seviyesinde olduğundan Room'da profil FK'si yoktur.
6. Foreign key silme davranışı NO_ACTION'dır. Profil silme akışı, çocuk kayıtların nasıl korunacağını açıkça belirlemeden otomatik cascade yapamaz.
7. Şimdilik destructive migration veya fallbackToDestructiveMigration kullanılmaz.

## 4. Henüz kapsanmayan veri depoları

Web istemcisinde IndexedDB depoları ayrı veritabanlarına ayrılmıştır: `cinetrack-stock-db`, `cinetrack-surfaced-db`, `cinetrack-series-index-db`, `cinetrack-user-lists-db`, `cinetrack-profile-db`, `cinetrack-offline-queue-db`. Bunlar profil JSON yedeğinin birebir parçası kabul edilmemelidir. Her birinin kullanım/yeniden üretilebilirlik ve taşıma ihtiyacı N-02 envanterinin devamında ayrı incelenecektir.

Sunucu tarafındaki Node `node:sqlite` birincil depo, Android Room veritabanı değildir. Web sunucusu `documents` tablosundaki tüm belgeyi JSON payload olarak saklar; bu şema Android'e doğrudan kopyalanmayacaktır.

## 5. N-02 güvenli import protokolü (uygulanacak)

1. JSON dosyasını belleğe al ve boyut/format sınırlarını doğrula.
2. Mevcut yedek parser'ın kabul ettiği sürüm ve alan kurallarına göre doğrula; bilinmeyen alanları atma.
3. Bütün profilleri, aktif profil kimliğini, favorileri, tombstone'ları ve CinemaKunye girdilerini geçici DTO'lara dönüştür.
4. Kaynak ve hedef kayıt sayıları ile kimlik kümelerini karşılaştır.
5. Kullanıcıya profil/kayıt sayısı ve hedefteki mevcut veriyle çakışma özetini göster.
6. Açık onaydan sonra tek Room transaction içinde snapshot/rollback stratejisiyle aktar.
7. Transaction sonrası JSON→Room→JSON round-trip testlerinde semantik eşitliği doğrula.
8. Hata olursa işlem tamamen geri alınmalı; mevcut verinin üzerine kısmi yazım yapılamaz.

## 6. Açık işler / kabul ölçütleri

- [x] Kaynak tipleri ve JSON yedek v4 sözleşmesi incelendi.
- [x] İlk Room v1 entity/DAO/database taslağı eklendi.
- [ ] Kotlin DTO ↔ JSON parser/serializer ve profile ID normalizasyonu.
- [ ] Gerçek kaynak yedeklerinden türetilmiş, kişisel veri içermeyen fixture seti.
- [ ] Çok profilli JSON→Room→JSON round-trip testleri.
- [ ] Tombstone, favori oyuncu ek alanları ve CinemaKunye eşitliği testleri.
- [ ] Bozuk/uyumsuz JSON'un mevcut Room verisine dokunmadığını kanıtlayan transaction testleri.
- [ ] IndexedDB depoları için ayrı taşıma kararı.
- [ ] Room schema export ve sürümlü migration test altyapısı.

**Bu aşamadaki entity'ler yalnızca ilk Room şema taslağıdır. Uygulama henüz mevcut web yedeğini içe aktarmıyor; kullanıcı verisine erişmiyor veya veri taşımıyor.**
