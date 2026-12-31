package app.cinethos.mobile.core.image

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCachePolicyTest {
    @Test
    fun `memory cache stays inside safe bounds`() {
        assertEquals(
            ImageCachePolicy.MIN_MEMORY_CACHE_BYTES,
            ImageCachePolicy.memoryCacheBytes(4L * 1024 * 1024)
        )
        assertEquals(
            ImageCachePolicy.MAX_MEMORY_CACHE_BYTES,
            ImageCachePolicy.memoryCacheBytes(2L * 1024 * 1024 * 1024)
        )
        assertEquals(
            16L * 1024 * 1024,
            ImageCachePolicy.memoryCacheBytes(64L * 1024 * 1024)
        )
    }

    @Test
    fun `disk cache is explicitly bounded`() {
        assertTrue(ImageCachePolicy.DISK_CACHE_BYTES in 32L * 1024 * 1024..128L * 1024 * 1024)
        assertEquals("image_cache", ImageCachePolicy.DISK_CACHE_DIR)
    }
}
