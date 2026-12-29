# Cinethos Android_final — Güncel Uygulama Dosya Ağacı ve Dosya Bazlı İlerleme

> **Bu belge, yalnızca `Android_final` dalındaki dosyaları tek tek izlemek için kullanılır.** Faz, aşama veya özellik bazlı tamamlanma yüzdesi hesaplanmaz. Her dosyanın kendi durumu ve kanıtı vardır.
>
> Mimari hedef/öneri ağacı için [`uygulama ağacı.txt`](./uygulama%20a%C4%9Fac%C4%B1.txt) kullanılmaya devam edilir. Bu belge onun yerine geçmez; gerçek kaynak dosyalarının envanteridir.

**Depo:** `SiriusBrahim/Cinethos`  
**Takip dalı:** `Android_final`  
**Son envanter doğrulaması:** 2026-12-29  
**Envanter HEAD:** `c2c312a282f818926154f1a688a73e5eeb27bd0e`  
**Önceki recursive tree snapshot:** 59 dosya, `truncated=false`  
**İlerleme yöntemi:** dosya başına durum + doğrulama kanıtı; dosya sayısı üzerinden istenirse basit envanter oranı

---

## 1. Dosya durumları

| Durum | Anlamı |
|---|---|
| **TAMAMLANDI** | Dosya mevcut; sorumluluğu uygulanmış; ilgili test/inceleme kanıtı mevcut. |
| **KOD VAR / DOĞRULAMA BEKLİYOR** | Dosya mevcut ve kod içeriyor; davranış veya test kabulü henüz kanıtlanmadı. |
| **DEVAM EDİYOR** | Dosya mevcut; sorumluluğunun yalnızca bir bölümü uygulanmış. |
| **PLANLANDI** | Hedef mimaride gerekli; `Android_final` dalında henüz dosya olarak doğrulanmadı. |
| **ENGELLİ** | Dosyanın tamamlanması dış bağımlılık veya çözülmemiş karara bağlı. |
| **KALDIRILACAK / BİRLEŞTİRİLECEK** | Yinelenen veya sorumluluğu başka dosyaya taşınacak dosya. |

**Önemli:** Bir dosyanın bulunması tek başına TAMAMLANDI anlamına gelmez. Klasör, paket veya dosya adı tahmin edilmez. Dosya yolu Git ağacında doğrulanmadan “mevcut” olarak işaretlenmez. Test edilmemiş dosyaya test başarısı yazılmaz.

## 2. Doğrulanmış mevcut dosyalar

Aşağıdaki yollar 2026-12-29 tarihinde doğrudan `Android_final` dalından okunarak doğrulandı.

| Dosya yolu | Sorumluluk | Durum | Kanıt / not |
|---|---|---|---|
| `.github/workflows/android-home-apk.yml` | Android debug APK CI iş akışı | **KOD VAR / DOĞRULAMA BEKLİYOR** | Dosya GitHub'dan okundu; workflow run kanıtı ayrıca izlenir. |
| `android/app/src/main/AndroidManifest.xml` | Android manifest | **KOD VAR / DOĞRULAMA BEKLİYOR** | Dosya GitHub'dan okundu; manifest davranışı ayrıca denetlenmeli. |
| `android/app/src/main/java/app/cinethos/mobile/MainActivity.kt` | Native uygulama giriş noktası | **KOD VAR / DOĞRULAMA BEKLİYOR** | Dosya GitHub'dan okundu; uygulama başlangıç ve Compose davranışı test edilmeli. |

Bu üç kayıt, doğrulanmış dosyaların başlangıç listesidir; tam 59 dosyalık recursive envanterin yerine geçmez. Diğer yollar tek tek Git ağacından doğrulanana kadar bu tabloda mevcut kabul edilmez.

## 3. Hedef mimari dosyaları — henüz mevcut oldukları varsayılmaz

Aşağıdaki dosya kümeleri `uygulama ağacı.txt` içindeki hedef organizasyonun parçalarıdır. Bu listede yer almaları, `Android_final` dalında var oldukları anlamına gelmez. Her biri gerçek kaynak ağacında doğrulandığında Bölüm 2'ye veya ilgili alt tabloya taşınır.

### 3.1 Uygulama çekirdeği ve tasarım sistemi

- [ ] `MainActivity.kt` dışındaki uygulama başlangıç/bağımlılık dosyaları
- [ ] Navigasyon rotaları, NavHost ve navigation action dosyaları
- [ ] Tema, renk, tipografi, şekil, boyut ve tema tercih dosyaları
- [ ] Ortak AppBar, drawer, kart, poster, rating, state, loading ve dialog bileşenleri

### 3.2 Domain

- [ ] Medya, film, dizi, sezon, bölüm, kişi ve tür modelleri
- [ ] Kullanıcı profili, izleme durumu, izleme geçmişi ve kütüphane modelleri
- [ ] Media, Library, Profile, Preferences ve Backup repository sözleşmeleri
- [ ] Media, Library ve Taste use case dosyaları

### 3.3 Data ve kalıcılık

