package com.yasinkacmaz.jetflix.ui.movies

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasinkacmaz.jetflix.LocalDarkTheme
import com.yasinkacmaz.jetflix.LocalNavigator
import com.yasinkacmaz.jetflix.ui.common.Error
import com.yasinkacmaz.jetflix.ui.common.Loading
import com.yasinkacmaz.jetflix.ui.filter.FilterBottomSheet
import com.yasinkacmaz.jetflix.ui.filter.FilterViewModel
import com.yasinkacmaz.jetflix.ui.movies.movie.MovieItem
import com.yasinkacmaz.jetflix.ui.navigation.Screen
import com.yasinkacmaz.jetflix.ui.theme.spacing
import jetflix.composeapp.generated.resources.Res
import jetflix.composeapp.generated.resources.app_name
import jetflix.composeapp.generated.resources.favorite
import jetflix.composeapp.generated.resources.favorites
import jetflix.composeapp.generated.resources.fetching_more_movies
import jetflix.composeapp.generated.resources.fetching_movies
import jetflix.composeapp.generated.resources.filter_list
import jetflix.composeapp.generated.resources.highlight_off
import jetflix.composeapp.generated.resources.ic_jetflix
import jetflix.composeapp.generated.resources.no_movies_found
import jetflix.composeapp.generated.resources.no_results_for_query
import jetflix.composeapp.generated.resources.search
import jetflix.composeapp.generated.resources.search_movies
import jetflix.composeapp.generated.resources.settings
import jetflix.composeapp.generated.resources.settings_content_description
import jetflix.composeapp.generated.resources.title_filter_bottom_sheet
import jetflix.composeapp.generated.resources.unable_to_fetch_movies
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val fullWidthSpan: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@Composable
fun MoviesScreen(
    moviesViewModel: MoviesViewModel = koinViewModel(),
    filterViewModel: FilterViewModel = koinViewModel(),
) {
    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    val navigator = LocalNavigator.current
    val filterState = filterViewModel.filterState.collectAsStateWithLifecycle().value
    val uiState = moviesViewModel.uiState.collectAsStateWithLifecycle().value

    MoviesScreenContent(
        uiState = uiState,
        onSearch = moviesViewModel::onSearch,
        onLoadMore = moviesViewModel::loadMore,
        onRetryClicked = moviesViewModel::retry,
        onFilterClicked = { openBottomSheet = true },
        onMovieClicked = { movieId ->
            navigator.navigateAndPopUpTo(Screen.MovieDetail(movieId), popUpTo = Screen.Movies)
        },
    )

    if (openBottomSheet) {
        FilterBottomSheet(filterState, { openBottomSheet = false }, filterViewModel::onFilterStateChanged)
    }
}

