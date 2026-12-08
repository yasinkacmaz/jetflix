package com.yasinkacmaz.jetflix.util

import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException

class CoroutinesTest {

    @Test
    fun `Should return success when block succeeds`() = runTest {
        runSuspendCatching { 1 } shouldBe Result.success(1)
    }

    @Test
    fun `Should return failure when block throws`() = runTest {
        val exception = IOException()

        runSuspendCatching { throw exception } shouldBe Result.failure(exception)
    }

    @Test
    fun `Should rethrow cancellation instead of returning failure`() = runTest {
        var result: Result<Nothing>? = null
        val job = launch {
            result = runSuspendCatching { awaitCancellation() }
        }
        testScheduler.runCurrent()

        job.cancelAndJoin()

        result shouldBe null
    }
}
