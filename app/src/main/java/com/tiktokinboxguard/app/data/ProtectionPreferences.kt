package com.tiktokinboxguard.app.data

enum class AppThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    INDONESIAN("in")
}

data class TikTokPreferences(
    val enabled: Boolean = true,
    val blockForYou: Boolean = true,
    val blockFollowing: Boolean = true,
    val blockExplore: Boolean = true,
    val blockSearch: Boolean = true,
    val redirectToInbox: Boolean = true,
    val allowSingleDmPost: Boolean = true,
    val blockVerticalPostNavigation: Boolean = true,
    val allowFriendsStories: Boolean = true,
    val blockOriginalPostFromStory: Boolean = true
)

data class InstagramPreferences(
    val enabled: Boolean = true,
    val blockReels: Boolean = true,
    val blockReelsRecommendations: Boolean = true,
    val blockReelsFriends: Boolean = true,
    val allowSingleDmReel: Boolean = true,
    val blockVerticalReelNavigation: Boolean = true,
    val preserveOtherFeatures: Boolean = true
)

data class AppPreferences(
    val tiktok: TikTokPreferences = TikTokPreferences(),
    val instagram: InstagramPreferences = InstagramPreferences(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val recordDiagnosticTimeline: Boolean = true
)
