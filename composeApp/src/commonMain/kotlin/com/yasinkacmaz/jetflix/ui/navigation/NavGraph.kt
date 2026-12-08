package com.yasinkacmaz.jetflix.ui.navigation

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.yasinkacmaz.jetflix.ui.favorites.FavoritesScreen
import com.yasinkacmaz.jetflix.ui.moviedetail.MovieDetailScreen
import com.yasinkacmaz.jetflix.ui.moviedetail.MovieDetailViewModel
import com.yasinkacmaz.jetflix.ui.moviedetail.image.ImagesScreen
import com.yasinkacmaz.jetflix.ui.moviedetail.person.PeopleGridScreen
import com.yasinkacmaz.jetflix.ui.movies.MoviesScreen
import com.yasinkacmaz.jetflix.ui.profile.ProfileScreen
import com.yasinkacmaz.jetflix.ui.settings.SettingsScreen
import com.yasinkacmaz.jetflix.ui.splash.SplashScreen
import jetflix.composeapp.generated.resources.Res
import jetflix.composeapp.generated.resources.title_cast
import jetflix.composeapp.generated.resources.title_crew
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
private fun movieDetailViewModel(movieId: Int): MovieDetailViewModel =
    koinViewModel(key = movieId.toString()) { parametersOf(movieId) }

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SetupNavDisplay(backStack: MutableList<Screen>, onBack: () -> Unit) {
    val directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
    // Read through a State: NavDisplay caches entries, so their content must not capture a plain value
    val isMultiPane by rememberUpdatedState(directive.maxHorizontalPartitions > 1)

    var isDetailFullScreen by rememberSaveable { mutableStateOf(false) }
    val hasMovieDetail = backStack.any { it is Screen.MovieDetail }
    LaunchedEffect(hasMovieDetail) {
        if (!hasMovieDetail) isDetailFullScreen = false
    }

    var displayWidth by remember { mutableIntStateOf(0) }
    val paneExpansionState = if (isMultiPane) rememberMoviesPaneExpansionState { displayWidth } else null
    val listDetailSceneStrategy = rememberListDetailSceneStrategy<Screen>(
        // The scaffold keeps showing the panes on compact windows too, so it animates between pane layouts
        shouldHandleSinglePaneLayout = true,
        directive = if (isDetailFullScreen) directive.copy(maxHorizontalPartitions = 1) else directive,
        paneExpansionDragHandle = if (paneExpansionState != null) MoviesPaneExpansionDragHandle else null,
        paneExpansionState = paneExpansionState,
    )
    // NavDisplay recalculates its scenes when this list changes, so it must not be rebuilt on every recomposition
    val sceneStrategies = remember(listDetailSceneStrategy) {
        listOf(listDetailSceneStrategy, SinglePaneSceneStrategy())
    }

    NavDisplay(
        modifier = Modifier.onSizeChanged { displayWidth = it.width },
        backStack = backStack,
        onBack = onBack,
        sceneStrategies = sceneStrategies,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = { key ->
            when (key) {
                is Screen.Splash -> NavEntry(key) { SplashScreen() }

                is Screen.Movies -> NavEntry(
                    key = key,
                    metadata = ListDetailSceneStrategy.listPane(detailPlaceholder = NoMovieSelectedPane),
                ) {
                    MoviesScreen()
                }

                is Screen.MovieDetail -> NavEntry(key, metadata = ListDetailSceneStrategy.detailPane()) {
                    val isOpenedFromMovies = backStack.getOrNull(backStack.indexOf(key) - 1) == Screen.Movies
                    MovieDetailScreen(
                        movieDetailViewModel = movieDetailViewModel(key.movieId),
                        isExpanded = isMultiPane && isOpenedFromMovies,
                        isFullScreen = isDetailFullScreen,
                        onToggleFullScreen = { isDetailFullScreen = !isDetailFullScreen },
                    )
                }

                is Screen.MovieImages -> NavEntry(key) {
                    val uiState by movieDetailViewModel(key.movieId).uiState.collectAsStateWithLifecycle()
                    ImagesScreen(uiState.images, key.initialPage)
                }

                is Screen.MovieCast -> NavEntry(key) {
                    val uiState by movieDetailViewModel(key.movieId).uiState.collectAsStateWithLifecycle()
                    PeopleGridScreen(
                        stringResource(Res.string.title_cast, uiState.movieDetail?.title.orEmpty()),
                        uiState.credits.cast,
                    )
                }

                is Screen.MovieCrew -> NavEntry(key) {
                    val uiState by movieDetailViewModel(key.movieId).uiState.collectAsStateWithLifecycle()
                    PeopleGridScreen(
                        stringResource(Res.string.title_crew, uiState.movieDetail?.title.orEmpty()),
                        uiState.credits.crew,
                    )
                }

                is Screen.Profile -> NavEntry(key) {
                    ProfileScreen(koinViewModel { parametersOf(key.personId) })
                }

                is Screen.Favorites -> NavEntry(key) {
                    FavoritesScreen(favoritesViewModel = koinViewModel())
                }

                is Screen.Settings -> NavEntry(key) {
                    SettingsScreen()
                }
            }
        },
    )
}
