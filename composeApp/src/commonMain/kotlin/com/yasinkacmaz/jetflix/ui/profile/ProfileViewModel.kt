package com.yasinkacmaz.jetflix.ui.profile

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasinkacmaz.jetflix.data.service.PersonService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
        uiState.value = uiState.value.copy(loading = true, error = null)
        uiState.value = try {
            val profileResponse = personService.profile(personId)
            val profile = profileMapper.map(profileResponse)
            uiState.value.copy(profile = profile, loading = false)
        } catch (exception: Exception) {
            uiState.value.copy(error = exception, loading = false)
        }
    }

    @Immutable
    data class ProfileUiState(val profile: Profile? = null, val loading: Boolean = false, val error: Throwable? = null)
}
