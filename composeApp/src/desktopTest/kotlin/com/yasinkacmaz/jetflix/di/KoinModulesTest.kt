package com.yasinkacmaz.jetflix.di

import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import kotlin.test.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

@OptIn(KoinExperimentalAPI::class)
class KoinModulesTest {

    @Test
    fun `Should resolve every dependency declared in Koin modules`() {
        val appModules = module {
            includes(appModule, platformModule, dataModule, networkModule, servicesModule, viewModelModule)
        }

        appModules.verify(
            extraTypes = listOf(
                // Created by Ktor inside the HttpClient definition
                HttpClientEngine::class,
                HttpClientConfig::class,
                // Runtime parameters: movie id and person id
                Int::class,
            ),
        )
    }
}
