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

/**
 * Base class for tests that run code on Dispatchers.Main (ViewModels).
 *
 * Every dispatcher of a test is built from one [testScheduler]. `runTest` picks the scheduler of the Main
 * dispatcher, so virtual time (`advanceTimeBy`, `delay`) is shared by the test body, the ViewModel and the fakes.
 * The default dispatcher is unconfined: coroutines run eagerly and tests can assert right after a call.
 * Pass `::StandardTestDispatcher` when a test needs to control when coroutines run.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ViewModelTest(
    createDispatcher: (TestCoroutineScheduler) -> TestDispatcher = { UnconfinedTestDispatcher(it) },
) {
    protected val testScheduler = TestCoroutineScheduler()
    protected val testDispatcher = createDispatcher(testScheduler)
    protected val appDispatchers = testAppDispatchers(testDispatcher)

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
