package com.yasinkacmaz.jetflix.ui.favorites

import com.yasinkacmaz.jetflix.ui.movies.movie.Movie
import com.yasinkacmaz.jetflix.util.FakeStringDataStore
import com.yasinkacmaz.jetflix.util.ViewModelTest
import com.yasinkacmaz.jetflix.util.json
import com.yasinkacmaz.jetflix.util.test
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlinx.coroutines.test.runTest

class FavoritesViewModelTest : ViewModelTest() {

    private val favoritesDataStore = FavoritesDataStore(json, FakeStringDataStore())
    private val movie =
        Movie(id = 1, name = "Movie", releaseDate = "", posterPath = "", voteAverage = 1.0, voteCount = 1)

    @Test
    fun `Should emit favorites while subscribed`() = runTest {
        val favoritesViewModel = FavoritesViewModel(favoritesDataStore)
        val favorites = favoritesViewModel.favorites.test()

        favoritesDataStore.addToFavorites(movie)

        favorites shouldBe listOf(emptyList(), listOf(movie))
    }

    @Test
    fun `Should not collect favorites without a subscriber`() = runTest {
        val favoritesViewModel = FavoritesViewModel(favoritesDataStore)

        favoritesDataStore.addToFavorites(movie)

        favoritesViewModel.favorites.value shouldBe emptyList()
    }
}
