# Cinethos — Bulut Hesabı Kurulumu ve Canlı Doğrulama Rehberi

**Durum:** Web ve Android N-06 kodu hazır; **canlı bağlantı ve çoklu cihaz testleri bu ortamda yapılmadı**, çünkü
Supabase projesi ve anahtarları yok. Bu belge eksik olan tek şeyi — yapılandırma — ve
doğrulamanın nasıl yapılacağını adım adım tanımlar. Hiçbir gizli değer bu dosyaya, koda veya
sohbete yazılmaz. Android native kurulum ayrıntıları için
`docs/ANDROID_N06_CLOUD_FOUNDATION.md` ve `docs/ANDROID_V2_ARCHITECTURE_STATUS.md` belgelerine bakın.

---

## 1. Gereken sırlar ve nerede kullanılır

| Değişken | Nerede | Gizli mi? | Açıklama |
|---|---|---|---|
| `VITE_CLOUD_URL` | istemci (derleme zamanı) | Hayır | `https://<proje>.supabase.co` |
| `VITE_CLOUD_ANON_KEY` | istemci (derleme zamanı) | Hayır (RLS korumalı public anon) | Supabase → Project Settings → API → `anon public` |
| `CINETRACK_CLOUD_ORIGIN` | sunucu | Hayır | CSP `connect-src` için aynı origin |
| `VITE_API_ORIGIN` | istemci (APK derlemesi) | Hayır | APK'nın API sunucusu (ör. `https://sunucum.example`) |
| `SUPABASE_SERVICE_ROLE_KEY` | **hiçbir yerde kullanılmaz** | **EVET** | İstemciye veya bu projeye **yazılmaz**; yalnızca sunucu tarafı yönetim işleri için, gerekiyorsa platformun kendi sır deposunda |

`VITE_*` değerleri istemci paketine gömülür. Bu yüzden yalnızca **public** değerler
kullanılabilir; `.env.example` bu değişkenleri boş yer tutucu olarak belgeler ve bir test
(`tests/persistent-store.test.mjs`) değer yazılmasını engeller.

---

## 2. Supabase projesi

1. Supabase üzerinde **yeni bir proje** açın (bölge: kullanıcıya en yakın).
2. **SQL Editor**'de yeni proje için `supabase/schema.sql` dosyasının tamamını çalıştırın.
   Daha önce bu şemayı uygulamış projelerde bir kez
   `supabase/migrations/202612290001_cloud_records_account_isolation.sql` dosyasını çalıştırın.
   Şema:
   - `cloud_records` tablosunu (user_id, id, profile_id, kind, record_key, revision,
     updated_at, deleted_at, device_id, payload) ve `(user_id, id)` bileşik birincil
     anahtarını oluşturur; aynı profil kimliği iki hesapta çakışmaz,
   - **RLS'i zorunlu** kılar (`force row level security`) ve `auth.uid() = user_id`
     politikalarını ekler,
   - `anon` rolünün tabloya doğrudan erişimini kaldırır,
   - `export_my_data()` ve `delete_my_account()` fonksiyonlarını tanımlar.
3. **Authentication → Providers → Email**: açık. **Confirm email** açık olmalı
   (e-posta doğrulama akışı buna dayanır).
4. **Authentication → URL Configuration**:
   - `Site URL`: uygulamanın yayın adresi,
   - `Redirect URLs`: `<uygulama-adresi>/*` (şifre sıfırlama bağlantısı buraya döner).
   `requestPasswordReset` çağrısı `redirectTo` göndermez; doğru hedef için Site URL
   yapılandırılmalıdır.

---

## 3. Ortam değişkenleri

```bash
# .env (yerel) veya dağıtım ortamının sır/ayar paneli
VITE_CLOUD_URL=https://<proje>.supabase.co
VITE_CLOUD_ANON_KEY=<anon public anahtar>
CINETRACK_CLOUD_ORIGIN=https://<proje>.supabase.co
```

- `VITE_CLOUD_URL` ile `CINETRACK_CLOUD_ORIGIN` **aynı** olmalı; aksi halde tarayıcı CSP
  nedeniyle isteği engeller.
- Değerler yoksa uygulama "Bulut bağlantısı yapılandırılmadı" durumunu gösterir ve hiçbir
  istek göndermez; yerel kullanım ve dosya yedekleri çalışmaya devam eder.

