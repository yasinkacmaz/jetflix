package com.yasinkacmaz.jetflix.ui.movies

import androidx.annotation.VisibleForTesting
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasinkacmaz.jetflix.ui.filter.FilterDataStore
import com.yasinkacmaz.jetflix.ui.filter.FilterState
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.runningReduce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class MoviesViewModel(
    private val filterDataStore: FilterDataStore,
    private val languageDataStore: LanguageDataStore,
    private val moviesPagingSource: MoviesPagingSource,
) : ViewModel() {

    val uiState: StateFlow<MoviesUiState>
        field = MutableStateFlow(MoviesUiState())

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
                uiState.update { it.copy(pagingState = PagingState.Refreshing) }
                fetchMovies(page = 1)
                selectedLanguageChanges.emit(Unit)
            }
    }

    private fun listenSearchQueryChanges() {
        uiState.map { it.searchQuery }
            .distinctUntilChanged()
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
        uiState.update { it.copy(searchQuery = query) }
    }

    private fun loadInitialData() {
        uiState.update { it.copy(pagingState = PagingState.Loading) }
        fetchMovies(page = 1)
    }

    fun loadMore() {
        val state = uiState.value
        if (state.pagingState is PagingState.Loading || state.isLastPage) return

        uiState.update { it.copy(pagingState = PagingState.Loading) }
        fetchMovies(state.page + 1)
    }

    fun retry() {
        if (uiState.value.movies.isEmpty()) {
            loadInitialData()
        } else {
            loadMore()
        }
    }

    fun refresh() {
        uiState.update { it.copy(pagingState = PagingState.Refreshing) }
        fetchMovies(page = 1)
    }

    private fun fetchMovies(page: Int) {
        viewModelScope.launch {
            val loadResult = moviesPagingSource.load(
                page,
                uiState.value.searchQuery,
                filterDataStore.filterState.first(),
            )
            uiState.update { state ->
                val pagingState = if (loadResult.error != null) {
                    PagingState.Error(loadResult.error)
                } else {
                    PagingState.Success
                }
                if (loadResult.movies.isEmpty()) {
                    state.copy(pagingState = pagingState)
                } else {
                    val movies = if (page == 1) loadResult.movies else state.movies + loadResult.movies
                    state.copy(
                        movies = movies.distinctBy { it.id },
                        pagingState = pagingState,
                        page = page,
                        isLastPage = loadResult.isLastPage,
                    )
                }
            }
        }
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 300L
        private const val SEARCH_MINIMUM_LENGTH = 3
    }
}
