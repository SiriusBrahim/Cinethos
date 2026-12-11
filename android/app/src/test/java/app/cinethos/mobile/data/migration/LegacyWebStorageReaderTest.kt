package app.cinethos.mobile.data.migration

import android.content.Context
import android.webkit.WebView
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LegacyWebStorageReaderTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun cancelBeforeSetupDoesNotCreateWebView() = runTest {
        val factoryCalls = AtomicInteger(0)
        val reader = LegacyWebStorageReader(context) { ctx ->
            factoryCalls.incrementAndGet()
            WebView(ctx)
        }

        val job = launch {
            reader.read()
        }
        // Cancel immediately before the main looper runs setup.
        job.cancel()
        job.join()

        assertEquals(0, factoryCalls.get())
    }

    @Test
    fun parseDumpHandlesEmptyAndError() {
        val empty = LegacyWebStorageReader.parseDump("""{"localStorage":{}}""")
        assertTrue(empty is LegacyWebStorageReadResult.SuccessEmpty)

        val err = LegacyWebStorageReader.parseDump("""{"localStorage":{},"error":"boom"}""")
        assertTrue(err is LegacyWebStorageReadResult.ReadFailed)
    }
}