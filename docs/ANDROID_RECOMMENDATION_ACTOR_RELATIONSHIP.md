# Cinethos — Oyuncu İlişkisi Sinyalinin Öneri Motoruna Taşınması

**Durum:** Karar kaydı; native Android öneri motoru uygulanırken kullanılacak.  
**Kapsam:** İlişki Keşfi ekranının kaldırılması ve oyuncu/kadro ilişkilerinin benzer film-dizi önerilerinde sinyal olarak korunması.

## Ürün kararı

- İlişki Keşfi bağımsız bir kullanıcı özelliği ve sidebar hedefi olarak kaldırıldı.
- Oyuncu profili, oyuncu ağı, ortak filmografi ve oyuncu puanlama prototip ekranları native Android arayüzünden çıkarıldı.
- Oyuncu/kadro verisi çöpe atılmayacak. Kullanıcının izleme ve puanlama geçmişinden öğrenilen oyuncu yakınlığı, benzer yapım önerilerinde kullanılacak.
- Bu aşamada Android uygulamasında gerçek öneri algoritması yoktur. Uygulama örnek verili tasarım aşamasındadır; aşağıdaki maddeler algoritma uygulama sözleşmesidir, çalışan kod iddiası değildir.

## Korunacak ilişki sinyalleri

### 1. Oyuncu ilgisi

Bir oyuncunun kullanıcının olumlu değerlendirdiği/izlediği yapımlarda tekrar etmesi, o oyuncunun kullanıcının sinema zevkine daha güçlü bağlandığını gösterir.

- Yüksek kişisel puan verilen tamamlanmış yapımlar en güçlü kanıttır.
- Tamamlanmış ancak puanlanmamış yapımlar daha düşük pozitif kanıt sağlar.
- İzlenmekte olan ve yalnızca izleme listesinde bulunan yapımlar daha hafif sinyaldir.
- Olumsuz işaretlenen yapımlar oyuncu ilgisini artırmamalı; negatif sinyal olarak ele alınmalıdır.
- Tekrar sayısının etkisi artan fakat azalan marjinal getiriyle hesaplanmalı; tek bir oyuncunun bütün önerileri domine etmesi engellenmelidir.

### 2. Oyuncu eşleşmesi / birlikte çalışma ilişkisi

Aynı olumlu izleme geçmişinde birlikte görülen oyuncular bir çift/ekip sinyali oluşturur.

- Aynı oyuncu çiftinin kullanıcının beğendiği birden fazla film veya dizide birlikte yer alması, tek ortak yapımdan daha güçlü kanıt sayılmalıdır.
- Bir aday yapımda kullanıcının güçlü ilgi duyduğu birden fazla oyuncunun bulunması ek uyum sağlamalıdır.
- Ortak oyuncu sayısı ve tekrar sıklığı ayrı ayrı hesaba katılmalı; aynı oyuncu eşleşmesi iki kez sayılmamalıdır.
- Kadro sırası/rol büyüklüğü varsa başrol eşleşmesi küçük veya konuk rolden daha güçlü olmalıdır.
- Eksik kadro metaverisi, eşleşme yokmuş gibi yorumlanmamalı; güven düzeyini düşürmelidir.

### 3. Benzer yapım sıralamasına entegrasyon

Oyuncu ilişkisi tek başına öneri üretmemeli; tür, hikâye/tema, format ve kullanıcının puan geçmişiyle birlikte çalışan bir alt sinyal olmalıdır.

- Oyuncu yakınlığı, adayın toplam benzerlik puanına katkı verir.
- Ortak oyuncu çiftleri, tekil oyuncu eşleşmesinden daha yüksek fakat kontrollü bir bonus alabilir.
- Katkı normalize edilmeli ve üst sınırlandırılmalı; popüler oyuncuların her yapımı otomatik olarak üst sıraya çıkmamalıdır.
- Öneri açıklamasında “Beğendiğin yapımlarda sık karşılaştığın oyuncular yer alıyor” veya “X ve Y birlikte rol alıyor” gibi kanıta dayalı nedenler üretilebilir.

## Önceden belirlenmiş öneri ilkeleriyle uyum

Bu sinyal, Cinethos öneri motoru için daha önce belirlenen şu kararlarla birlikte uygulanmalıdır:

- Tamamlanmış yapımlar, izleme listesindeki yapımlardan daha güçlü tercih sinyalidir.
- Kişisel 1–10 puanları normalize edilerek pozitif ve negatif tercihleri ayırt eder.
- Yönetmen etkisi önceki taslağa göre %50 azaltılmıştır.
- Yapım şirketi puanlaması kaldırılmıştır; ağırlığı kalan anlamlı sinyallere dağıtılmalıdır.
- Yayın platformu/izlenebilirlik uygunluğu öneri puanına dahil edilmemelidir.
- “İlgilenmiyorum” gibi açık negatif tercihler, izleme/kitaplık durumuyla çakıştığında belirlenmiş durum önceliğine göre ele alınmalıdır.

## Eski uygulama kodu için not

Önceki web uygulamasında oyuncu filmografisi toplama, oyuncu varlığı/rol sırası, birden fazla favori oyuncu eşleşmesi ve ilişki grafiği kurma kodları bulunuyordu. Bunlar native Android'e doğrudan taşınmış değildir. Eski kod, algoritma davranışını incelerken referans olarak değerlendirilebilir; Android tarafında yeni bir Kotlin öneri motoru tasarlanırken bu belgedeki ürün kararları esas alınmalıdır.

## Uygulama zamanı

Gerçek TMDB/katalog ve kullanıcı verisi entegrasyonu ile öneri motoru aşamasında:
1. Oyuncu ve kadro metaverisini ortak medya modeli üzerinden normalize et.
2. Kullanıcı geçmişinden oyuncu ilgisi ve oyuncu çifti ağırlıklarını üret.
3. Negatif tercihleri ve durum önceliğini uygula.
4. Oyuncu sinyalini mevcut benzerlik puanlayıcısına sınırlı bir bileşen olarak ekle.
5. Tekrar sayısı, eksik kadro, aynı oyuncu çifti ve film/dizi ayrımı için birim testleri yaz.
6. Öneri nedenlerini hesaplanan gerçek kanıtlarla açıkla.

**Şimdiki native UI kapsamı:** İlişki Keşfi, Oyuncular, oyuncu detayı ve oyuncu puanlama ekranları yoktur. Oyuncu ilişkisi yalnızca gelecekteki öneri motorunun arka plan sinyali olarak tutulur.