---

## 4. Kodun bağlandığı yerler

| Konu | Dosya |
|---|---|
| Sağlayıcı adaptörü (GoTrue + PostgREST) | `src/cloud/supabase-rest.ts` |
| Yapılandırma okuma/doğrulama | `src/cloud/cloud-config.ts` |
| Oturum + base görüntüsü kalıcılığı | `src/cloud/session-store.ts` |
| Tur yürütücüsü ve çakışma kararı | `src/cloud/sync-runner.ts` |
| Durum metinleri | `src/cloud/sync-status.ts` |
| React bağlantısı | `src/hooks/useCloudAccount.ts` |
| Kök sağlayıcı (pencere kapalıyken de senkron) | `src/hooks/cloud-account-context.tsx` |
| Zamanlama kararları (ilk tur, debounce, parmak izi) | `src/cloud/sync-schedule.ts` |
| Arayüz (hesap, eşitleme, çakışma, hesap silme, sunucu adresi) | `src/components/CloudAccountPanel.tsx` → Profil → **Bulut Hesabı** |

**Ne zaman senkronize eder:** oturum belirdiğinde (ilk açılışta kayıtlı oturum varsa veya
giriş/kayıt sonrası) bir tur hemen başlar; uygulama kökünde çalıştığı için profil penceresi
kapalıyken de yerel veri değişiklikleri 2 sn'lik debounce ile tek tura dönüşür. Aynı içerik
(yeniden render) tur açmaz. Çevrimdışı veya sunucu hatasında tur `pendingSince` ile
işaretlenir ve bağlantı gelince yeniden denenir; base görüntüsü yalnızca başarılı
yazma/okumalarla ilerler.

**Android native:** `SUPABASE_URL` ve `SUPABASE_ANON_KEY` Gradle property/ortam değişkeni
veya GitHub Actions secret olarak verilir; boşsa bulut kapalı kalır. `service_role`,
`supabase_admin`, `sb_secret_*` ve veritabanı parolası Android istemcisine kesinlikle
konmaz. Native WorkManager periyodik eşitleme, çevrimdışı bekleyen kuyruk, çakışma karar
UI'si ve Keystore oturum deposu `docs/ANDROID_N06_CLOUD_FOUNDATION.md` içinde açıklanır.

---

## 5. RLS doğrulaması (iki test hesabıyla)

Gerçek kullanıcı verisi kullanılmaz; iki geçici hesap açılır.

```bash
# 1) A hesabıyla giriş
A_TOKEN=$(curl -s -X POST "https://<proje>.supabase.co/auth/v1/token?grant_type=password" \
  -H "apikey: $ANON" -H "Content-Type: application/json" \
  -d '{"email":"a@example.test","password":"<test-sifre>"}' | jq -r .access_token)

# 2) A bir satır yazar (iyimser RPC; user_id istemciden gönderilmez)
curl -s -X POST "https://<proje>.supabase.co/rest/v1/rpc/push_cloud_records" \
  -H "apikey: $ANON" -H "Authorization: Bearer $A_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"p_records":[{"id":"p1:item:movie:1","profile_id":"p1","kind":"item",
        "record_key":"movie:1","revision":1,"expected_revision":0,
        "updated_at":"2026-01-01T00:00:00Z","device_id":"dev-a",
        "payload":{"title":"Deneme"}}]}'
# Beklenen: {"accepted":["p1:item:movie:1"],"conflicts":[]}
# Eski expected_revision ile ikinci yazım artık "conflicts" içinde güncel satırı döndürür.

# 3) B hesabıyla oku — beklenen: 0 satır (RLS)
B_TOKEN=...  # B ile giriş
curl -s "https://<proje>.supabase.co/rest/v1/cloud_records?select=*" \
  -H "apikey: $ANON" -H "Authorization: Bearer $B_TOKEN"   # [] dönmeli

# 4) B, A'nın satırını yazmaya çalışır — beklenen: 401/403 veya 0 satır etkilenir
# 5) Anon (oturumsuz) okuma — beklenen: izin yok
curl -s "https://<proje>.supabase.co/rest/v1/cloud_records?select=*" -H "apikey: $ANON"
```

