package com.yasinkacmaz.jetflix.ui.movies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasinkacmaz.jetflix.ui.filter.FilterDataStore
import com.yasinkacmaz.jetflix.ui.filter.FilterState
import com.yasinkacmaz.jetflix.ui.settings.LanguageDataStore
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class MoviesViewModel(
    filterDataStore: FilterDataStore,
    languageDataStore: LanguageDataStore,
    private val moviesPagingSource: MoviesPagingSource,
) : ViewModel() {

    val uiState: StateFlow<MoviesUiState>
        field = MutableStateFlow(MoviesUiState())

    private val nextPageRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val debouncedSearchQuery: Flow<String> = uiState.map { it.searchQuery }
        .distinctUntilChanged()
        .debounce { query -> if (query.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
        .map { query -> query.trim().takeIf { it.length >= SEARCH_MINIMUM_LENGTH }.orEmpty() }
        .distinctUntilChanged()

    private val loadParams: Flow<LoadParams> = combine(
        debouncedSearchQuery,
        filterDataStore.filterState.distinctUntilChanged(),
        languageDataStore.languageCode.distinctUntilChanged(),
        ::LoadParams,
    )

    init {
        viewModelScope.launch {
            loadParams.withIndex().collectLatest { (index, params) ->
                if (index > 0) {
                    uiState.update {
                        it.copy(
                            pagingState = PagingState.Refreshing,
                            page = 0,
                            isLastPage = false,
                        )
                    }
                }
                loadNextPage(params)
                nextPageRequests.collect { loadNextPage(params) }
            }
        }
    }

    fun onSearch(query: String) {
        uiState.update { it.copy(searchQuery = query) }
    }

    fun loadMore() {
        val state = uiState.value
        if (state.pagingState != PagingState.Success || state.isLastPage) return
        requestNextPage()
    }

    fun retry() {
        if (uiState.value.pagingState !is PagingState.Error) return
        requestNextPage()
    }

    private fun requestNextPage() {
        uiState.update { it.copy(pagingState = PagingState.Loading) }
        nextPageRequests.tryEmit(Unit)
    }

    private suspend fun loadNextPage(params: LoadParams) {
        val page = uiState.value.page + 1
        val loadResult = moviesPagingSource.load(page, params.searchQuery, params.filterState)
        uiState.update { state ->
            if (loadResult.error != null) {
                state.copy(pagingState = PagingState.Error(loadResult.error))
            } else {
                val movies = when {
                    loadResult.movies.isEmpty() -> state.movies
                    page == 1 -> loadResult.movies
                    else -> state.movies + loadResult.movies
                }
                state.copy(
                    movies = movies.distinctBy { it.id },
                    pagingState = PagingState.Success,
                    page = page,
                    isLastPage = loadResult.isLastPage,
                )
            }
        }
    }

    private data class LoadParams(val searchQuery: String, val filterState: FilterState, val languageCode: String)

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 300L
        private const val SEARCH_MINIMUM_LENGTH = 3
    }
}
