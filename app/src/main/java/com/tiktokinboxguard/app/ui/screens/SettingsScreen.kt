package com.tiktokinboxguard.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tiktokinboxguard.app.R
import com.tiktokinboxguard.app.data.AppLanguage
import com.tiktokinboxguard.app.data.AppThemeMode
import com.tiktokinboxguard.app.ui.GuardUiState
import com.tiktokinboxguard.app.ui.MainViewModel
import com.tiktokinboxguard.app.ui.components.NoticeCard
import com.tiktokinboxguard.app.ui.components.SectionCard
import com.tiktokinboxguard.app.ui.components.SettingToggleRow

enum class SettingsTab {
    TIKTOK,
    INSTAGRAM,
    GENERAL
}

@Composable
fun SettingsScreen(
    uiState: GuardUiState,
    selectedTab: SettingsTab,
    onSelectTab: (SettingsTab) -> Unit,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val tabIndex = selectedTab.ordinal

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TabRow(
            selectedTabIndex = tabIndex,
            modifier = Modifier.fillMaxWidth()
        ) {
            Tab(
                selected = selectedTab == SettingsTab.TIKTOK,
                onClick = { onSelectTab(SettingsTab.TIKTOK) },
                text = { Text(stringResource(R.string.settings_tab_tiktok)) },
                modifier = Modifier.testTag("settings_tab_tiktok")
            )
            Tab(
                selected = selectedTab == SettingsTab.INSTAGRAM,
                onClick = { onSelectTab(SettingsTab.INSTAGRAM) },
                text = { Text(stringResource(R.string.settings_tab_instagram)) },
                modifier = Modifier.testTag("settings_tab_instagram")
            )
            Tab(
                selected = selectedTab == SettingsTab.GENERAL,
                onClick = { onSelectTab(SettingsTab.GENERAL) },
                text = { Text(stringResource(R.string.settings_tab_general)) },
                modifier = Modifier.testTag("settings_tab_general")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                NoticeCard(
                    title = stringResource(R.string.nav_settings),
                    body = stringResource(R.string.settings_isolation_note),
                    icon = Icons.Outlined.Lock,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }

            item {
                when (selectedTab) {
                    SettingsTab.TIKTOK -> TikTokSettingsCard(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                    SettingsTab.INSTAGRAM -> InstagramSettingsCard(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                    SettingsTab.GENERAL -> GeneralSettingsCard(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TikTokSettingsCard(
    uiState: GuardUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences.tiktok
    SectionCard(
        title = stringResource(R.string.tiktok_card_title),
        subtitle = stringResource(R.string.tiktok_card_package),
        icon = Icons.Outlined.Forum,
        modifier = modifier
    ) {
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_enable),
            description = stringResource(R.string.setting_tiktok_enable_desc),
            checked = prefs.enabled,
            onCheckedChange = viewModel::setTikTokEnabled,
            testTag = "setting_tiktok_enable"
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_redirect_inbox),
            description = stringResource(R.string.setting_tiktok_redirect_inbox_desc),
            checked = prefs.redirectToInbox,
            onCheckedChange = viewModel::setTikTokRedirectToInbox,
            testTag = "setting_tiktok_redirect_inbox",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_block_for_you),
            description = stringResource(R.string.setting_tiktok_block_for_you_desc),
            checked = prefs.blockForYou,
            onCheckedChange = viewModel::setTikTokBlockForYou,
            testTag = "setting_tiktok_block_for_you",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_block_following),
            description = stringResource(R.string.setting_tiktok_block_following_desc),
            checked = prefs.blockFollowing,
            onCheckedChange = viewModel::setTikTokBlockFollowing,
            testTag = "setting_tiktok_block_following",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_block_explore),
            description = stringResource(R.string.setting_tiktok_block_explore_desc),
            checked = prefs.blockExplore,
            onCheckedChange = viewModel::setTikTokBlockExplore,
            testTag = "setting_tiktok_block_explore",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_block_search),
            description = stringResource(R.string.setting_tiktok_block_search_desc),
            checked = prefs.blockSearch,
            onCheckedChange = viewModel::setTikTokBlockSearch,
            testTag = "setting_tiktok_block_search",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_allow_dm_post),
            description = stringResource(R.string.setting_tiktok_allow_dm_post_desc),
            checked = prefs.allowSingleDmPost,
            onCheckedChange = viewModel::setTikTokAllowSingleDmPost,
            testTag = "setting_tiktok_allow_dm_post",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_block_vertical_post),
            description = stringResource(R.string.setting_tiktok_block_vertical_post_desc),
            checked = prefs.blockVerticalPostNavigation,
            onCheckedChange = viewModel::setTikTokBlockVerticalPost,
            testTag = "setting_tiktok_block_vertical_post",
            enabled = prefs.enabled && prefs.allowSingleDmPost
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_allow_stories),
            description = stringResource(R.string.setting_tiktok_allow_stories_desc),
            checked = prefs.allowFriendsStories,
            onCheckedChange = viewModel::setTikTokAllowStories,
            testTag = "setting_tiktok_allow_stories",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_tiktok_block_story_origin),
            description = stringResource(R.string.setting_tiktok_block_story_origin_desc),
            checked = prefs.blockOriginalPostFromStory,
            onCheckedChange = viewModel::setTikTokBlockStoryOrigin,
            testTag = "setting_tiktok_block_story_origin",
            enabled = prefs.enabled && prefs.allowFriendsStories
        )
    }
}

