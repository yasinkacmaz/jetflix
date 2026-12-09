package com.yasinkacmaz.jetflix.uiTest.movies

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.yasinkacmaz.jetflix.ui.movies.MoviesScreenContent
import com.yasinkacmaz.jetflix.ui.movies.MoviesUiState
import com.yasinkacmaz.jetflix.ui.movies.PagingState
import com.yasinkacmaz.jetflix.ui.movies.movie.Movie
import com.yasinkacmaz.jetflix.uiTest.util.setTestContent
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlinx.io.IOException

@OptIn(ExperimentalTestApi::class)
class MoviesScreenTest {

    private val movie = Movie(
        id = 1,
        name = "Movie Name",
        releaseDate = "01.03.1337",
        posterPath = "",
        voteAverage = 9.24,
        voteCount = 1337,
    )

    @Test
    fun `Should render loading state when there are no movies`() = runComposeUiTest {
        setTestContent {
            MoviesScreenContent(uiState = MoviesUiState(pagingState = PagingState.Loading))
        }

        onNodeWithText("Fetching Movies", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `Should render movies and typed search query`() = runComposeUiTest {
        val uiState = MoviesUiState(
            movies = listOf(movie),
            pagingState = PagingState.Success,
            searchQuery = "typed query",
        )

        setTestContent {
            MoviesScreenContent(uiState = uiState)
        }

        onNodeWithText(movie.name, useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("typed query", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `Should render empty state with the query the results belong to`() = runComposeUiTest {
        val uiState = MoviesUiState(
            pagingState = PagingState.Success,
            searchQuery = "typed query",
            resultsQuery = "searched query",
        )

        setTestContent {
            MoviesScreenContent(uiState = uiState)
        }

        onNodeWithText("No results for \"searched query\"", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `Should call retry when try again clicked in error state`() = runComposeUiTest {
        var retryCount = 0

        setTestContent {
            MoviesScreenContent(
                uiState = MoviesUiState(pagingState = PagingState.Error(IOException())),
                onRetryClicked = { retryCount++ },
            )
        }

        onNodeWithText("Unable to fetch movies. Please try again!", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Try Again", ignoreCase = true, useUnmergedTree = true).performClick()

        retryCount shouldBe 1
    }
}
