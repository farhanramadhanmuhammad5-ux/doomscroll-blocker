package com.tiktokinboxguard.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.guardPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tiktok_inbox_guard_settings"
)

class SettingsDataStore(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.guardPreferencesDataStore)

    private object Keys {
        val TIKTOK_ENABLED = booleanPreferencesKey("tiktok_enabled")
        val TIKTOK_BLOCK_FOR_YOU = booleanPreferencesKey("tiktok_block_for_you")
        val TIKTOK_BLOCK_FOLLOWING = booleanPreferencesKey("tiktok_block_following")
        val TIKTOK_BLOCK_EXPLORE = booleanPreferencesKey("tiktok_block_explore")
        val TIKTOK_BLOCK_SEARCH = booleanPreferencesKey("tiktok_block_search")
        val TIKTOK_REDIRECT_INBOX = booleanPreferencesKey("tiktok_redirect_inbox")
        val TIKTOK_ALLOW_DM_POST = booleanPreferencesKey("tiktok_allow_dm_post")
        val TIKTOK_BLOCK_VERTICAL_POST = booleanPreferencesKey("tiktok_block_vertical_post")
        val TIKTOK_ALLOW_STORIES = booleanPreferencesKey("tiktok_allow_stories")
        val TIKTOK_BLOCK_STORY_ORIGIN = booleanPreferencesKey("tiktok_block_story_origin")

        val IG_ENABLED = booleanPreferencesKey("ig_enabled")
        val IG_BLOCK_REELS = booleanPreferencesKey("ig_block_reels")
        val IG_BLOCK_REELS_RECS = booleanPreferencesKey("ig_block_reels_recs")
        val IG_BLOCK_REELS_FRIENDS = booleanPreferencesKey("ig_block_reels_friends")
        val IG_ALLOW_DM_REEL = booleanPreferencesKey("ig_allow_dm_reel")
        val IG_BLOCK_VERTICAL_REEL = booleanPreferencesKey("ig_block_vertical_reel")
        val IG_PRESERVE_OTHER = booleanPreferencesKey("ig_preserve_other")

        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val RECORD_DIAGNOSTIC_TIMELINE = booleanPreferencesKey("record_diagnostic_timeline")
    }

    val preferencesFlow: Flow<AppPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AppPreferences(
                tiktok = TikTokPreferences(
                    enabled = prefs[Keys.TIKTOK_ENABLED] ?: true,
                    blockForYou = prefs[Keys.TIKTOK_BLOCK_FOR_YOU] ?: true,
                    blockFollowing = prefs[Keys.TIKTOK_BLOCK_FOLLOWING] ?: true,
                    blockExplore = prefs[Keys.TIKTOK_BLOCK_EXPLORE] ?: true,
                    blockSearch = prefs[Keys.TIKTOK_BLOCK_SEARCH] ?: true,
                    redirectToInbox = prefs[Keys.TIKTOK_REDIRECT_INBOX] ?: true,
                    allowSingleDmPost = prefs[Keys.TIKTOK_ALLOW_DM_POST] ?: true,
                    blockVerticalPostNavigation = prefs[Keys.TIKTOK_BLOCK_VERTICAL_POST] ?: true,
                    allowFriendsStories = prefs[Keys.TIKTOK_ALLOW_STORIES] ?: true,
                    blockOriginalPostFromStory = prefs[Keys.TIKTOK_BLOCK_STORY_ORIGIN] ?: true
                ),
                instagram = InstagramPreferences(
                    enabled = prefs[Keys.IG_ENABLED] ?: true,
                    blockReels = prefs[Keys.IG_BLOCK_REELS] ?: true,
                    blockReelsRecommendations = prefs[Keys.IG_BLOCK_REELS_RECS] ?: true,
                    blockReelsFriends = prefs[Keys.IG_BLOCK_REELS_FRIENDS] ?: true,
                    allowSingleDmReel = prefs[Keys.IG_ALLOW_DM_REEL] ?: true,
                    blockVerticalReelNavigation = prefs[Keys.IG_BLOCK_VERTICAL_REEL] ?: true,
                    preserveOtherFeatures = prefs[Keys.IG_PRESERVE_OTHER] ?: true
                ),
                themeMode = prefs[Keys.APP_THEME_MODE]
                    ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                    ?: AppThemeMode.SYSTEM,
                language = prefs[Keys.APP_LANGUAGE]
                    ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                    ?: AppLanguage.SYSTEM,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                recordDiagnosticTimeline = prefs[Keys.RECORD_DIAGNOSTIC_TIMELINE] ?: true
            )
        }

    suspend fun setTikTokEnabled(enabled: Boolean) = update(Keys.TIKTOK_ENABLED, enabled)
    suspend fun setTikTokBlockForYou(enabled: Boolean) = update(Keys.TIKTOK_BLOCK_FOR_YOU, enabled)
    suspend fun setTikTokBlockFollowing(enabled: Boolean) = update(Keys.TIKTOK_BLOCK_FOLLOWING, enabled)
    suspend fun setTikTokBlockExplore(enabled: Boolean) = update(Keys.TIKTOK_BLOCK_EXPLORE, enabled)
    suspend fun setTikTokBlockSearch(enabled: Boolean) = update(Keys.TIKTOK_BLOCK_SEARCH, enabled)
    suspend fun setTikTokRedirectToInbox(enabled: Boolean) = update(Keys.TIKTOK_REDIRECT_INBOX, enabled)
    suspend fun setTikTokAllowSingleDmPost(enabled: Boolean) = update(Keys.TIKTOK_ALLOW_DM_POST, enabled)
    suspend fun setTikTokBlockVerticalPost(enabled: Boolean) = update(Keys.TIKTOK_BLOCK_VERTICAL_POST, enabled)
    suspend fun setTikTokAllowStories(enabled: Boolean) = update(Keys.TIKTOK_ALLOW_STORIES, enabled)
    suspend fun setTikTokBlockStoryOrigin(enabled: Boolean) = update(Keys.TIKTOK_BLOCK_STORY_ORIGIN, enabled)

    suspend fun setInstagramEnabled(enabled: Boolean) = update(Keys.IG_ENABLED, enabled)
    suspend fun setInstagramBlockReels(enabled: Boolean) = update(Keys.IG_BLOCK_REELS, enabled)
    suspend fun setInstagramBlockReelsRecommendations(enabled: Boolean) = update(Keys.IG_BLOCK_REELS_RECS, enabled)
    suspend fun setInstagramBlockReelsFriends(enabled: Boolean) = update(Keys.IG_BLOCK_REELS_FRIENDS, enabled)
    suspend fun setInstagramAllowSingleDmReel(enabled: Boolean) = update(Keys.IG_ALLOW_DM_REEL, enabled)
    suspend fun setInstagramBlockVerticalReel(enabled: Boolean) = update(Keys.IG_BLOCK_VERTICAL_REEL, enabled)
    suspend fun setInstagramPreserveOtherFeatures(enabled: Boolean) = update(Keys.IG_PRESERVE_OTHER, enabled)

    suspend fun setThemeMode(mode: AppThemeMode) = update(Keys.APP_THEME_MODE, mode.name)
    suspend fun setLanguage(language: AppLanguage) = update(Keys.APP_LANGUAGE, language.name)
    suspend fun setOnboardingCompleted(completed: Boolean) = update(Keys.ONBOARDING_COMPLETED, completed)
    suspend fun setRecordDiagnosticTimeline(enabled: Boolean) = update(Keys.RECORD_DIAGNOSTIC_TIMELINE, enabled)

    private suspend fun <T> update(key: Preferences.Key<T>, value: T) {
        dataStore.edit { prefs ->
            prefs[key] = value
        }
    }
}
