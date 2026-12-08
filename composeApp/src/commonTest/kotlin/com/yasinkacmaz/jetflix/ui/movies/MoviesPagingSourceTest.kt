package com.yasinkacmaz.jetflix.ui.movies

import com.yasinkacmaz.jetflix.ui.filter.FilterState
import com.yasinkacmaz.jetflix.ui.filter.MovieRequestOptionsMapper
import com.yasinkacmaz.jetflix.ui.movies.movie.MovieMapper
import com.yasinkacmaz.jetflix.util.client.FakeMovieClient
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.test.Test
import kotlinx.coroutines.test.runTest

class MoviesPagingSourceTest {

    private val movieService = FakeMovieClient()

    private val movieMapper = MovieMapper()
    private val movieRequestOptionsMapper = MovieRequestOptionsMapper()

    private val moviesPagingSource = MoviesPagingSource(movieService, movieMapper, movieRequestOptionsMapper)

    @Test
    fun `Should call movies endpoint when query is empty`() = runTest {
        val loadResult = moviesPagingSource.load(1, "", FilterState())

        loadResult.shouldBeInstanceOf<MoviesPagingSource.LoadResult>()
        loadResult.movies shouldBe movieService.moviesResponse.movies.map(movieMapper::map)
    }

    @Test
    fun `Should call search endpoint when query is not empty`() = runTest {
        val loadResult = moviesPagingSource.load(1, "query", FilterState())

        loadResult.shouldBeInstanceOf<MoviesPagingSource.LoadResult>()
        loadResult.movies shouldBe movieService.searchResponse.movies.map(movieMapper::map)
    }
}
