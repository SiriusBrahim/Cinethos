package app.cinethos.mobile.core.coroutines

import kotlinx.coroutines.CancellationException

/**
 * `runCatching` for suspend blocks that never swallows coroutine cancellation.
 *
 * Ordinary failures become [Result.failure]; [CancellationException] is always
 * rethrown so a cancelled screen or ViewModel stops immediately.
 */
suspend fun <T> runSuspendCatching(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        Result.failure(error)
    }
