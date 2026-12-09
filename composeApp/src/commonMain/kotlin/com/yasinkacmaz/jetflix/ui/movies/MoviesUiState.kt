package com.yasinkacmaz.jetflix.ui.movies

import androidx.compose.runtime.Immutable
import com.yasinkacmaz.jetflix.ui.movies.movie.Movie

@Immutable
data class MoviesUiState(
    val movies: List<Movie> = emptyList(),
    val pagingState: PagingState = PagingState.Loading,
    val searchQuery: String = "",
    val resultsQuery: String = "",
    val page: Int = 0,
    val isLastPage: Boolean = false,
)

@Immutable
sealed interface PagingState {
    data object Loading : PagingState
    data object Success : PagingState
    data object Refreshing : PagingState
    data class Error(val error: Throwable) : PagingState
}
