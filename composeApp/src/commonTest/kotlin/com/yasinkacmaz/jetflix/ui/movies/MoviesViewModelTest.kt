package com.yasinkacmaz.jetflix.ui.movies

import com.yasinkacmaz.jetflix.data.remote.MoviesResponse
import com.yasinkacmaz.jetflix.ui.filter.FilterDataStore
import com.yasinkacmaz.jetflix.ui.filter.FilterState
import com.yasinkacmaz.jetflix.ui.filter.MovieRequestOptionsMapper
import com.yasinkacmaz.jetflix.ui.filter.option.SortBy
import com.yasinkacmaz.jetflix.ui.movies.movie.Movie
import com.yasinkacmaz.jetflix.ui.movies.movie.MovieMapper
import com.yasinkacmaz.jetflix.ui.settings.Language
import com.yasinkacmaz.jetflix.ui.settings.LanguageDataStore
import com.yasinkacmaz.jetflix.util.FakeStringDataStore
import com.yasinkacmaz.jetflix.util.ViewModelTest
import com.yasinkacmaz.jetflix.util.client.FakeMovieClient
import com.yasinkacmaz.jetflix.util.json
import com.yasinkacmaz.jetflix.util.testPlatformInfo
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MoviesViewModelTest : ViewModelTest() {
    private val movieService = FakeMovieClient()
    private val filterDataStore = FilterDataStore(json, FakeStringDataStore())
    private val languageDataStore = LanguageDataStore(json, FakeStringDataStore(), testPlatformInfo)
    private val movieMapper = MovieMapper()
    private val movieRequestOptionsMapper = MovieRequestOptionsMapper()
    private val moviesPagingSource = MoviesPagingSource(movieService, movieMapper, movieRequestOptionsMapper)

    @Test
    fun `Should load first page when created`() = runTest {
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.uiState.value shouldBe MoviesUiState(
            movies = moviesOfPages(1),
            pagingState = PagingState.Success,
            page = 1,
            isLastPage = true,
        )
        movieService.fetchedMoviesPages shouldBe listOf(1)
    }

    @Test
    fun `Should show typed text immediately when searched`() = runTest {
        val moviesViewModel = createViewModel()

        moviesViewModel.onSearch("qu")

        moviesViewModel.uiState.value.searchQuery shouldBe "qu"
    }

    @Test
    fun `Should not search when query is shorter than minimum length`() = runTest {
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.onSearch("q")
        moviesViewModel.onSearch("qu")
        advanceUntilIdle()

        movieService.searchedQueries.shouldBeEmpty()
        movieService.fetchedMoviesPages shouldBe listOf(1)
    }

    @Test
    fun `Should search once typing pauses for the debounce duration`() = runTest {
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.onSearch("que")
        advanceTimeBy(200)
        moviesViewModel.onSearch("query")
        advanceTimeBy(299)
        movieService.searchedQueries.shouldBeEmpty()

        advanceTimeBy(2)

        movieService.searchedQueries shouldBe listOf("query")
        moviesViewModel.uiState.value.movies shouldBe movieService.searchResponse.toMovies()
    }

    @Test
    fun `Should reload unfiltered movies once when a long query is cleared`() = runTest {
        val moviesViewModel = createViewModel()
        moviesViewModel.onSearch("query")
        advanceUntilIdle()

        moviesViewModel.onSearch("")
        advanceUntilIdle()
        moviesViewModel.onSearch("q")
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 1)
        moviesViewModel.uiState.value.movies shouldBe moviesOfPages(1)
    }

    @Test
    fun `Should show the latest search when a previous search responds later`() = runTest {
        movieService.searchResponses["slow"] = searchResponse(id = 10)
        movieService.searchResponses["fast"] = searchResponse(id = 20)
        movieService.searchDelaysMillis["slow"] = 5_000
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.onSearch("slow")
        advanceTimeBy(301)
        moviesViewModel.onSearch("fast")
        advanceUntilIdle()

        movieService.searchedQueries shouldBe listOf("slow", "fast")
        moviesViewModel.uiState.value.movies shouldBe searchResponse(id = 20).toMovies()
    }

    @Test
    fun `Should reload exactly once when language changes`() = runTest {
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        languageDataStore.onLanguageSelected(Language(englishName = "Turkish", iso6391 = "tr", name = "Türkçe"))
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 1)
    }

    @Test
    fun `Should reload exactly once when filter changes`() = runTest {
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        filterDataStore.onFilterStateChanged(FilterState(sortBy = SortBy.VOTE_AVERAGE))
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 1)
    }

    @Test
    fun `Should append next page when more movies are requested`() = runTest {
        movieService.moviesTotalPages = 2
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.loadMore()
        advanceUntilIdle()

        moviesViewModel.uiState.value shouldBe MoviesUiState(
            movies = moviesOfPages(1, 2),
            pagingState = PagingState.Success,
            page = 2,
            isLastPage = true,
        )
    }

    @Test
    fun `Should ignore load more while a load is running`() = runTest {
        movieService.moviesTotalPages = 3
        movieService.fetchMoviesDelayMillis = 1_000
        val moviesViewModel = createViewModel()

        moviesViewModel.loadMore()
        advanceUntilIdle()
        movieService.fetchedMoviesPages shouldBe listOf(1)

        moviesViewModel.loadMore()
        moviesViewModel.loadMore()
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 2)
    }

    @Test
    fun `Should ignore load more after the last page`() = runTest {
        movieService.moviesTotalPages = 1
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.loadMore()
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1)
        moviesViewModel.uiState.value.pagingState shouldBe PagingState.Success
    }

    @Test
    fun `Should cancel loading more when request parameters change`() = runTest {
        movieService.moviesTotalPages = 3
        val moviesViewModel = createViewModel()
        advanceUntilIdle()
        movieService.fetchMoviesDelayMillis = 1_000

        moviesViewModel.loadMore()
        advanceTimeBy(500)
        movieService.fetchMoviesDelayMillis = 0
        filterDataStore.onFilterStateChanged(FilterState(sortBy = SortBy.VOTE_AVERAGE))
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 2, 1)
        moviesViewModel.uiState.value.movies shouldBe moviesOfPages(1)
        moviesViewModel.uiState.value.page shouldBe 1
    }

    @Test
    fun `Should show error without movies and retry first page when first page fails`() = runTest {
        movieService.fetchMoviesException = IOException()
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.uiState.value.pagingState.shouldBeInstanceOf<PagingState.Error>()
        moviesViewModel.uiState.value.movies.shouldBeEmpty()

        moviesViewModel.retry()
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 1)
        moviesViewModel.uiState.value.pagingState shouldBe PagingState.Success
        moviesViewModel.uiState.value.movies shouldBe moviesOfPages(1)
    }

    @Test
    fun `Should keep loaded movies and retry same page when a later page fails`() = runTest {
        movieService.moviesTotalPages = 3
        val moviesViewModel = createViewModel()
        advanceUntilIdle()
        movieService.fetchMoviesException = IOException()

        moviesViewModel.loadMore()
        advanceUntilIdle()

        moviesViewModel.uiState.value.pagingState.shouldBeInstanceOf<PagingState.Error>()
        moviesViewModel.uiState.value.movies shouldBe moviesOfPages(1)

        moviesViewModel.retry()
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 2, 2)
        moviesViewModel.uiState.value.pagingState shouldBe PagingState.Success
        moviesViewModel.uiState.value.movies shouldBe moviesOfPages(1, 2)
    }

    @Test
    fun `Should clear movies and keep the searched query when a search has no results`() = runTest {
        movieService.searchResponses["nothing"] = movieService.searchResponse.copy(movies = emptyList())
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.onSearch(" nothing ")
        advanceUntilIdle()
        moviesViewModel.onSearch(" nothing else")

        val uiState = moviesViewModel.uiState.value
        uiState.movies.shouldBeEmpty()
        uiState.pagingState shouldBe PagingState.Success
        uiState.resultsQuery shouldBe "nothing"
        uiState.isLastPage shouldBe true
    }

    @Test
    fun `Should clear movies without a results query when filtered movies are empty`() = runTest {
        val moviesViewModel = createViewModel()
        advanceUntilIdle()
        movieService.emptyMoviesPages += 1

        filterDataStore.onFilterStateChanged(FilterState(sortBy = SortBy.VOTE_AVERAGE))
        advanceUntilIdle()

        val uiState = moviesViewModel.uiState.value
        uiState.movies.shouldBeEmpty()
        uiState.pagingState shouldBe PagingState.Success
        uiState.resultsQuery shouldBe ""
    }

    @Test
    fun `Should keep movies and stop paging when a later page is empty`() = runTest {
        movieService.moviesTotalPages = 3
        movieService.emptyMoviesPages += 2
        val moviesViewModel = createViewModel()
        advanceUntilIdle()

        moviesViewModel.loadMore()
        advanceUntilIdle()
        moviesViewModel.loadMore()
        advanceUntilIdle()

        movieService.fetchedMoviesPages shouldBe listOf(1, 2)
        moviesViewModel.uiState.value.movies shouldBe moviesOfPages(1)
        moviesViewModel.uiState.value.isLastPage shouldBe true
        moviesViewModel.uiState.value.pagingState shouldBe PagingState.Success
    }

    private fun createViewModel() = MoviesViewModel(filterDataStore, languageDataStore, moviesPagingSource)

    private fun moviesOfPages(vararg pages: Int): List<Movie> = pages.flatMap {
        movieService.moviesResponse(it).toMovies()
    }

    private fun searchResponse(id: Int) = movieService.searchResponse.copy(
        movies = movieService.searchResponse.movies.map { it.copy(id = id) },
    )

    private fun MoviesResponse.toMovies(): List<Movie> = movies.map(movieMapper::map)
}