@Composable
private fun InstagramSettingsCard(
    uiState: GuardUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences.instagram
    SectionCard(
        title = stringResource(R.string.instagram_card_title),
        subtitle = stringResource(R.string.instagram_card_package),
        icon = Icons.Outlined.MovieFilter,
        modifier = modifier
    ) {
        SettingToggleRow(
            title = stringResource(R.string.setting_ig_enable),
            description = stringResource(R.string.setting_ig_enable_desc),
            checked = prefs.enabled,
            onCheckedChange = viewModel::setInstagramEnabled,
            testTag = "setting_ig_enable"
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        SettingToggleRow(
            title = stringResource(R.string.setting_ig_block_reels),
            description = stringResource(R.string.setting_ig_block_reels_desc),
            checked = prefs.blockReels,
            onCheckedChange = viewModel::setInstagramBlockReels,
            testTag = "setting_ig_block_reels",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_ig_block_recommendations),
            description = stringResource(R.string.setting_ig_block_recommendations_desc),
            checked = prefs.blockReelsRecommendations,
            onCheckedChange = viewModel::setInstagramBlockReelsRecommendations,
            testTag = "setting_ig_block_recommendations",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_ig_block_friends),
            description = stringResource(R.string.setting_ig_block_friends_desc),
            checked = prefs.blockReelsFriends,
            onCheckedChange = viewModel::setInstagramBlockReelsFriends,
            testTag = "setting_ig_block_friends",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_ig_allow_dm_reel),
            description = stringResource(R.string.setting_ig_allow_dm_reel_desc),
            checked = prefs.allowSingleDmReel,
            onCheckedChange = viewModel::setInstagramAllowSingleDmReel,
            testTag = "setting_ig_allow_dm_reel",
            enabled = prefs.enabled
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_ig_block_vertical_reel),
            description = stringResource(R.string.setting_ig_block_vertical_reel_desc),
            checked = prefs.blockVerticalReelNavigation,
            onCheckedChange = viewModel::setInstagramBlockVerticalReel,
            testTag = "setting_ig_block_vertical_reel",
            enabled = prefs.enabled && prefs.allowSingleDmReel
        )
        SettingToggleRow(
            title = stringResource(R.string.setting_ig_preserve_social),
            description = stringResource(R.string.setting_ig_preserve_social_desc),
            checked = prefs.preserveOtherFeatures,
            onCheckedChange = viewModel::setInstagramPreserveOtherFeatures,
            testTag = "setting_ig_preserve_social",
            enabled = false
        )
    }
}

@Composable
private fun GeneralSettingsCard(
    uiState: GuardUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences
    SectionCard(
        title = stringResource(R.string.settings_tab_general),
        icon = Icons.Outlined.Tune,
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.setting_general_theme),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppThemeMode.entries.forEach { mode ->
                val labelRes = when (mode) {
                    AppThemeMode.SYSTEM -> R.string.theme_system
                    AppThemeMode.LIGHT -> R.string.theme_light
                    AppThemeMode.DARK -> R.string.theme_dark
                }
                FilterChip(
                    selected = prefs.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("theme_chip_${mode.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.setting_general_language),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val labelRes = when (lang) {
                    AppLanguage.SYSTEM -> R.string.lang_system
                    AppLanguage.ENGLISH -> R.string.lang_english
                    AppLanguage.INDONESIAN -> R.string.lang_indonesian
                }
                FilterChip(
                    selected = prefs.language == lang,
                    onClick = { viewModel.setLanguage(lang) },
                    label = { Text(stringResource(labelRes)) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lang_chip_${lang.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        SettingToggleRow(
            title = stringResource(R.string.setting_general_diagnostics_timeline),
            description = stringResource(R.string.setting_general_diagnostics_timeline_desc),
            checked = prefs.recordDiagnosticTimeline,
            onCheckedChange = viewModel::setRecordDiagnosticTimeline,
            testTag = "setting_record_timeline"
        )
    }
}
