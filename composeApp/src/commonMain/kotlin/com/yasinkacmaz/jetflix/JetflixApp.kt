package com.yasinkacmaz.jetflix

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yasinkacmaz.jetflix.ui.navigation.BrowserHistory
import com.yasinkacmaz.jetflix.ui.navigation.JetflixNavigator
import com.yasinkacmaz.jetflix.ui.navigation.Screen
import com.yasinkacmaz.jetflix.ui.navigation.SetupNavDisplay
import com.yasinkacmaz.jetflix.ui.navigation.decodeScreen
import com.yasinkacmaz.jetflix.ui.navigation.encodeScreen
import com.yasinkacmaz.jetflix.ui.settings.ThemeDataStore
import com.yasinkacmaz.jetflix.ui.settings.ThemePreference
import com.yasinkacmaz.jetflix.ui.theme.JetflixTheme
import org.koin.compose.koinInject

val LocalNavigator = compositionLocalOf<JetflixNavigator> { error("No navigator") }
val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun JetflixApp(
    startScreen: Screen = Screen.Movies,
    backStack: SnapshotStateList<Screen> = rememberSaveable(
        saver = listSaver<SnapshotStateList<Screen>, String>(
            save = { list -> list.map { encodeScreen(it) } },
            restore = { list -> mutableStateListOf(*list.map { decodeScreen(it) }.toTypedArray()) },
        ),
    ) {
        mutableStateListOf(startScreen)
    },
) {
    val navigator = remember(backStack) { JetflixNavigator(backStack) }
    val browserHistory = remember { BrowserHistory() }
    browserHistory.Sync(backStack, navigator)

    val themeDataStore: ThemeDataStore = koinInject()
    val themePreference by themeDataStore.themePreference.collectAsStateWithLifecycle(ThemePreference.SYSTEM_DEFAULT)
    val systemInDark = isSystemInDarkTheme()
    val isDarkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM_DEFAULT -> systemInDark
    }

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalDarkTheme provides isDarkTheme,
    ) {
        JetflixTheme(isDarkTheme = isDarkTheme) {
            // Keeps every screen out of a display cutout on the left or right edge (landscape).
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
            ) {
                SetupNavDisplay(backStack = backStack, onBack = { navigator.navigateUp() })
            }
        }
    }
}
