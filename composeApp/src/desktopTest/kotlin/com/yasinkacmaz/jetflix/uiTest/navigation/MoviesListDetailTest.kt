package com.yasinkacmaz.jetflix.uiTest.navigation

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.yasinkacmaz.jetflix.JetflixApp
import com.yasinkacmaz.jetflix.data.local.LocalDataStore
import com.yasinkacmaz.jetflix.data.service.ConfigurationService
import com.yasinkacmaz.jetflix.data.service.MovieService
import com.yasinkacmaz.jetflix.data.service.PersonService
import com.yasinkacmaz.jetflix.di.appModule
import com.yasinkacmaz.jetflix.di.dataModule
import com.yasinkacmaz.jetflix.di.viewModelModule
import com.yasinkacmaz.jetflix.ui.navigation.Screen
import com.yasinkacmaz.jetflix.util.FakeStringDataStore
import com.yasinkacmaz.jetflix.util.client.FakeConfigurationClient
import com.yasinkacmaz.jetflix.util.client.FakeMovieClient
import com.yasinkacmaz.jetflix.util.client.FakePersonClient
import com.yasinkacmaz.jetflix.util.json
import com.yasinkacmaz.jetflix.util.testPlatformInfo
import io.kotest.matchers.shouldBe
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

@OptIn(ExperimentalTestApi::class)
class MoviesListDetailTest {

    private val movieService = FakeMovieClient()
    private val movieTitle = movieService.movieDetailResponse.title
    private val backStack = mutableStateListOf<Screen>(Screen.Movies)

    private val fakesModule = module {
        single { json }
        single { testPlatformInfo }
        factory<LocalDataStore> { FakeStringDataStore() }
        single<MovieService> { movieService }
        single<ConfigurationService> { FakeConfigurationClient() }
        single<PersonService> { FakePersonClient() }
    }

    @BeforeTest
    fun setUp() {
        startKoin { modules(fakesModule, appModule, dataModule, viewModelModule) }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `Should show list and detail placeholder side by side on a wide window`() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = HEIGHT) {
            setContent { JetflixApp(backStack = backStack) }

            onNodeWithText(SEARCH_PLACEHOLDER, useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText(NO_MOVIE_SELECTED, useUnmergedTree = true).assertIsDisplayed()
        }

    @Test
    fun `Should show detail next to the list when a movie is selected on a wide window`() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = HEIGHT) {
            setContent { JetflixApp(backStack = backStack) }

            onNodeWithText(MOVIE_RATE, useUnmergedTree = true).performClick()

            backStack.toList() shouldBe listOf(Screen.Movies, Screen.MovieDetail(MOVIE_ID))
            onNodeWithText(movieTitle, useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText(SEARCH_PLACEHOLDER, useUnmergedTree = true).assertIsDisplayed()
        }

    @Test
    fun `Should replace the selected detail when another movie is selected on a wide window`() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = HEIGHT) {
            backStack.add(Screen.MovieDetail(OTHER_MOVIE_ID))
            setContent { JetflixApp(backStack = backStack) }

            onNodeWithText(MOVIE_RATE, useUnmergedTree = true).performClick()

            backStack.toList() shouldBe listOf(Screen.Movies, Screen.MovieDetail(MOVIE_ID))
        }

    @Test
    fun `Should return to the placeholder when the detail is closed on a wide window`() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = HEIGHT) {
            backStack.add(Screen.MovieDetail(MOVIE_ID))
            setContent { JetflixApp(backStack = backStack) }

            onNodeWithContentDescription(BACK, useUnmergedTree = true).performClick()

            backStack.toList() shouldBe listOf(Screen.Movies)
            onNodeWithText(NO_MOVIE_SELECTED, useUnmergedTree = true).assertIsDisplayed()
        }

    @Test
    fun `Should show only the list on a compact window`() =
        runDesktopComposeUiTest(width = COMPACT_WIDTH, height = HEIGHT) {
            setContent { JetflixApp(backStack = backStack) }

            onNodeWithText(SEARCH_PLACEHOLDER, useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText(NO_MOVIE_SELECTED, useUnmergedTree = true).assertDoesNotExist()
        }

    @Test
    fun `Should replace the list with the detail when a movie is selected on a compact window`() =
        runDesktopComposeUiTest(width = COMPACT_WIDTH, height = HEIGHT) {
            setContent { JetflixApp(backStack = backStack) }

            onNodeWithText(MOVIE_RATE, useUnmergedTree = true).performClick()

            backStack.toList() shouldBe listOf(Screen.Movies, Screen.MovieDetail(MOVIE_ID))
            onNodeWithText(movieTitle, useUnmergedTree = true).assertIsDisplayed()
            onNodeWithText(SEARCH_PLACEHOLDER, useUnmergedTree = true).assertDoesNotExist()
        }

    private companion object {
        const val WIDE_WIDTH = 1400
        const val COMPACT_WIDTH = 400
        const val HEIGHT = 900
        const val MOVIE_ID = 1
        const val OTHER_MOVIE_ID = 2
        const val MOVIE_RATE = "1.1"
        const val BACK = "Back"
        const val SEARCH_PLACEHOLDER = "Search Movies"
        const val NO_MOVIE_SELECTED = "Select a movie to view details"
    }
}
