<h1 align="center">Jetflix</h1>
<p align="center">
  <img src="https://imgur.com/Em1iqJx.png" alt="Multiplatform Image"/>
</p>
<h4 align="center">
Jetflix is a cross-platform movie listing app showcasing various UIs built using Kotlin and Compose Multiplatform.
</h4>

## Supported Platforms
- 🤖 Android
- 🍏 IOS
- 🌐 Web(Wasm)
- 💻 Desktop(Jvm on Mac, Windows, Linux)

## Try
- **[Jetflix Website](https://yasinkacmaz.github.io/jetflix)** - View the app on the web
- **[Releases](https://github.com/yasinkacmaz/jetflix/releases)** - Download the latest APK directly from GitHub.

## Technologies

- [Kotlin](https://kotlinlang.org/) - 100% Kotlin
- [Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform) - Declarative UI
- [Koin](https://github.com/InsertKoinIO/koin) - Dependency Injection
- [Coil](https://github.com/coil-kt/coil) - Image loading
- [Coroutines](https://github.com/Kotlin/kotlinx.coroutines) - Asynchronous operations and state management
- [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel) - UI related data holder
- [Ktor](https://github.com/ktorio/ktor) - Network operations
- [TheMovieDb API](https://developers.themoviedb.org/3) - Movie data

## Architecture

One shared module (`composeApp`) holds all UI and logic; `androidApp` and `iosApp` are thin entry points.

- **Layers:** Compose screen → ViewModel → service interface or feature data store → Ktor client or DataStore. There is no repository or use case layer; the app is small enough that ViewModels talk to the services directly.
- **State management:** each ViewModel exposes one immutable UI state as a `StateFlow` and changes it with `update { }`. Screens collect it with `collectAsStateWithLifecycle`. On the movies screen, search text, filters and language are combined into one request flow and collected with `collectLatest`, so a new request cancels the previous one.
- **Navigation:** Navigation 3 with `@Serializable` routes in a sealed interface. The back stack is a saved state list; on the web it is synced with the browser history.
- **Error handling:** Ktor failures are mapped to `ApiError`. Suspend calls are wrapped with `runSuspendCatching`, which returns failures as a `Result` but rethrows coroutine cancellation.
- **Dependency injection:** Koin, with one platform module per target for DataStore and platform info.

## Testing

- **What is tested:** ViewModels, data stores, mappers and the paging source (unit tests), stateless screen composables (Compose UI tests), and the Koin modules (a verification test).
- **Approach:** fakes instead of mocks (`FakeMovieClient`, `FakeStringDataStore`). All test dispatchers share one scheduler, so tests control time with `advanceTimeBy` (for example search debounce and "a new search cancels the previous one").
- **How to run:** `./gradlew desktopTest`. The tests live in `commonTest` and run on the desktop (JVM) target.

## Adaptive layout

On wide windows the movie list and the movie detail are shown side by side by the Navigation 3 list-detail scene from Material adaptive; both are ordinary back stack entries. The divider can be dragged, and the detail pane can be expanded to full screen. On compact windows the detail opens as its own screen. Grids use adaptive columns, so the number of columns follows the window width.
