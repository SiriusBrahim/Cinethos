# Native Android Veri Eşleme Envanteri

**Dal:** `ANDROID_NATIVE`  
**Kapsam:** N-02 — web istemcisindeki veri sözleşmelerinden Room v1'e geçiş  
**Durum:** Alan envanteri; üretim import/export akışı henüz etkin değil.

## 1. Kaynak sözleşmeler

- Kanonik uygulama modeli: `src/core/media/types.ts` (`Profile`, `SavedItem`, `Preferences`, `FavoriteActorInfo`, `DataDocument`).
- Yedek sözleşmesi: `src/app/profile-backup.ts`; tam yedek sürümü **4**.
- Yedek okuyucu/validasyon: `src/core/media/backup-parse.ts`; v1–v4 kabul edilir, v5+ reddedilir.
- Profilin tarayıcı kalıcılığı: `src/app/profile-storage.ts` (profil listesi, aktif profil, profil başına liste/tercih/favori/tombstone anahtarları).
- IndexedDB depo sürümleri: `src/services/idb-schema-version.ts`.

Önemli ayrım: yedek `version=4`, uygulamanın `schemaVersion=3` alanından farklıdır. İkisi tek bir sürüm alanına indirgenmemelidir.

## 2. Room v1 alan eşlemesi

| Kaynak | Room hedefi | Eşleme / koruma |
|---|---|---|
| `Profile.id` | `profiles.profileId` | Kanonik profil kimliği |
| `Profile.name` | `profiles.name` | Görünen profil adı |
| `Profile.createdAt` | `profiles.createdAt` | ISO metin; kaynakta yoksa boş değer |
| `Profile.preferences` | `profiles.preferencesJson` | Tercih nesnesinin JSON'u; disliked, hidden, providers, mood, reminders, notified korunur |
| `Profile.isDemo` | `profiles.isDemo` | Boolean |
| Kaynak belge `schemaVersion` | `profiles.sourceSchemaVersion` | Kaynak uygulama şema sürümü; backup `version` ile karıştırılmaz |
| `SavedItem` profil bağı | `saved_items.profileId` | Profil kapsamı zorunlu |
| `SavedItem.media_type` | `saved_items.mediaType` | `movie` veya `tv` |
| `SavedItem.id` | `saved_items.mediaId` | String'e çevrilir; sayısal ve `custom-...` kimlikleri desteklenir |
| `SavedItem.title` / `name` | `saved_items.title` | Arama/sıralama için normalize edilmiş başlık |
| `SavedItem.status` | `saved_items.status` | `watching`, `watchlist`, `completed` |
| `SavedItem.personal_rating` | `saved_items.personalRating` | Sayısal puan veya null |
| `SavedItem.updatedAt` | `saved_items.updatedAt` | ISO metin veya null |
| Tam `SavedItem` nesnesi | `saved_items.payloadJson` | Sezon/bölüm ilerlemesi, tarihler, cast/crew, türler, watch-time, özel alanlar ve henüz sütunlaştırılmayan alanlar için kayıpsız ham JSON |
| `FavoriteActorInfo.id` | `favorite_actors.actorId` | Pozitif TMDB kişi kimliği |
| `FavoriteActorInfo.name` | `favorite_actors.name` | Sıralama/görüntüleme alanı |
| Tam favori kişi nesnesi | `favorite_actors.payloadJson` | profile_path, character ve ek alanları korur |
| `Profile.deleted_keys` | `tombstones` | Profil + mediaKey bileşik kimliği; silinme zamanı korunur |
| Belge `cinemaKunye.entries` | `cinema_kunye` | Profil dışı/ortak belge; her girişin tam JSON payload'u korunur |
| `activeProfileId` | `document_metadata` | `activeProfileId` anahtarıyla saklanır |
| Belge `version` | `document_metadata` | `backupVersion` anahtarı; 4 |
| Belge `schemaVersion` | `document_metadata` | `schemaVersion` anahtarı |
| Belge `engineVersion` | `document_metadata` | `engineVersion` anahtarı |
| Belge `revision` | `document_metadata` | `revision` anahtarı; varsa |
| Belge `updatedAt` / yedek `exportedAt` | `document_metadata` | Ayrı anahtarlar; birbirinin yerine kullanılmaz |

### Kimlik ve veri bütünlüğü kuralları

