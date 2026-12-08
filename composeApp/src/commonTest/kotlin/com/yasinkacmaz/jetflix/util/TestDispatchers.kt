package com.yasinkacmaz.jetflix.util

import kotlinx.coroutines.test.TestDispatcher

fun testAppDispatchers(testDispatcher: TestDispatcher) = AppDispatchers(main = testDispatcher, default = testDispatcher)
