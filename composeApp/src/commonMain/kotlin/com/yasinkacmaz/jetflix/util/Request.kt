package com.yasinkacmaz.jetflix.util

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

suspend inline fun <reified T> HttpResponse.parseBody(dispatcher: CoroutineDispatcher): T =
    withContext(dispatcher) { body() }
