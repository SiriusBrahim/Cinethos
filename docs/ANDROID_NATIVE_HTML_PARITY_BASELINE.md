# Cinethos HTML → Android Native — Karşılaştırmalı Başlangıç Baseline

**Baseline tarihi:** 2026-12-05  
**HTML referansı:** `master` — `051a746068169f27ffad69e705b6c6e2ab81c59e`  
**Android hedefi:** `ANDROID_NATIVE` — `8307233bc9a9e55de013fb5b81af1a8e3fb3c31a`  
**Roadmap:** `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md`  
**Kapsam:** Faz 0 kaynak envanteri ve statik karşılaştırma. Bu belge runtime parity onayı değildir.

## 1. Kanıt sınırı

- İki dalın gerçek HEAD ref'i GitHub Git Ref API üzerinden doğrulandı.
- HTML ve Android kaynak ağaçları recursive Git tree üzerinden listelendi.
- Aşağıdaki kaynak dosyalar doğrudan okundu: HTML module registry/IDs, modül bileşenleri ve dokuz daha önce eşlemesiz bildirilen istemci dosyası; Android navigation, Application, Room database/DAO/repository, Gradle ve Manifest.
- HTML veya Android uygulaması bu çalışma sırasında çalıştırılmadı. Birim, entegrasyon, UI, emulator veya gerçek cihaz testi bu baseline kapsamında çalıştırılmadı.
- GitHub commit status'ta her iki baseline commit'i için yalnızca Vercel context'i success olarak döndü. Bu, Android testlerinin çalıştığına dair kanıt değildir.
- Önceki parity raporunda yazan test sayıları tarihsel iddiadır; bu baseline'da yeniden çalıştırılmış test sonucu olarak kullanılmaz.

## 2. Dal ve kaynak ağacı özeti

| Ölçüm | HTML master | Android Native |
|---|---:|---:|
| Commit | `051a746068169f27ffad69e705b6c6e2ab81c59e` | `8307233bc9a9e55de013fb5b81af1a8e3fb3c31a` |
| Recursive tree entry | 812 | 939 |
| Birincil çalışma alanı modülü | 7 | 4 üst seviye hedef |
| HTML/Android parity runtime testi | Bu çalışmada çalıştırılmadı | Bu çalışmada çalıştırılmadı |

HTML modül registry'sindeki yedi modül:
1. `home` — Ana Sayfa
2. `discover` — Keşfet
3. `list` — Kütüphanem
4. `taste-map` — Zevkim
5. `relationships` — İlişki Keşfi
6. `series` — Seriler ve Evrenler
7. `operations` — İşlem Merkezi

Android `TopLevelDestination` enum'unda dört hedef var:
1. `home`
2. `discover`
3. `library`
4. `profile`

Bu sayım yalnızca birincil modül/route sayımıdır. Arama, ayarlar, yedekleme ve detay gibi ikincil rotalar ayrıca vardır. Modül adlarının farklı olması tek başına hata değildir; eksik işlev eşlemesi Faz 0 FILE_MAP ve sonraki faz testleriyle belirlenecek.

## 3. İlk statik parity bulguları

| ID | Alan | HTML referansı | Android HEAD kanıtı | İlk durum |
|---|---|---|---|---|
| B0-01 | Ana modül kapsamı | Registry 7 çalışma alanı modülü tanımlıyor | TopLevelDestination 4 hedef tanımlıyor; taste-map, relationships, series, operations native top-level route değil | EKSİK / route eşlemesi yapılmalı |
| B0-02 | Gizli/ilgilenilmeyen tercih semantiği | HTML `ClientLibraryService.saveItem()` ve sunucu `LibraryService.addItem()` kütüphane kaydını/tombstone'u güncelliyor; preferences.hidden/disliked üzerinde yazma yapmıyor | Android `saveItem()` ve `setWatchStatus()` hidden/disliked anahtarlarını kaldırıyor | HTML ile davranış farkı doğrulandı; Faz 1/A2 düzeltme + differential fixture zorunlu |
| B0-03 | Silme atomikliği | HTML tombstone/effective-state sözleşmesi | `removeItem()` delete sonrası `updateSpecialKey()` çağırıyor; bu iki adım repository seviyesinde tek transaction değil | Faz 1 / A10 |
| B0-04 | Kaydetme atomikliği | HTML save/merge semantiği | `saveItem()` upsert ve özel tercih güncellemesini ayrı DAO çağrılarıyla yapıyor | Faz 1 / A10 |
| B0-05 | Room DB factory | Native tek DB örneği hedefi | `CinethosApplication` içinde doğrudan Room.databaseBuilder çağrısı; `CinethosDatabase.build(context)` merkezi factory yok | Faz 13 kabul maddesi |
| B0-06 | TMDB credential | Güvenli istemci/sunucu sınırı | Gradle TMDB_API_KEY ve TMDB_READ_TOKEN değerlerini BuildConfig alanlarına yazıyor; release minifyEnabled false | A9; obfuscation güvenlik çözümü sayılmaz |
| B0-07 | Auto Backup | Android platform yedekleme kararı | Manifest allowBackup=true; dataExtractionRules/fullBackupContent tanımı görünmüyor | A15; fiili cihaz kapsamı bilinmiyor |
| B0-08 | Legacy Android test kalıntısı | Native test ağacı | Eski com.getcapacitor.myapp ExampleUnitTest.java ve ExampleInstrumentedTest.java bulunuyor | A6 |
| B0-09 | Native test kapsamı | HTML'de geniş test/e2e seti var | Android test ağacında Room/repository/domain/UI test dosyaları var; bu baseline bunları çalıştırmadı | Test matrisinde ayrı ayrı yürütülecek |

