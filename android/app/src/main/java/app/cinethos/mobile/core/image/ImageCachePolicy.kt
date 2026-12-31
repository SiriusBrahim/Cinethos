package app.cinethos.mobile.core.image

/**
 * Poster ve arka plan görselleri için sınırlı Coil önbelleği.
 *
 * - Bellek önbelleği azami yığının dörtte biri; en az 8 MB, en çok 64 MB.
 * - Disk önbelleği uygulamanın cache dizininde en çok 64 MB.
 * Böylece önbellek kontrolsüz büyümez; Coil aynı URL'yi ikinci kez indirmez.
 */
object ImageCachePolicy {
    const val MIN_MEMORY_CACHE_BYTES = 8L * 1024 * 1024
    const val MAX_MEMORY_CACHE_BYTES = 64L * 1024 * 1024
    const val DISK_CACHE_BYTES = 64L * 1024 * 1024
    const val DISK_CACHE_DIR = "image_cache"

    fun memoryCacheBytes(
        maxHeapBytes: Long = Runtime.getRuntime().maxMemory()
    ): Long = (maxHeapBytes / 4).coerceIn(MIN_MEMORY_CACHE_BYTES, MAX_MEMORY_CACHE_BYTES)
}
