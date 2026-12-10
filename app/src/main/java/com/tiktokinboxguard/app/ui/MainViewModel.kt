package com.tiktokinboxguard.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tiktokinboxguard.app.data.AppLanguage
import com.tiktokinboxguard.app.data.AppPreferences
import com.tiktokinboxguard.app.data.AppThemeMode
import com.tiktokinboxguard.app.data.DiagnosticsRepository
import com.tiktokinboxguard.app.data.DiagnosticsSnapshot
import com.tiktokinboxguard.app.data.PackageStatusChecker
import com.tiktokinboxguard.app.data.SettingsDataStore
import com.tiktokinboxguard.app.data.SystemEnvironmentStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GuardUiState(
    val preferences: AppPreferences = AppPreferences(),
    val diagnostics: DiagnosticsSnapshot = DiagnosticsSnapshot(),
    val environment: SystemEnvironmentStatus = SystemEnvironmentStatus(
        tikTokInstalled = false,
        instagramInstalled = false,
        accessibilityEnabledInSettings = false,
        accessibilityServiceBound = false
    ),
    val isLoading: Boolean = true
)

class MainViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val diagnosticsRepository: DiagnosticsRepository,
    private val packageStatusChecker: PackageStatusChecker
) : ViewModel() {

    private val refreshTrigger = MutableStateFlow(0)

    val uiState: StateFlow<GuardUiState> = combine(
        settingsDataStore.preferencesFlow,
        diagnosticsRepository.snapshot,
        refreshTrigger
    ) { prefs, diag, _ ->
        val env = packageStatusChecker.getEnvironmentStatus(diag.serviceConnected)
        GuardUiState(
            preferences = prefs,
            diagnostics = diag,
            environment = env,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GuardUiState()
    )

    fun refreshEnvironmentStatus() {
        refreshTrigger.value += 1
    }

    // TikTok settings (isolated)
    fun setTikTokEnabled(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokEnabled(enabled) }
    fun setTikTokBlockForYou(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokBlockForYou(enabled) }
    fun setTikTokBlockFollowing(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokBlockFollowing(enabled) }
    fun setTikTokBlockExplore(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokBlockExplore(enabled) }
    fun setTikTokBlockSearch(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokBlockSearch(enabled) }
    fun setTikTokRedirectToInbox(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokRedirectToInbox(enabled) }
    fun setTikTokAllowSingleDmPost(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokAllowSingleDmPost(enabled) }
    fun setTikTokBlockVerticalPost(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokBlockVerticalPost(enabled) }
    fun setTikTokAllowStories(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokAllowStories(enabled) }
    fun setTikTokBlockStoryOrigin(enabled: Boolean) = launchUpdate { settingsDataStore.setTikTokBlockStoryOrigin(enabled) }

    // Instagram settings (isolated)
    fun setInstagramEnabled(enabled: Boolean) = launchUpdate { settingsDataStore.setInstagramEnabled(enabled) }
    fun setInstagramBlockReels(enabled: Boolean) = launchUpdate { settingsDataStore.setInstagramBlockReels(enabled) }
    fun setInstagramBlockReelsRecommendations(enabled: Boolean) = launchUpdate {
        settingsDataStore.setInstagramBlockReelsRecommendations(enabled)
    }
    fun setInstagramBlockReelsFriends(enabled: Boolean) = launchUpdate {
        settingsDataStore.setInstagramBlockReelsFriends(enabled)
    }
    fun setInstagramAllowSingleDmReel(enabled: Boolean) = launchUpdate {
        settingsDataStore.setInstagramAllowSingleDmReel(enabled)
    }
    fun setInstagramBlockVerticalReel(enabled: Boolean) = launchUpdate {
        settingsDataStore.setInstagramBlockVerticalReel(enabled)
    }
    fun setInstagramPreserveOtherFeatures(enabled: Boolean) = launchUpdate {
        settingsDataStore.setInstagramPreserveOtherFeatures(enabled)
    }

    // General settings
    fun setThemeMode(mode: AppThemeMode) = launchUpdate { settingsDataStore.setThemeMode(mode) }
    fun setLanguage(language: AppLanguage) = launchUpdate { settingsDataStore.setLanguage(language) }
    fun setOnboardingCompleted(completed: Boolean) = launchUpdate { settingsDataStore.setOnboardingCompleted(completed) }
    fun setRecordDiagnosticTimeline(enabled: Boolean) = launchUpdate {
        settingsDataStore.setRecordDiagnosticTimeline(enabled)
    }

    fun resetSessionTelemetry() {
        diagnosticsRepository.clearSessionTelemetry()
    }

    private fun launchUpdate(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
        }
    }

    class Factory(
        private val settingsDataStore: SettingsDataStore,
        private val diagnosticsRepository: DiagnosticsRepository,
        private val packageStatusChecker: PackageStatusChecker
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                settingsDataStore = settingsDataStore,
                diagnosticsRepository = diagnosticsRepository,
                packageStatusChecker = packageStatusChecker
            ) as T
        }
    }
}
