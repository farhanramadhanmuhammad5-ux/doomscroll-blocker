package com.tiktokinboxguard.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tiktokinboxguard.app.R
import com.tiktokinboxguard.app.data.AppThemeMode
import com.tiktokinboxguard.app.data.OperationOutcome
import com.tiktokinboxguard.app.ui.GuardUiState
import com.tiktokinboxguard.app.ui.components.SectionCard
import com.tiktokinboxguard.app.ui.components.StatusInfoRow
import com.tiktokinboxguard.app.ui.components.StatusPill
import com.tiktokinboxguard.app.ui.components.StatusTone

@Composable
fun DashboardScreen(
    uiState: GuardUiState,
    onToggleTikTokEnabled: (Boolean) -> Unit,
    onToggleInstagramEnabled: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onConfigureTikTok: () -> Unit,
    onConfigureInstagram: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode = uiState.preferences.themeMode
    val serviceActive = uiState.environment.accessibilityServiceBound
    val serviceEnabledInSettings = uiState.environment.accessibilityEnabledInSettings

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.dashboard_hero_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                ServiceStatusHeroCard(
                    serviceBound = serviceActive,
                    serviceEnabledInSettings = serviceEnabledInSettings,
                    themeMode = themeMode,
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onNavigateToPermissions = onNavigateToPermissions,
                    modifier = Modifier.widthIn(max = 1040.dp)
                )
            }

            item {
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 1040.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        TikTokDashboardCard(
                            uiState = uiState,
                            onToggleEnabled = onToggleTikTokEnabled,
                            onConfigure = onConfigureTikTok,
                            modifier = Modifier.weight(1f)
                        )
                        InstagramDashboardCard(
                            uiState = uiState,
                            onToggleEnabled = onToggleInstagramEnabled,
                            onConfigure = onConfigureInstagram,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TikTokDashboardCard(
                            uiState = uiState,
                            onToggleEnabled = onToggleTikTokEnabled,
                            onConfigure = onConfigureTikTok
                        )
                        InstagramDashboardCard(
                            uiState = uiState,
                            onToggleEnabled = onToggleInstagramEnabled,
                            onConfigure = onConfigureInstagram
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceStatusHeroCard(
    serviceBound: Boolean,
    serviceEnabledInSettings: Boolean,
    themeMode: AppThemeMode,
    onOpenAccessibilitySettings: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusText = when {
        serviceBound -> stringResource(R.string.service_status_active)
        serviceEnabledInSettings -> stringResource(R.string.service_status_enabled_unbound)
        else -> stringResource(R.string.service_status_disabled)
    }
    val statusTone = when {
        serviceBound -> StatusTone.VERIFIED
        serviceEnabledInSettings -> StatusTone.WARNING
        else -> StatusTone.BLOCKED
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (serviceBound) Icons.Outlined.VerifiedUser else Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.service_status_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    text = statusText,
                    tone = statusTone,
                    themeMode = themeMode,
                    modifier = Modifier.testTag("service_status_pill")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.service_banner_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_accessibility_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.service_open_settings))
                }
                OutlinedButton(
                    onClick = onNavigateToPermissions,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("review_disclosure_button")
                ) {
                    Text(text = stringResource(R.string.service_review_permissions))
                }
            }
        }
    }
}

@Composable
private fun TikTokDashboardCard(
    uiState: GuardUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences.tiktok
    val env = uiState.environment
    val diag = uiState.diagnostics
    val themeMode = uiState.preferences.themeMode
    val serviceActive = env.accessibilityServiceBound

    SectionCard(
        title = stringResource(R.string.tiktok_card_title),
        subtitle = env.detectedTikTokPackage ?: stringResource(R.string.tiktok_card_package),
        icon = Icons.Outlined.Forum,
        headerAction = {
            Switch(
                checked = prefs.enabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dashboard_tiktok_switch")
            )
        },
        modifier = modifier.testTag("tiktok_protection_card")
    ) {
        StatusInfoRow(
            label = stringResource(R.string.label_app_installed),
            valueText = stringResource(if (env.tikTokInstalled) R.string.status_installed else R.string.status_not_installed),
            tone = if (env.tikTokInstalled) StatusTone.VERIFIED else StatusTone.NEUTRAL,
            themeMode = themeMode
        )
        StatusInfoRow(
            label = stringResource(R.string.label_protection_toggle),
            valueText = stringResource(if (prefs.enabled) R.string.status_enabled else R.string.status_disabled),
            tone = if (prefs.enabled) {
                if (serviceActive) StatusTone.VERIFIED else StatusTone.WARNING
            } else {
                StatusTone.NEUTRAL
            },
            themeMode = themeMode
        )
        StatusInfoRow(
            label = stringResource(R.string.label_accessibility_status),
            valueText = when {
                serviceActive -> stringResource(R.string.status_active)
                env.accessibilityEnabledInSettings -> stringResource(R.string.status_waiting_service)
                else -> stringResource(R.string.status_disabled)
            },
            tone = when {
                serviceActive -> StatusTone.VERIFIED
                env.accessibilityEnabledInSettings -> StatusTone.WARNING
                else -> StatusTone.BLOCKED
            },
            themeMode = themeMode
        )

        // Never show a green verified indicator unless redirect has actually been verified.
        val (redirectText, redirectTone) = when {
            !prefs.enabled || !prefs.redirectToInbox -> stringResource(R.string.status_disabled) to StatusTone.NEUTRAL
            !serviceActive -> stringResource(R.string.status_waiting_service) to StatusTone.WARNING
            diag.tikTokRedirectOutcome == OperationOutcome.SUCCESS -> stringResource(R.string.status_verified) to StatusTone.VERIFIED
            else -> stringResource(R.string.status_unverified) to StatusTone.WARNING
        }
        StatusInfoRow(
            label = stringResource(R.string.label_inbox_redirection),
            valueText = redirectText,
            tone = redirectTone,
            themeMode = themeMode
        )

        RestrictionStatusRow(
            label = stringResource(R.string.label_for_you_restriction),
            ruleEnabled = prefs.enabled && prefs.blockForYou,
            serviceActive = serviceActive,
            themeMode = themeMode
        )
        RestrictionStatusRow(
            label = stringResource(R.string.label_following_restriction),
            ruleEnabled = prefs.enabled && prefs.blockFollowing,
            serviceActive = serviceActive,
            themeMode = themeMode
        )
        RestrictionStatusRow(
            label = stringResource(R.string.label_explore_restriction),
            ruleEnabled = prefs.enabled && prefs.blockExplore,
            serviceActive = serviceActive,
            themeMode = themeMode
        )
        RestrictionStatusRow(
            label = stringResource(R.string.label_search_restriction),
            ruleEnabled = prefs.enabled && prefs.blockSearch,
            serviceActive = serviceActive,
            themeMode = themeMode
        )
        StatusInfoRow(
            label = stringResource(R.string.label_dm_single_post),
            valueText = stringResource(if (prefs.allowSingleDmPost) R.string.status_allowed else R.string.status_blocked),
            tone = if (prefs.allowSingleDmPost) StatusTone.VERIFIED else StatusTone.NEUTRAL,
            themeMode = themeMode
        )
        StatusInfoRow(
            label = stringResource(R.string.label_stories_exception),
            valueText = stringResource(if (prefs.allowFriendsStories) R.string.status_allowed else R.string.status_blocked),
            tone = if (prefs.allowFriendsStories) StatusTone.VERIFIED else StatusTone.NEUTRAL,
            themeMode = themeMode
        )

        Spacer(modifier = Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onConfigure,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("configure_tiktok_button")
        ) {
            Icon(imageVector = Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.action_configure_tiktok))
        }
    }
}

