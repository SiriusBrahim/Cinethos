package app.cinethos.mobile.data.migration

import android.content.Context
import android.os.Looper
import android.webkit.WebView
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LegacyWebStorageReaderTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    private class TestWebView(context: Context) : WebView(context) {
        val destroyCount = AtomicInteger(0)
        val stopCount = AtomicInteger(0)
        val destroyThreads = mutableListOf<Long>()
        val javascriptInterfaces = mutableListOf<Any>()

        override fun addJavascriptInterface(obj: Any, name: String) {
            javascriptInterfaces.add(obj)
            super.addJavascriptInterface(obj, name)
        }

        override fun stopLoading() {
            stopCount.incrementAndGet()
            super.stopLoading()
        }

        override fun destroy() {
            destroyCount.incrementAndGet()
            synchronized(destroyThreads) { destroyThreads.add(Thread.currentThread().id) }
            super.destroy()
        }
    }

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

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun createdWebViewIsCleanedUpOnCancel() = runTest {
        val factoryCalls = AtomicInteger(0)
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            factoryCalls.incrementAndGet()
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val job = launch { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        job.cancel()
        job.join()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1, factoryCalls.get())
        val webView = holder.get()!!
        assertEquals(1, webView.stopCount.get())
        assertEquals(1, webView.destroyCount.get())
        assertTrue(webView.destroyThreads.all { it == Looper.getMainLooper().thread.id })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun destroyRunsExactlyOnce() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val job = launch { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        job.cancel()
        job.join()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(1, holder.get()!!.destroyCount.get())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun successfulReadCleansUpWebView() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)
        post.invoke(bridge, """{"localStorage":{"a":"b"}}""")

        shadowOf(Looper.getMainLooper()).idle()
        val result = deferred.await()
        assertTrue(result is LegacyWebStorageReadResult.SuccessWithData)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, webView.destroyCount.get())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun timeoutAndCallbackProduceSingleResult() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)
        post.invoke(bridge, """{"localStorage":{"a":"b"}}""")

        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
        val result = deferred.await()
        assertTrue(
            result is LegacyWebStorageReadResult.SuccessWithData ||
                result is LegacyWebStorageReadResult.Timeout
        )
        assertEquals(1, webView.destroyCount.get())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun createErrorReturnsReadFailedAndCleansUp() = runTest {
        val reader = LegacyWebStorageReader(context) { throw IllegalStateException("boom") }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        val result = deferred.await()

        assertTrue(result is LegacyWebStorageReadResult.ReadFailed)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun race_timeoutAndCallbackFromDifferentThreads() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)

        // Launch callback from a worker thread while the main test thread advances
        // virtual time toward the timeout. Both try to complete the coroutine.
        val start = CountDownLatch(1)
        val workerFinished = CountDownLatch(1)
        Thread {
            start.await()
            runCatching { post.invoke(bridge, """{"localStorage":{"a":"b"}}""") }
            workerFinished.countDown()
        }.start()
        start.countDown()

        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
        assertTrue(workerFinished.await(2, TimeUnit.SECONDS))
        shadowOf(Looper.getMainLooper()).idle()

        val result = runCatching { deferred.await() }.getOrNull()
        assertTrue(
            result is LegacyWebStorageReadResult.SuccessWithData ||
                result is LegacyWebStorageReadResult.Timeout
        )
        assertEquals(1, webView.destroyCount.get())
        assertEquals(1, webView.stopCount.get())
        assertTrue(webView.destroyThreads.all { it == Looper.getMainLooper().thread.id })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun race_callbackJustBeforeTimeoutWins() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)
        post.invoke(bridge, """{"localStorage":{"a":"b"}}""")

        shadowOf(Looper.getMainLooper()).idle()
        // Timeout was cancelled by the winning callback; advancing time must not
        // trigger a second completion or cleanup.
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
        shadowOf(Looper.getMainLooper()).idle()

        val result = deferred.await()
        assertTrue(result is LegacyWebStorageReadResult.SuccessWithData)
        assertEquals(1, webView.destroyCount.get())
        assertEquals(1, webView.stopCount.get())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun race_callbackJustAfterTimeoutLoses() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        // Timeout fires first.
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
        shadowOf(Looper.getMainLooper()).idle()

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)
        // Late callback must not produce a second result or cleanup.
        post.invoke(bridge, """{"localStorage":{"a":"b"}}""")
        shadowOf(Looper.getMainLooper()).idle()

        val result = deferred.await()
        assertTrue(result is LegacyWebStorageReadResult.Timeout)
        assertEquals(1, webView.destroyCount.get())
        assertEquals(1, webView.stopCount.get())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun race_lateTimeoutAfterCallbackDoesNotCleanupAgain() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)
        post.invoke(bridge, """{"localStorage":{"a":"b"}}""")
        shadowOf(Looper.getMainLooper()).idle()
        val result = deferred.await()
        assertTrue(result is LegacyWebStorageReadResult.SuccessWithData)

        // Any pending timeout runnable must have been removed; advancing time
        // must not trigger a second destroy/stopLoading.
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, webView.destroyCount.get())
        assertEquals(1, webView.stopCount.get())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun race_lateCallbackAfterTimeoutDoesNotProduceSecondResult() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val deferred = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
        shadowOf(Looper.getMainLooper()).idle()
        val result = deferred.await()
        assertTrue(result is LegacyWebStorageReadResult.Timeout)

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)
        post.invoke(bridge, """{"localStorage":{"a":"b"}}""")
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, webView.destroyCount.get())
        assertEquals(1, webView.stopCount.get())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun race_cancellationWithCallbackAndTimeout() = runTest {
        val created = CountDownLatch(1)
        val holder = AtomicReference<TestWebView>()
        val reader = LegacyWebStorageReader(context) { ctx ->
            TestWebView(ctx).also {
                holder.set(it)
                created.countDown()
            }
        }

        val job = async { reader.read() }
        advanceUntilIdle()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(created.await(2, TimeUnit.SECONDS))

        val webView = holder.get()!!
        val bridge = webView.javascriptInterfaces.first()
        val post = bridge::class.java.getDeclaredMethod("post", String::class.java)

        val start = CountDownLatch(1)
        val workerFinished = CountDownLatch(1)
        Thread {
            start.await()
            Thread.sleep(5)
            runCatching { post.invoke(bridge, """{"localStorage":{"a":"b"}}""") }
            workerFinished.countDown()
        }.start()
        start.countDown()

        job.cancel()
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(10))
        assertTrue(workerFinished.await(2, TimeUnit.SECONDS))
        shadowOf(Looper.getMainLooper()).idle()

        var cancelled = false
        try {
            job.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            cancelled = true
        } catch (e: Exception) {
            // Any non-cancellation failure is unexpected.
        }
        assertTrue(cancelled || job.isCancelled)
        assertEquals(1, webView.destroyCount.get())
        assertEquals(1, webView.stopCount.get())
        assertTrue(webView.destroyThreads.all { it == Looper.getMainLooper().thread.id })
    }

    @Test
    fun parseDumpHandlesEmptyAndError() {
        val empty = LegacyWebStorageReader.parseDump("""{"localStorage":{}}""")
        assertTrue(empty is LegacyWebStorageReadResult.SuccessEmpty)

        val err = LegacyWebStorageReader.parseDump("""{"localStorage":{},"error":"boom"}""")
        assertTrue(err is LegacyWebStorageReadResult.ReadFailed)
    }
}