1. Kayıt anahtarı `(profileId, mediaType, mediaId)` olmalıdır. Aynı TMDB ID'li film ve dizi ayrı kayıt olarak kalır.
2. `mediaId` metin tutulur; özel `custom-...` kimlikleri sayısal tipe zorlanmaz.
3. Profil kimlikleri normalize edilir; geçersiz veya yinelenen profil kimliği import'u durdurur.
4. Geçersiz medya kimliği/türü, profil başına 25.000 kayıt, 20 profil ve 25 MiB yedek sınırları aşıldığında kısmi import yapılmaz.
5. Tam belge v4'te `profiles[]` zorunludur. v1–v3 tek profil yedekleri geriye dönük okunur.
6. `payloadJson` kaynak nesnenin ham JSON'unu tutmalıdır. Sadece sütunlaştırılmış alanlardan yeniden oluşturmak; bölüm ilerlemesi, etkileşim zamanları veya henüz modellenmemiş alanları kaybettirebilir.
7. Import'un tüm profilleri, çocuk kayıtları, tombstone'ları, CinemaKunye ve belge metadata'sı tek Room transaction'ında yazılmalıdır.
8. Çakışma politikası açıkça seçilmeden `REPLACE` ile mevcut kullanıcı verisi ezilmemelidir. İlk import prototipi yalnızca boş hedefe ABORT politikasıyla ekleme yapar; merge/overwrite ayrı iş akışlarıdır.

## 3. IndexedDB yan depoları — taşıma kararı

Bu depolar profil JSON yedeğinin parçası değildir; Room v1'e otomatik olarak dahil edilmemelidir.

| Depo | İçerik / anlam | İlk karar |
|---|---|---|
| `ct_profile` | Tema, DNA, profil tercihi ve favori kişi yansısı | Tercih/favori verisi kanonik Profile'dan alınır; tema DataStore'a, DNA'nın veri sözleşmesi incelendikten sonra uygun yerel depoya taşınır |
| `ct_user_lists` | Profil listelerinin kompakt ID/durum kopyası | `Profile.items` üzerinden yeniden üretilebilir; bağımsız ikinci doğruluk kaynağı yapılmaz |
| `ct_stock` | Yerel film/dizi katalog stoku ve sayfalama imleçleri | Offline değer taşır; katalog import/yenileme politikası ayrıca tasarlanmalı |
| `ct_surfaced` | Kullanıcıya gösterilmiş önerilerin geçmişi / cooldown | Öneri tekrarını önleyen davranışsal veri; korunma veya kontrollü yeniden üretim kararı gerekli |
| `ct_series_index` | Seri/franchise eşlemeleri, doğrulama ve inceleme kuyruğu | Kullanıcı tarafından doğrulanan veriler ayrıştırılmalı; doğrudan atılmamalı |
| `ct_offline_queue` | Bekleyen çevrimdışı/senkron yazımları | Kuyruk boşluğu ve bulut bağımlılığı doğrulanmadan silinmemeli |
| `ct_skip_log` | Atlanan/olumsuz değerlendirilen öneri eylemleri | Davranışsal sinyal; Zevk Haritası aktarımı kararı gerekli |
| `ct_ui_prefs` | Arayüz tercihleri | DataStore'a taşınmalı |
| `ct_actor_credits` | Oyuncu filmografi/credit verisi | Kaynağı doğrulanarak yeniden indirilebilir önbellek |
| `ct_encodings` | Kodlama/embedding türetilmiş önbelleği | Yeniden üretilebilir; kullanıcı verisi olarak taşınmaz |
| `ct_relationship_cache` | İlişki grafiği türetilmiş önbelleği | Yeniden üretilebilir; kullanıcı verisi olarak taşınmaz |

## 4. Uygulama durumu ve açık işler

- [x] Room v1 temel entity/DAO/database oluşturuldu.
- [x] Film/dizi aynı ID ayrımı için instrumentation testi eklendi.
- [x] Çok profilli import yazımının tek transaction içinde çalışması için ABORT tabanlı DAO sınırı eklendi.
- [x] Hatalı çocuk foreign-key referansında tüm import'un rollback olması için instrumentation testi eklendi.
- [x] Room schema export annotation'ı etkinleştirildi; CI'da üretilen JSON şema dosyasının depoya eklenmesi ayrıca doğrulanmalı.
- [x] JSON v1–v4 parser ve kaynak nesne/payload eşleme katmanı (`CinethosBackupCodec`).
- [x] Veri katmanı seviyesinde açık `REPLACE_ALL` / `MERGE` politikaları; kullanıcıya dönük önizleme N-04 kapsamındadır.
- [ ] Room schema v1 JSON dosyasının CI artifact'inden depoya alınması.
- [x] Gerçek emülatörde çalıştırılmak üzere v1–v4, merge/replace, rollback ve round-trip instrumentation testleri eklendi; başarılı CI sonucu bekleniyor.
- [ ] IndexedDB yan depoları için ayrı taşıma/yeniden üretme planı.
- [x] Export → import → export round-trip eşitlik instrumentation testi eklendi; CI sonucu bekleniyor.