@Composable
private fun InstagramDashboardCard(
    uiState: GuardUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.preferences.instagram
    val env = uiState.environment
    val themeMode = uiState.preferences.themeMode
    val serviceActive = env.accessibilityServiceBound

    SectionCard(
        title = stringResource(R.string.instagram_card_title),
        subtitle = stringResource(R.string.instagram_card_package),
        icon = Icons.Outlined.MovieFilter,
        headerAction = {
            Switch(
                checked = prefs.enabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dashboard_instagram_switch")
            )
        },
        modifier = modifier.testTag("instagram_protection_card")
    ) {
        StatusInfoRow(
            label = stringResource(R.string.label_app_installed),
            valueText = stringResource(if (env.instagramInstalled) R.string.status_installed else R.string.status_not_installed),
            tone = if (env.instagramInstalled) StatusTone.VERIFIED else StatusTone.NEUTRAL,
            themeMode = themeMode
        )
        StatusInfoRow(
            label = stringResource(R.string.label_protection_toggle),
            valueText = stringResource(if (prefs.enabled) R.string.status_enabled else R.string.status_disabled),
            tone = if (prefs.enabled) {
                if (serviceActive) StatusTone.VERIFIED else StatusTone.WARNING
            } else {
                StatusTone.NEUTRAL
            },
            themeMode = themeMode
        )
        StatusInfoRow(
            label = stringResource(R.string.label_accessibility_status),
            valueText = when {
                serviceActive -> stringResource(R.string.status_active)
                env.accessibilityEnabledInSettings -> stringResource(R.string.status_waiting_service)
                else -> stringResource(R.string.status_disabled)
            },
            tone = when {
                serviceActive -> StatusTone.VERIFIED
                env.accessibilityEnabledInSettings -> StatusTone.WARNING
                else -> StatusTone.BLOCKED
            },
            themeMode = themeMode
        )
        RestrictionStatusRow(
            label = stringResource(R.string.label_reels_blocking),
            ruleEnabled = prefs.enabled && prefs.blockReels,
            serviceActive = serviceActive,
            themeMode = themeMode
        )
        StatusInfoRow(
            label = stringResource(R.string.label_dm_single_reel),
            valueText = stringResource(if (prefs.allowSingleDmReel) R.string.status_allowed else R.string.status_blocked),
            tone = if (prefs.allowSingleDmReel) StatusTone.VERIFIED else StatusTone.NEUTRAL,
            themeMode = themeMode
        )
        RestrictionStatusRow(
            label = stringResource(R.string.label_vertical_reels_guard),
            ruleEnabled = prefs.enabled && prefs.blockVerticalReelNavigation,
            serviceActive = serviceActive,
            themeMode = themeMode
        )

        Spacer(modifier = Modifier.height(12.dp))
        FilledTonalButton(
            onClick = onConfigure,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("configure_instagram_button")
        ) {
            Icon(imageVector = Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.action_configure_instagram))
        }
    }
}

@Composable
private fun RestrictionStatusRow(
    label: String,
    ruleEnabled: Boolean,
    serviceActive: Boolean,
    themeMode: AppThemeMode
) {
    val (text, tone) = when {
        !ruleEnabled -> stringResource(R.string.status_disabled) to StatusTone.NEUTRAL
        !serviceActive -> stringResource(R.string.status_waiting_service) to StatusTone.WARNING
        else -> stringResource(R.string.status_active) to StatusTone.VERIFIED
    }
    StatusInfoRow(
        label = label,
        valueText = text,
        tone = tone,
        themeMode = themeMode
    )
}