- [ ] Repository implementasyonları
- [ ] Room database, DAO, entity, converter ve migration dosyaları
- [ ] DataStore ve kullanıcı tercihleri dosyaları
- [ ] TMDB API/service, DTO, mapper ve DI dosyaları
- [ ] Genel domain/data mapper dosyaları

### 3.4 Feature ekranları

- [ ] Home
- [ ] Explore
- [ ] Taste
- [ ] Library
- [ ] Search
- [ ] Detail
- [ ] Series / Season / Episode
- [ ] Universes
- [ ] Profile
- [ ] Settings
- [ ] Operations Center
- [ ] About / legal / licenses / feedback

Her feature için Screen, ViewModel, UI state ve component dosyaları ayrı ayrı izlenir; bir ekran dosyasının varlığı tüm feature'ın tamamlandığı anlamına gelmez.

### 3.5 Servisler, DI ve ortak yardımcılar

- [ ] Backup / Export / Import / Validation
- [ ] Cache / Image cache
- [ ] Worker ve task yönetimi
- [ ] App / Repository / Network / Database / UseCase DI modülleri
- [ ] Result, Error, formatting ve extension dosyaları

### 3.6 Kaynaklar ve testler

- [ ] Drawable, mipmap, values, values-tr ve raw kaynakları
- [ ] Unit test dosyaları
- [ ] Instrumentation / database / navigation / backup / UI test dosyaları
- [ ] Debug mock/fixture dosyaları

## 4. Dosya bazlı ilerleme kaydı

Her yeni dosya için bir satır açılır. Bir dosya değiştiğinde aynı satır güncellenir; dosya yolu değişirse eski yol silinmez, taşıma ilişkisi not edilir.

| Dosya yolu | Sorumluluk | Durum | Son commit | Test / doğrulama kanıtı | Açık iş |
|---|---|---|---|---|---|
| `.github/workflows/android-home-apk.yml` | APK CI | KOD VAR / DOĞRULAMA BEKLİYOR | Envanter HEAD | Run URL ve head SHA ayrıca kaydedilmeli | Son workflow sonucu güncellensin |
| `android/app/src/main/AndroidManifest.xml` | Android manifest | KOD VAR / DOĞRULAMA BEKLİYOR | Envanter HEAD | Henüz dosya bazlı kabul kanıtı eklenmedi | Manifest izinleri ve component tanımları denetlensin |
| `android/app/src/main/java/app/cinethos/mobile/MainActivity.kt` | Uygulama girişi | KOD VAR / DOĞRULAMA BEKLİYOR | Envanter HEAD | Henüz dosya bazlı kabul kanıtı eklenmedi | Başlangıç ve Compose testleri eklensin |

## 5. Dosya bazlı puanlama

İlerleme raporu istenirse yalnızca dosya kayıtlarından hesaplanır:

- TAMAMLANDI = 1
- KOD VAR / DOĞRULAMA BEKLİYOR = 0.5
- DEVAM EDİYOR = 0.25
- PLANLANDI = 0
- ENGELLİ = 0
- KALDIRILACAK / BİRLEŞTİRİLECEK = kapsamdan çıkarılır; gerekçesi yazılır.

**Dosya bazlı oran = (dosya puanları toplamı / kapsam içindeki dosya sayısı) × 100**

Bu oran yalnızca envantere alınmış dosyaları ifade eder; ürünün veya bir özelliğin tamamlanma yüzdesi değildir. Henüz envantere alınmamış dosyalar yüzdeden gizlice düşülmez: envanterin eksik olduğu açıkça belirtilir. Boş klasörler, klasör adları ve soyut paketler dosya sayılmaz.

## 6. Güncelleme protokolü

1. Her güncellemede `Android_final` HEAD ve recursive Git tree yeniden alınır.
2. Gerçek dosya yolları Git tree'den çıkarılır; bu hedef mimari belgesinden türetilmez.
3. Eklenen, değişen, silinen ve taşınan dosyalar ayrı ayrı kaydedilir.
4. Dosya içeriği incelenmeden yalnızca adına bakılarak TAMAMLANDI verilmez.
5. Test kanıtı dosyanın sorumluluğuyla eşleştirilir; build başarısı unit/UI/device test başarısı sayılmaz.
6. Eski `ANDROID_NATIVE` dalındaki dosyalar `Android_final` envanterine dahil edilmez.
7. Bu dosyada faz/roadmap yüzdesi tutulmaz. Aşama ilerlemesi gerekiyorsa ayrı `CINETHOS_ANDROID_PROGRESS_TRACKER.md` dosyasında kalır; bu dosyanın tek amacı dosya bazlı izlemektir.

## 7. İlk envanter uyarısı

2026-12-29 tarihli önceki recursive Git tree incelemesi 59 dosya olduğunu doğruladı; ancak bu ilk oluşturma oturumunda 59 yolun tamamı bu belgeye tek tek aktarılıp yeniden doğrulanmadı. Bu nedenle yukarıdaki üç dosya dışındaki hedef mimari kayıtları PLANLANDI/DOĞRULANMAMIŞ kapsamındadır; mevcut dosya olarak sunulmaz. Bir sonraki envanter yenilemesinin ilk işi 59 dosyanın tamamını Git tree'den alıp bu belgeye satır satır yerleştirmek olmalıdır.
