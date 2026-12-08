package com.yasinkacmaz.jetflix.ui.profile

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasinkacmaz.jetflix.data.service.PersonService
import com.yasinkacmaz.jetflix.util.runSuspendCatching
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val personId: Int,
    private val personService: PersonService,
    private val profileMapper: ProfileMapper,
) : ViewModel() {

    val uiState: StateFlow<ProfileUiState>
        field = MutableStateFlow(ProfileUiState())

    init {
        fetchProfile(personId)
    }

    private fun fetchProfile(personId: Int) = viewModelScope.launch {
        uiState.update { it.copy(loading = true, error = null) }
        runSuspendCatching { profileMapper.map(personService.profile(personId)) }
            .onSuccess { profile -> uiState.update { it.copy(profile = profile, loading = false) } }
            .onFailure { error -> uiState.update { it.copy(error = error, loading = false) } }
    }

    @Immutable
    data class ProfileUiState(val profile: Profile? = null, val loading: Boolean = false, val error: Throwable? = null)
}