@Composable
fun MoviesScreenContent(
    uiState: MoviesUiState,
    onSearch: (String) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onRetryClicked: () -> Unit = {},
    onFilterClicked: () -> Unit = {},
    onMovieClicked: (Int) -> Unit = {},
) {
    val navigator = LocalNavigator.current
    val movies = uiState.movies
    val pagingState = uiState.pagingState

    Scaffold(
        topBar = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(bottom = MaterialTheme.spacing.s),
            ) {
                JetflixAppBar(onSettingsClicked = { navigator.navigate(Screen.Settings) })
                JetflixSearchBar(uiState.searchQuery, onSearch)
            }
        },
        floatingActionButton = {
            AnimatedVisibility(visible = uiState.searchQuery.isBlank()) {
                FloatingActionButton(
                    onClick = onFilterClicked,
                    content = {
                        Icon(
                            painter = painterResource(Res.drawable.filter_list),
                            contentDescription = stringResource(Res.string.title_filter_bottom_sheet),
                        )
                    },
                )
            }
        },
        contentWindowInsets = WindowInsets.navigationBars.union(WindowInsets.ime),
        content = { contentPadding ->
            val gridState = rememberLazyGridState()
            LaunchedEffect(pagingState) {
                if (pagingState is PagingState.Refreshing) {
                    gridState.scrollToItem(0)
                }
            }

            LazyVerticalGrid(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = contentPadding.calculateTopPadding()),
                contentPadding = PaddingValues(
                    bottom = contentPadding.calculateBottomPadding(),
                    start = MaterialTheme.spacing.s,
                    end = MaterialTheme.spacing.s,
                ),
                columns = GridCells.Adaptive(minSize = 180.dp),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.s, Alignment.CenterVertically),
                state = gridState,
                content = {
                    items(movies, key = { it.id }) { movie ->
                        MovieItem(movie, onMovieClicked)
                    }

                    when (pagingState) {
                        is PagingState.Loading -> {
                            item(span = fullWidthSpan) {
                                val message = if (movies.isEmpty()) {
                                    Res.string.fetching_movies
                                } else {
                                    Res.string.fetching_more_movies
                                }
                                Loading(
                                    modifier = if (movies.isEmpty()) {
                                        Modifier.fillMaxSize()
                                    } else {
                                        Modifier.fillMaxWidth()
                                    },
                                    title = stringResource(message),
                                )
                            }
                        }

                        is PagingState.Error -> {
                            item(span = fullWidthSpan) {
                                val modifier = if (movies.isEmpty()) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier
                                }
                                Error(
                                    modifier = modifier,
                                    message = stringResource(Res.string.unable_to_fetch_movies),
                                    onRetryClicked = onRetryClicked,
                                )
                            }
                        }

                        is PagingState.Success -> {
                            if (movies.isEmpty()) {
                                item(span = fullWidthSpan) {
                                    val message = if (uiState.resultsQuery.isEmpty()) {
                                        stringResource(Res.string.no_movies_found)
                                    } else {
                                        stringResource(Res.string.no_results_for_query, uiState.resultsQuery)
                                    }
                                    Text(
                                        text = message,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = MaterialTheme.spacing.s),
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }

                        is PagingState.Refreshing -> {}
                    }
                },
            )

            val shouldLoadMore = remember(movies.size, pagingState) {
                derivedStateOf {
                    val layoutInfo = gridState.layoutInfo
                    val lastVisibleItemIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                    movies.isNotEmpty() &&
                        lastVisibleItemIndex >= movies.size - 5 &&
                        pagingState is PagingState.Success
                }
            }

            LaunchedEffect(shouldLoadMore.value) {
                if (shouldLoadMore.value) {
                    onLoadMore()
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JetflixAppBar(onSettingsClicked: () -> Unit) {
    val isDarkTheme = LocalDarkTheme.current
    val navigator = LocalNavigator.current
    val iconTint = animateColorAsState(
        if (isDarkTheme) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
        label = "appIconTint",
    ).value
    TopAppBar(
        title = {
            Icon(
                painter = painterResource(Res.drawable.ic_jetflix),
                contentDescription = stringResource(Res.string.app_name),
                tint = iconTint,
                modifier = Modifier.height(24.dp),
            )
        },
        actions = {
            IconButton(onClick = { navigator.navigate(Screen.Favorites) }) {
                Icon(
                    painter = painterResource(Res.drawable.favorite),
                    contentDescription = stringResource(Res.string.favorites),
                    tint = iconTint,
                )
            }

            IconButton(onClick = onSettingsClicked) {
                Icon(
                    painter = painterResource(Res.drawable.settings),
                    contentDescription = stringResource(Res.string.settings_content_description),
                    tint = iconTint,
                )
            }
        },
    )
}

@Composable
private fun JetflixSearchBar(searchQuery: String, onSearch: (String) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusManager.clearFocus()
    }

    TextField(
        modifier = Modifier
            .padding(horizontal = MaterialTheme.spacing.s)
            .heightIn(max = 52.dp)
            .fillMaxWidth()
            .focusRequester(focusRequester),
        value = searchQuery,
        textStyle = MaterialTheme.typography.titleSmall,
        singleLine = true,
        shape = RoundedCornerShape(50),
        placeholder = { Text(stringResource(Res.string.search_movies), color = Color.Gray) },
        leadingIcon = { Icon(painter = painterResource(Res.drawable.search), contentDescription = null) },
        trailingIcon = {
            AnimatedVisibility(visible = searchQuery.isNotEmpty()) {
                Icon(
                    painter = painterResource(Res.drawable.highlight_off),
                    contentDescription = null,
                    modifier = Modifier.clickable { onSearch("") },
                )
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onValueChange = { query -> onSearch(query) },
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}
