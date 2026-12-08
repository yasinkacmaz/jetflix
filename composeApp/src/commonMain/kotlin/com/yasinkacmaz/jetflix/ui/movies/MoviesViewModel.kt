package com.yasinkacmaz.jetflix.ui.movies

import androidx.annotation.VisibleForTesting
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasinkacmaz.jetflix.ui.filter.FilterDataStore
import com.yasinkacmaz.jetflix.ui.filter.FilterState
import com.yasinkacmaz.jetflix.ui.movies.movie.Movie
import com.yasinkacmaz.jetflix.ui.settings.LanguageDataStore
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class MoviesViewModel(
    private val filterDataStore: FilterDataStore,
    private val languageDataStore: LanguageDataStore,
    private val moviesPagingSource: MoviesPagingSource,
) : ViewModel() {

    val pagingState: StateFlow<PagingState>
        field = MutableStateFlow<PagingState>(PagingState.Initial)

    // TODO: Replace with immutable collection
    val movies: StateFlow<List<Movie>>
        field = MutableStateFlow<MutableList<Movie>>(mutableListOf())

    val searchQuery: StateFlow<String>
        field = MutableStateFlow("")

    private var currentPage = 1
    private var isLastPage = false

    @VisibleForTesting
    val searchQueryChanges = MutableSharedFlow<String>()
    private val filterStateChanges = MutableSharedFlow<FilterState>()
    private val selectedLanguageChanges = MutableSharedFlow<Unit>()

    val stateChanges = listOf(
        filterStateChanges.asSharedFlow(),
        selectedLanguageChanges.asSharedFlow(),
        searchQueryChanges.asSharedFlow().debounce(SEARCH_DEBOUNCE_MS).distinctUntilChanged(),
    )

    init {
        listenFilterStateChanges()
        listenSelectedLanguageChanges()
        listenSearchQueryChanges()
        loadInitialData()
    }

    private fun listenFilterStateChanges() = viewModelScope.launch {
        filterDataStore.filterState
            .drop(1)
            .collectLatest { filterStateChanges.emit(it) }
    }

    private fun listenSelectedLanguageChanges() = viewModelScope.launch {
        languageDataStore.languageCode
            .drop(1)
            .distinctUntilChanged()
            .collectLatest {
                pagingState.value = PagingState.Refreshing
                currentPage = 1
                isLastPage = false
                fetchMovies(currentPage)
                selectedLanguageChanges.emit(Unit)
            }
    }

    private fun listenSearchQueryChanges() {
        searchQuery
            .runningReduce { previousQuery, newQuery ->
                val isEmptySearch = previousQuery.isEmpty() && newQuery.isBlank()
                val isSearchTooShort = previousQuery.isBlank() && newQuery.length < SEARCH_MINIMUM_LENGTH
                if (!(isEmptySearch || isSearchTooShort)) {
                    searchQueryChanges.emit(newQuery)
                }
                newQuery
            }
            .launchIn(viewModelScope)
    }

    fun onSearch(query: String) {
        viewModelScope.launch {
            searchQuery.emit(query)
        }
    }

    private fun loadInitialData() {
        pagingState.value = PagingState.Loading
        currentPage = 1
        isLastPage = false
        fetchMovies(currentPage)
    }

    fun loadMore() {
        if (pagingState.value is PagingState.Loading || isLastPage) return

        pagingState.value = PagingState.Loading
        val nextPage = currentPage + 1
        fetchMovies(nextPage)
    }

    fun retry() {
        if (movies.value.isEmpty()) {
            loadInitialData()
        } else {
            loadMore()
        }
    }

    fun refresh() {
        viewModelScope.launch {
            pagingState.value = PagingState.Refreshing
            currentPage = 1
            isLastPage = false
            fetchMovies(currentPage)
        }
    }

    private fun fetchMovies(page: Int) {
        viewModelScope.launch {
            val loadResult = moviesPagingSource.load(page, searchQuery.value)
            pagingState.value = if (loadResult.error != null) {
                PagingState.Error(loadResult.error)
            } else {
                PagingState.Success
            }
            if (loadResult.movies.isNotEmpty()) {
                movies.update { currentItems ->
                    val combined = if (page == 1) {
                        loadResult.movies
                    } else {
                        currentItems + loadResult.movies
                    }
                    combined.distinctBy { it.id }.toMutableList()
                }
                currentPage = page
                isLastPage = loadResult.isLastPage
            }
        }
    }

    sealed class PagingState {
        data object Initial : PagingState()
        data object Loading : PagingState()
        data object Success : PagingState()
        data object Refreshing : PagingState()
        data class Error(val error: Throwable) : PagingState()
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 300L
        private const val SEARCH_MINIMUM_LENGTH = 3
    }
}
