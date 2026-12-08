package com.yasinkacmaz.jetflix.ui.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yasinkacmaz.jetflix.data.service.ConfigurationService
import com.yasinkacmaz.jetflix.util.PlatformInfo
import com.yasinkacmaz.jetflix.util.runSuspendCatching
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val configurationService: ConfigurationService,
    private val languageDataStore: LanguageDataStore,
    private val themeDataStore: ThemeDataStore,
    private val platformInfo: PlatformInfo,
) : ViewModel() {

    private val defaultLanguage = Language.default(platformInfo.languageCode)

    val uiState: StateFlow<UiState>
        field = MutableStateFlow(
            UiState(selectedLanguage = defaultLanguage, versionName = platformInfo.appVersionName),
        )

    init {
        fetchLanguages()
        listenLanguageChanges()
        listenThemeChanges()
    }

    private fun listenLanguageChanges() = viewModelScope.launch {
        languageDataStore.language
            .collectLatest { language -> uiState.update { it.copy(selectedLanguage = language) } }
    }

    private fun listenThemeChanges() = viewModelScope.launch {
        themeDataStore.themePreference
            .collectLatest { preference -> uiState.update { it.copy(themePreference = preference) } }
    }

    private fun fetchLanguages() = viewModelScope.launch {
        uiState.update { it.copy(showLoading = true) }
        val languages = runSuspendCatching {
            buildList {
                addAll(configurationService.fetchLanguages().sortedBy(Language::englishName))
                removeAll { it.iso6391 == defaultLanguage.iso6391 }
                add(0, defaultLanguage)
            }
        }.getOrDefault(emptyList())
        uiState.update { it.copy(showLoading = false, languages = languages) }
    }

    fun onLanguageSelected(language: Language) {
        viewModelScope.launch {
            languageDataStore.onLanguageSelected(language)
            uiState.update { it.copy(selectedLanguage = language) }
        }
    }

    fun onThemePreferenceSelected(themePreference: ThemePreference) {
        viewModelScope.launch {
            themeDataStore.setThemePreference(themePreference)
            uiState.update { it.copy(themePreference = themePreference) }
        }
    }

    @Immutable
    data class UiState(
        val showLoading: Boolean = false,
        val languages: List<Language> = emptyList(),
        val selectedLanguage: Language,
        val themePreference: ThemePreference = ThemePreference.SYSTEM_DEFAULT,
        val versionName: String = "",
    )
}
