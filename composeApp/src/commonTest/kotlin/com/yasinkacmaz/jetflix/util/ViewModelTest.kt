package com.yasinkacmaz.jetflix.util

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
abstract class ViewModelTest(
    createDispatcher: (TestCoroutineScheduler) -> TestDispatcher = { UnconfinedTestDispatcher(it) },
) {
    protected val testScheduler = TestCoroutineScheduler()
    protected val testDispatcher = createDispatcher(testScheduler)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        testScheduler.advanceUntilIdle()
        Dispatchers.resetMain()
    }
}
