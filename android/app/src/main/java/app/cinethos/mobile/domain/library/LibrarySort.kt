package app.cinethos.mobile.domain.library

import java.text.Collator
import java.util.Locale

/**
 * Kütüphane sıralama sözleşmesi (Faz 4, A4 devri).
 *
 * HTML `src/app/displayed-items.ts` list sekmesindeki seçeneklerin Android
 * karşılığıdır: `recent` (liste için "Eklenme Tarihi (Yeni)"), `title` (TR
 * yerelleştirmesiyle A-Z) ve `rating` (TMDB ortalama puanı, azalan).
 *
 * Android'e özgü ek: [RECENT] "son etkinlik" sırası. A4'te tamamlanan zaman
 * damgalarının (status/rating değişimi, tamamlanma, izleme, puan, eklenme)
 * en yenisi kullanılır. Bu sıra varsayılandır; böylece kütüphane davranışı
 * Faz 2/3'teki `updatedAt` azalan sırasından görünür biçimde değişmez.
 *
 * Kurallar:
 * - Eksik zaman veya puan değeri her zaman listenin sonuna düşer; uydurma
 *   değer üretilmez.
 * - Eşitlikte sıra deterministiktir: başlık, medya türü, medya kimliği.
 * - [LibraryFilter.UPCOMING] listesi bu seçenekleri yok sayar; yaklaşanlar
 *   her zaman yayın tarihine göre artan sırada kalır (HTML ile aynı).
 */
enum class LibrarySort(val label: String) {
    RECENT("Son etkinlik"),
    ADDED("Eklenme (yeni)"),
    TITLE("Başlık (A-Z)"),
    RATING("Puan");

    companion object {
        /** Varsayılan: en son etkileşim üstte. */
        val DEFAULT: LibrarySort = RECENT
    }
}

/**
 * Sıralamada kullanılan alanlar. Domain katmanı UI modeline bağlı kalmaz;
 * `ui/model/LibrarySorting.kt` bu anahtarı `MediaUi`'den üretir.
 */
data class LibrarySortKey(
    val title: String,
    val mediaType: String,
    val mediaId: String,
    val addedAtMs: Long? = null,
    val activityAtMs: Long? = null,
    val voteAverage: Double? = null
)

object LibrarySorter {
    /**
     * [items] listesini [sort] sözleşmesine göre sıralar. Girdi değiştirilmez;
     * yeni bir liste döner.
     */
    fun <T> sort(items: List<T>, sort: LibrarySort, key: (T) -> LibrarySortKey): List<T> {
        // Collator thread-safe değildir; her çağrıda yerel örnek üretilir.
        val collator = Collator.getInstance(Locale.forLanguageTag("tr")).apply {
            strength = Collator.PRIMARY
        }
        val byTitle = Comparator<T> { a, b -> collator.compare(key(a).title, key(b).title) }
        val tieBreaker = byTitle
            .then(Comparator { a, b -> key(a).mediaType.compareTo(key(b).mediaType) })
            .then(Comparator { a, b -> key(a).mediaId.compareTo(key(b).mediaId) })

        val primary = when (sort) {
            LibrarySort.RECENT -> descendingLong { key(it).activityAtMs }
            LibrarySort.ADDED -> descendingLong { key(it).addedAtMs }
            LibrarySort.TITLE -> byTitle
            LibrarySort.RATING -> descendingDouble { key(it).voteAverage }
        }
        return items.sortedWith(primary.then(tieBreaker))
    }

    /** Büyükten küçüğe; `null` değerler sonda. */
    private fun <T> descendingLong(selector: (T) -> Long?): Comparator<T> = Comparator { a, b ->
        val left = selector(a)
        val right = selector(b)
        when {
            left == null && right == null -> 0
            left == null -> 1
            right == null -> -1
            else -> right.compareTo(left)
        }
    }

    /** Büyükten küçüğe; `null` değerler sonda. */
    private fun <T> descendingDouble(selector: (T) -> Double?): Comparator<T> = Comparator { a, b ->
        val left = selector(a)
        val right = selector(b)
        when {
            left == null && right == null -> 0
            left == null -> 1
            right == null -> -1
            else -> right.compareTo(left)
        }
    }
}
