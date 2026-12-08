package com.yasinkacmaz.jetflix.ui.moviedetail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasinkacmaz.jetflix.data.service.MovieService
import com.yasinkacmaz.jetflix.ui.favorites.FavoritesDataStore
import com.yasinkacmaz.jetflix.ui.moviedetail.credits.Credits
import com.yasinkacmaz.jetflix.ui.moviedetail.credits.CreditsMapper
import com.yasinkacmaz.jetflix.ui.moviedetail.image.Image
import com.yasinkacmaz.jetflix.ui.moviedetail.image.ImageMapper
import com.yasinkacmaz.jetflix.ui.movies.movie.Movie
import com.yasinkacmaz.jetflix.util.runSuspendCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MovieDetailViewModel(
    private val movieId: Int,
    private val movieService: MovieService,
    private val movieDetailMapper: MovieDetailMapper,
    private val creditsMapper: CreditsMapper,
    private val imageMapper: ImageMapper,
    private val favoritesDataStore: FavoritesDataStore,
) : ViewModel() {

    val uiState: StateFlow<MovieDetailUiState>
        field = MutableStateFlow(MovieDetailUiState())

    init {
        fetchMovieDetail(movieId = movieId)
    }

    private fun fetchMovieDetail(movieId: Int) = viewModelScope.launch {
        uiState.update { it.copy(loading = true, error = null) }
        runSuspendCatching {
            coroutineScope {
                val movieDetailResponse = async { movieService.fetchMovieDetail(movieId) }
                val creditsResponse = async { movieService.fetchMovieCredits(movieId) }
                val imagesResponse = async { movieService.fetchMovieImages(movieId) }
                val isFavorite = async { favoritesDataStore.isFavorite(movieId) }
                MovieDetailUiState(
                    movieDetail = movieDetailMapper.map(movieDetailResponse.await()),
                    credits = creditsMapper.map(creditsResponse.await()),
                    images = imageMapper.map(imagesResponse.await()),
                    isFavorite = isFavorite.await(),
                )
            }
        }
            .onSuccess { loadedState -> uiState.update { loadedState } }
            .onFailure { error -> uiState.update { it.copy(error = error, loading = false) } }
    }

    fun onFavoriteClicked() {
        viewModelScope.launch {
            val movieDetail = uiState.value.movieDetail ?: return@launch

            val isFavorite = favoritesDataStore.isFavorite(movieId)
            if (isFavorite) {
                favoritesDataStore.removeFromFavorites(movieId)
            } else {
                val movie = Movie(
                    id = movieId,
                    name = movieDetail.title,
                    releaseDate = movieDetail.releaseDate,
                    posterPath = movieDetail.posterUrl,
                    voteAverage = movieDetail.voteAverage,
                    voteCount = movieDetail.voteCount,
                )
                favoritesDataStore.addToFavorites(movie)
            }
            uiState.update { it.copy(isFavorite = !isFavorite) }
        }
    }

    @Immutable
    data class MovieDetailUiState(
        val movieDetail: MovieDetail? = null,
        val credits: Credits = Credits(listOf(), listOf()),
        val images: List<Image> = listOf(),
        val isFavorite: Boolean = false,
        val loading: Boolean = false,
        val error: Throwable? = null,
    )
}
