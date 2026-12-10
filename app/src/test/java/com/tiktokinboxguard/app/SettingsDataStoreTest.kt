package com.tiktokinboxguard.app

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.tiktokinboxguard.app.data.AppLanguage
import com.tiktokinboxguard.app.data.AppThemeMode
import com.tiktokinboxguard.app.data.SettingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsDataStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `settings DataStore persists isolated TikTok, Instagram, theme, and language preferences`() = runTest {
        val file = tempFolder.newFile("test_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val repo = SettingsDataStore(dataStore)

        repo.setInstagramEnabled(false)
        repo.setTikTokBlockExplore(false)
        repo.setThemeMode(AppThemeMode.DARK)
        repo.setLanguage(AppLanguage.INDONESIAN)
        repo.setOnboardingCompleted(true)

        val loaded = repo.preferencesFlow.first()
        assertTrue(loaded.tiktok.enabled)
        assertFalse(loaded.tiktok.blockExplore)
        assertFalse(loaded.instagram.enabled)
        assertEquals(AppThemeMode.DARK, loaded.themeMode)
        assertEquals(AppLanguage.INDONESIAN, loaded.language)
        assertTrue(loaded.onboardingCompleted)
    }

    @Test
    fun `turning off TikTok protection preserves all Instagram preferences`() = runTest {
        val file = tempFolder.newFile("isolation_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val repo = SettingsDataStore(dataStore)

        repo.setTikTokEnabled(false)
        val loaded = repo.preferencesFlow.first()
        assertFalse(loaded.tiktok.enabled)
        assertTrue(loaded.instagram.enabled)
        assertTrue(loaded.instagram.blockReels)
        assertTrue(loaded.instagram.allowSingleDmReel)
    }
}