Beklenen sonuçlar alınmadan "RLS doğrulandı" sayılmaz.

---

## 6. İki cihaz/oturum senkronizasyon testi

1. **Cihaz 1**: uygulamayı aç, birkaç içerik ekle (çevrimdışıyken de olabilir), sonra
   **Bulut Hesabı → Hesap oluştur**, e-postayı doğrula, giriş yap. Yerel veri korunur ve
   ilk turda buluta gönderilir ("N gönderildi").
2. **Cihaz 2** (farklı tarayıcı profili veya APK): aynı hesapla giriş yap. İlk turda
   kayıtlar alınır ("N alındı") ve liste görünür.
3. **İki yönlü**: Cihaz 1'de bir içerik ekle → Cihaz 2'de **Şimdi eşitle** → kayıt görünür.
   Tersine de tekrarla.
4. **Silme/tombstone**: Cihaz 1'de bir kaydı sil → Cihaz 2'de eşitle → kayıt **geri gelmez**.
   Cihaz 1'de tekrar eşitle → kayıt hâlâ yok.
5. **Çakışma**: ağı kapat, iki cihazda **aynı** kaydı farklı şekilde düzenle, sonra sırayla
   eşitle. İkinci cihazda "N çakışma karar bekliyor" görünür; "Bu cihazdaki sürümü koru" ve
   "Sunucudaki sürümü kullan" seçenekleri ayrı ayrı denenir.
6. **Çevrimdışı kuyruk**: ağı kapat, değişiklik yap → durum "Çevrimdışı — değişiklikler
   yerelde" olur; ağı aç → birkaç saniye içinde otomatik tur başlar ve sayaç artar.
7. **Tekrarlanan istek**: aynı turu iki kez çalıştır (art arda "Şimdi eşitle"); satır sayısı
   artmamalı ve sürüm yükselmemeli (idempotent `push_cloud_records`).
   **Eşzamanlı cihaz:** iki cihaz aynı sürümü okuyup farklı yazarsa ilk yazım kabul edilir,
   ikinci yazım `revision-mismatch` çakışmasıyla reddedilir; sunucu satırı ezilmez.
8. **Hesap silme**: "Hesabı sil" → bulut satırları ve hesap gider, **yerel veri kalır**.

---

## 7. GitHub kullanıcı verisi bağlantısının kaldırılması (yeni sisteme geçiş)

Sıra zorunludur; 1–3 tamamlanmadan 4'e geçilmez.

1. **Envanter** (yapıldı): `github-sync/*`, `/api/sync/*`, `ProfileGitHubSyncSection`,
   `data/exports` yedeği, testler.
2. **Bulut canlı doğrulaması** (§5–§6) tamamlanır.
3. **Veri taşıma**: her kullanıcı için GitHub'daki `data/cinetrack-data.json` bulut
   kayıtlarına dönüştürülür (`buildCloudRecords`) ve ilk turda yüklenir; kaynak dosya
   silinmeden **30 gün** geri dönüş için saklanır.
4. **Kod kaldırma**: `ProfilGitHubSyncSection`, `/api/sync/*` uçları ve
   `CINETRACK_GITHUB_PAT`/`CINETRACK_DATA_*` ayarları kaldırılır; GitHub yalnızca kaynak
   kodu ve CI/CD için kalır.
5. **Geri dönüş**: kaldırma tek commit'te yapılır (geri alınabilir); 30 gün sonra eski
   dosya arşivlenir.

---

## 8. Bu ortamda yapılamayanlar (açıkça)

- Supabase projesi oluşturma, `schema.sql` uygulama ve gerçek RLS testleri: hesap/anahtar yok.
- E-posta doğrulama ve şifre sıfırlama e-postalarının gerçekten gönderilmesi: SMTP/Site URL
  yapılandırması gerekir.
- İki gerçek cihaz arasında senkronizasyon: canlı bulut gerekir.
- Android emülatör/cihaz testi: bu VM'de emülatör imajı ve `/dev/kvm` yok.
- APK'nın ağ çağrıları: yayındaki Vercel adresi `/api/*` sunmuyor (404). APK'da **Bulut
  Hesabı → Sunucu adresi** alanına kendi sunucu adresiniz girilerek çalıştırılabilir.
