package app.cinethos.mobile.domain.library

import app.cinethos.mobile.core.time.IsoTime
import app.cinethos.mobile.data.local.entity.SavedItemEntity
import org.json.JSONObject

/**
 * HTML `getSavedItemEffectiveTimestampMs` karşılığı: bir kaydın son etkileşim
 * zamanı. Canlı kayıt ↔ tombstone çakışmasında hangi tarafın daha yeni olduğunu
 * belirlemek için kullanılır.
 */
object ItemTimestamps {
    fun effectiveMs(item: SavedItemEntity): Long? {
        val json = runCatching { JSONObject(item.payloadJson) }.getOrNull()
        // A4 — HTML `dashboard.ts` etkinlik alanlarının tamamı okunur:
        // completedAt, watchedAt, ratedAt, addedAt, firstAddedAt ve updatedAt.
        // Alanların hiçbiri yoksa null döner; uydurma zaman üretilmez.
        val candidates = listOfNotNull(
            json?.optString("status_changed_at")?.takeIf { it.isNotBlank() },
            json?.optString("rating_changed_at")?.takeIf { it.isNotBlank() },
            json?.optString("completedAt")?.takeIf { it.isNotBlank() },
            json?.optString("watchedAt")?.takeIf { it.isNotBlank() },
            json?.optString("ratedAt")?.takeIf { it.isNotBlank() },
            json?.optString("addedAt")?.takeIf { it.isNotBlank() },
            json?.optString("added_at")?.takeIf { it.isNotBlank() },
            json?.optString("firstAddedAt")?.takeIf { it.isNotBlank() },
            json?.optString("updatedAt")?.takeIf { it.isNotBlank() },
            item.updatedAt
        )
        return candidates.mapNotNull { IsoTime.parseIso(it) }.maxOrNull()
    }
}
