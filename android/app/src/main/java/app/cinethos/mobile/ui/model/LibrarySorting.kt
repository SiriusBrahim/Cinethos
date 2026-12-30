package app.cinethos.mobile.ui.model

import app.cinethos.mobile.domain.library.LibrarySort
import app.cinethos.mobile.domain.library.LibrarySortKey
import app.cinethos.mobile.domain.library.LibrarySorter

/**
 * Kütüphane sıralamasının UI bağlantısı. Domain sözleşmesi
 * (`domain/library/LibrarySort.kt`) `MediaUi`'yi tanımaz; anahtar burada
 * üretilir.
 */

fun MediaUi.toLibrarySortKey(): LibrarySortKey = LibrarySortKey(
    title = title,
    mediaType = mediaType,
    mediaId = mediaId,
    addedAtMs = addedAtMs,
    activityAtMs = activityAtMs,
    voteAverage = voteAverage
)

fun sortLibrary(items: List<MediaUi>, sort: LibrarySort = LibrarySort.DEFAULT): List<MediaUi> =
    LibrarySorter.sort(items, sort) { it.toLibrarySortKey() }
