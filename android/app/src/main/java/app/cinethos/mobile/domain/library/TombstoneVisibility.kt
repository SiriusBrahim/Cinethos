package app.cinethos.mobile.domain.library

import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import app.cinethos.mobile.data.local.entity.TombstoneEntity

/**
 * P2-9 — canlı satır ↔ tombstone görünürlük kuralı.
 *
 * Seçilen kural (b): satır veritabanında kalır (veri kaybı yok), ama kütüphane
 * görünümü onu gizler; kullanıcıya çelişki yedek içe aktarma önizlemesindeki
 * `BackupConflictInfo` ile gösterilir.
 *
 * Ayrıntılar:
 *  - Tombstone kanıtlı biçimde daha yeniyse (`deletedAt > item effective`)
 *    satır kütüphanede görünmez. Silinen yapım sessizce geri dirilmez.
 *  - Tombstone daha eski veya eşitse satır görünür (bilinçli yeniden ekleme).
 *  - Zaman damgası okunamıyorsa karşılaştırma yapılmaz; satır korunur. Kanıtsız
 *    bir zaman damgası yüzünden kayıt gizlenmez.
 *
 * HTML `mergeBackup` karşılaştırması: web canlı satırı tombstone'dan yeni
 * gördüğünde tombstone'u çözer; daha yeni tombstone'u canlı satıra uygulamaz.
 * Android burada daha muhafazakâr davranır: satırı silmez, yalnız gizler; böylece
 * yedek birleştirmede hiçbir kayıt yok edilmez.
 */
object TombstoneVisibility {

    fun visibleItems(
        items: List<SavedItemEntity>,
        tombstones: List<TombstoneEntity>
    ): List<SavedItemEntity> {
        if (tombstones.isEmpty()) return items
        val deletedAtByKey: Map<String, Long> = tombstones.mapNotNull { tombstone ->
            val deletedMs = IsoTime.parseIso(tombstone.deletedAt) ?: return@mapNotNull null
            "${tombstone.profileId}:${tombstone.mediaKey}" to deletedMs
        }.toMap()

        return items.filter { item ->
            val deletedMs = deletedAtByKey["${item.profileId}:${item.mediaType}:${item.mediaId}"]
                ?: return@filter true
            val itemMs = ItemTimestamps.effectiveMs(item) ?: return@filter true
            // Yalnız kanıtlı biçimde daha yeni tombstone satırı gizler.
            deletedMs <= itemMs
        }
    }
}