## 4. Modül parity başlangıç durumu

| HTML modül | Android karşılığı | Başlangıç sınıfı | Not |
|---|---|---|---|
| Ana Sayfa | HomeScreen | YARIM | Native ekran var; HTML dashboard bölümleri/metrics fixture ile karşılaştırılmalı |
| Keşfet | DiscoverScreen | YARIM | Native katalog ekranı var; Sana Özel, filtre, aday havuzu ve dışlama davranışı parity testi ister |
| Kütüphanem | LibraryScreen | YARIM | Temel listeler mevcut; tercih/tombstone/duplicate davranışı Faz 1–2 test kapısı |
| Zevkim | Profil ekranındaki bazı özetler | EKSİK | HTML TasteMapSection, TasteMapView, ring lifecycle ve evidence ekranı için native eşdeğer ekran/iş mantığı görünmüyor |
| İlişki Keşfi | Görünür native modül/route yok | EKSİK | HTML graph, list, semantic/evidence davranışı native kaynakta yok |
| Seriler ve Evrenler | Görünür native modül/route yok | EKSİK | HTML evren/seri modülü native kaynakta yok |
| İşlem Merkezi | Görünür native modül/route yok | EKSİK | HTML background task queue ve operations UI native kaynakta yok |
| Profil/Ayarlar | ProfileScreen / SettingsScreen | YARIM | HTML'de profil ve ayarlar birincil çalışma alanı modülü değil; native ikincil ekran olarak var |

## 5. Öncelikli parity engelleri

1. Faz 1 başlamadan önce JSON v1–v4 web backup fixture'ları gerçek HTML codec çıktısından alınmalı; uydurma örnek kullanılmamalı.
2. Hidden/disliked, tombstone, duplicate ve aktif profil semantiği için aynı girdiyle HTML referans sonucu ve Android sonucu yan yana doğrulanmalı.
3. HTML kütüphane kaydetme/durum değiştirme akışında hidden/disliked tercihler ayrı profil tercihleri olarak kalıyor; Android bu anahtarları otomatik temizliyor. Android repository içindeki “Web ile aynı davranış” yorumu bu kaynak incelemesiyle doğrulanmıyor ve A2 kapsamında düzeltilmeli.
4. Öneri motoru parity'si yalnızca sınıf/dosya varlığıyla kabul edilmemeli; aynı aday havuzu ve profil fixture'ında feature values, score components, rank ve top-N overlap karşılaştırılmalı.
5. HTML Taste Map, Relationship Explorer, Series/Universe ve Operations modülleri için native karşılıkların yokluğu açıkça tutulmalı; profil özetini tam Zevk Haritası eşdeğeri sayma.
6. Server-only persistence/sync kodu otomatik olarak Android istemciye taşınmamalı. Yerel Room veri sahipliği ve gelecekteki bulut adaptörü ayrıştırılmalı.

## 6. Faz 0 tamamlanma durumu

- [x] HTML ve Android HEAD SHA doğrulandı.
- [x] HTML module registry ve Android top-level destination statik olarak karşılaştırıldı.
- [x] Kaynak ağaçları envanterlendi.
- [x] Önceki raporda belirtilen dokuz istemci dosyası yeniden bulundu ve sınıflandırıldı (FILE_MAP).
- [x] Android hedef dosyalarının gerçek varlığı tarandı (FILE_MAP).
- [ ] HTML referans fixture'ları çalıştırılarak üretildi.
- [ ] Android aynı fixture'ları çalıştırdı.
- [ ] Ekran görüntüleri ve cihaz davranış checklist'i tamamlandı.
- [ ] HTML ve Android test komutları çalıştırıldı; sonuçlar kaydedildi.

**Sonuç:** Faz 0 henüz TAMAMLANDI değildir. Statik kaynak envanteri ve başlangıç sınıflandırması tamamlandı; davranışsal baseline/fixture üretimi ve test yürütümü açık kaldı. Faz 1'e geçiş kapısı kapalıdır.

## 7. İlgili belgeler

- `docs/ANDROID_NATIVE_HTML_FILE_MAP.md`
- `docs/ANDROID_NATIVE_PARITY_TEST_MATRIX.md`
- `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md`
