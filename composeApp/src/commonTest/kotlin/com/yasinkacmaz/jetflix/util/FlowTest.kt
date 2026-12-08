package com.yasinkacmaz.jetflix.util

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/**
 * Collects the flow for the rest of the test and returns the list that receives its values.
 * The collector runs in the test's background scope, so it is cancelled when the test ends.
 */
@OptIn(ExperimentalCoroutinesApi::class)
context(testScope: TestScope)
fun <T> Flow<T>.test(): List<T> {
    val values = mutableListOf<T>()
    onEach(values::add)
        .launchIn(testScope.backgroundScope + UnconfinedTestDispatcher(testScope.testScheduler))
    return values
}
