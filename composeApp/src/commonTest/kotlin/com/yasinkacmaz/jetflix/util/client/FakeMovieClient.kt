package com.yasinkacmaz.jetflix.util.client

import com.yasinkacmaz.jetflix.data.remote.CreditsResponse
import com.yasinkacmaz.jetflix.data.remote.Genre
import com.yasinkacmaz.jetflix.data.remote.GenresResponse
import com.yasinkacmaz.jetflix.data.remote.ImagesResponse
import com.yasinkacmaz.jetflix.data.remote.MovieDetailResponse
import com.yasinkacmaz.jetflix.data.remote.MovieResponse
import com.yasinkacmaz.jetflix.data.remote.MoviesResponse
import com.yasinkacmaz.jetflix.data.service.MovieService
import com.yasinkacmaz.jetflix.util.parseJson
import com.yasinkacmaz.jetflix.util.resource.creditsJson
import com.yasinkacmaz.jetflix.util.resource.imagesJson
import com.yasinkacmaz.jetflix.util.resource.movieDetailJson
import kotlinx.coroutines.delay

class FakeMovieClient : MovieService {
    val genre = Genre(1, "Name")
    var fetchGenresException: Exception? = null
    var movieDetailException: Exception? = null
    val movieDetailResponse: MovieDetailResponse = parseJson(movieDetailJson)
    val creditsResponse: CreditsResponse = parseJson(creditsJson)
    val imagesResponse: ImagesResponse = parseJson(imagesJson)
    val moviesResponse = MoviesResponse(1, listOf(MovieResponse(1, "movie", "", "", "", "", "", 1.1, 1)), 1, 1)
    val searchResponse = MoviesResponse(1, listOf(MovieResponse(1, "search", "", "", "", "", "", 1.1, 1)), 1, 1)

    var fetchMoviesException: Exception? = null
    var fetchMoviesDelayMillis = 0L
    var moviesTotalPages = 1
    val fetchedMoviesPages = mutableListOf<Int>()
    val emptyMoviesPages = mutableSetOf<Int>()
    val searchResponses = mutableMapOf<String, MoviesResponse>()
    val searchDelaysMillis = mutableMapOf<String, Long>()
    val searchedQueries = mutableListOf<String>()

    fun moviesResponse(pageNumber: Int) = moviesResponse.copy(
        page = pageNumber,
        movies = moviesResponse.movies.map { it.copy(id = pageNumber) },
        totalPages = moviesTotalPages,
    )

    override suspend fun fetchMovies(pageNumber: Int, options: Map<String, String>): MoviesResponse {
        fetchedMoviesPages += pageNumber
        delay(fetchMoviesDelayMillis)
        fetchMoviesException?.let { exception ->
            fetchMoviesException = null
            throw exception
        }
        val response = moviesResponse(pageNumber)
        return if (pageNumber in emptyMoviesPages) response.copy(movies = emptyList()) else response
    }

    override suspend fun search(pageNumber: Int, searchQuery: String, includeAdult: Boolean): MoviesResponse {
        searchedQueries += searchQuery
        delay(searchDelaysMillis[searchQuery] ?: 0L)
        return searchResponses[searchQuery] ?: searchResponse
    }

    override suspend fun fetchGenres(): GenresResponse = if (fetchGenresException == null) {
        GenresResponse(listOf(genre))
    } else {
        throw fetchGenresException!!.also { fetchGenresException = null }
    }

    override suspend fun fetchMovieDetail(movieId: Int): MovieDetailResponse = if (movieDetailException == null) {
        movieDetailResponse
    } else {
        throw movieDetailException!!.also { movieDetailException = null }
    }

    override suspend fun fetchMovieCredits(movieId: Int): CreditsResponse = creditsResponse

    override suspend fun fetchMovieImages(movieId: Int): ImagesResponse = imagesResponse
}
