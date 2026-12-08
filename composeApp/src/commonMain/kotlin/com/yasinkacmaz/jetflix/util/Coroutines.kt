package com.yasinkacmaz.jetflix.util

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * [runCatching] for suspend code: failures are returned as a [Result], but cancellation of the calling
 * coroutine is rethrown so that structured concurrency keeps working.
 */
suspend inline fun <T> runSuspendCatching(block: () -> T): Result<T> = try {
    Result.success(block())
} catch (exception: Exception) {
    currentCoroutineContext().ensureActive()
    Result.failure(exception)
}
