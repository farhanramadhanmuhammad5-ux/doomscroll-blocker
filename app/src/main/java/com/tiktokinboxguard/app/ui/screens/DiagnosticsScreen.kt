package com.tiktokinboxguard.app.ui.screens

import android.os.Build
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MovieFilter
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tiktokinboxguard.app.BuildConfig
import com.tiktokinboxguard.app.R
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.OperationOutcome
import com.tiktokinboxguard.app.ui.GuardUiState
import com.tiktokinboxguard.app.ui.components.NoticeCard
import com.tiktokinboxguard.app.ui.components.SectionCard
import com.tiktokinboxguard.app.ui.components.StatusInfoRow
import com.tiktokinboxguard.app.ui.components.StatusTone

@Composable
fun DiagnosticsScreen(
    uiState: GuardUiState,
    onResetTelemetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diag = uiState.diagnostics
    val env = uiState.environment
    val themeMode = uiState.preferences.themeMode

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("diagnostics_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                Text(
                    text = stringResource(R.string.diagnostics_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                NoticeCard(
                    title = stringResource(R.string.diagnostics_title),
                    body = stringResource(R.string.diagnostics_privacy_note),
                    icon = Icons.Outlined.PrivacyTip
                )
            }
        }

        item {
            SectionCard(
                title = stringResource(R.string.diag_device_info),
                icon = Icons.Outlined.Memory,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                MonoKeyValueRow(
                    label = stringResource(R.string.diag_android_version),
                    value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                )
                MonoKeyValueRow(
                    label = stringResource(R.string.diag_manufacturer),
                    value = "${Build.MANUFACTURER} ${Build.MODEL}"
                )
                MonoKeyValueRow(
                    label = stringResource(R.string.diag_app_version),
                    value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                )
                MonoKeyValueRow(
                    label = stringResource(R.string.diag_min_target_sdk),
                    value = "minSdk 24 / targetSdk 36"
                )
            }
        }

        item {
            SectionCard(
                title = stringResource(R.string.diag_service_health),
                icon = Icons.Outlined.BugReport,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                StatusInfoRow(
                    label = stringResource(R.string.label_accessibility_status),
                    valueText = when {
                        env.accessibilityServiceBound -> stringResource(R.string.service_status_active)
                        env.accessibilityEnabledInSettings -> stringResource(R.string.service_status_enabled_unbound)
                        else -> stringResource(R.string.status_disabled)
                    },
                    tone = when {
                        env.accessibilityServiceBound -> StatusTone.VERIFIED
                        env.accessibilityEnabledInSettings -> StatusTone.WARNING
                        else -> StatusTone.BLOCKED
                    },
                    themeMode = themeMode
                )
                StatusInfoRow(
                    label = env.detectedTikTokPackage ?: stringResource(R.string.tiktok_card_package),
                    valueText = stringResource(if (env.tikTokInstalled) R.string.status_installed else R.string.status_not_installed),
                    tone = if (env.tikTokInstalled) StatusTone.VERIFIED else StatusTone.NEUTRAL,
                    themeMode = themeMode
                )
                StatusInfoRow(
                    label = stringResource(R.string.instagram_card_package),
                    valueText = stringResource(if (env.instagramInstalled) R.string.status_installed else R.string.status_not_installed),
                    tone = if (env.instagramInstalled) StatusTone.VERIFIED else StatusTone.NEUTRAL,
                    themeMode = themeMode
                )
                MonoKeyValueRow(
                    label = stringResource(R.string.diag_events_processed),
                    value = diag.eventsProcessedCount.toString()
                )
            }
        }

        item {
            SectionCard(
                title = stringResource(R.string.diag_tiktok_engine),
                icon = Icons.Outlined.Forum,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                MonoKeyValueRow(stringResource(R.string.diag_current_state), diag.tikTokState.name)
                MonoKeyValueRow(stringResource(R.string.diag_last_category), diag.tikTokLastPageCategory)
                StatusInfoRow(
                    label = stringResource(R.string.diag_redirect_outcome),
                    valueText = diag.tikTokRedirectOutcome.name,
                    tone = outcomeTone(diag.tikTokRedirectOutcome),
                    themeMode = themeMode
                )
                StatusInfoRow(
                    label = stringResource(R.string.diag_recovery_outcome),
                    valueText = diag.tikTokRecoveryOutcome.name,
                    tone = outcomeTone(diag.tikTokRecoveryOutcome),
                    themeMode = themeMode
                )
                StatusInfoRow(
                    label = stringResource(R.string.diag_last_error),
                    valueText = diag.tikTokErrorCategory.name,
                    tone = if (diag.tikTokErrorCategory == ErrorCategory.NONE) StatusTone.NEUTRAL else StatusTone.WARNING,
                    themeMode = themeMode
                )
            }
        }

        item {
            SectionCard(
                title = stringResource(R.string.diag_instagram_engine),
                icon = Icons.Outlined.MovieFilter,
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                MonoKeyValueRow(stringResource(R.string.diag_current_state), diag.instagramState.name)
                MonoKeyValueRow(stringResource(R.string.diag_last_category), diag.instagramLastPageCategory)
                StatusInfoRow(
                    label = stringResource(R.string.diag_recovery_outcome),
                    valueText = diag.instagramRecoveryOutcome.name,
                    tone = outcomeTone(diag.instagramRecoveryOutcome),
                    themeMode = themeMode
                )
                StatusInfoRow(
                    label = stringResource(R.string.diag_last_error),
                    valueText = diag.instagramErrorCategory.name,
                    tone = if (diag.instagramErrorCategory == ErrorCategory.NONE) StatusTone.NEUTRAL else StatusTone.WARNING,
                    themeMode = themeMode
                )
            }
        }

        item {
            SectionCard(
                title = stringResource(R.string.diag_timeline_title),
                headerAction = {
                    OutlinedButton(
                        onClick = onResetTelemetry,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reset_telemetry_button")
                    ) {
                        Text(text = stringResource(R.string.diag_clear_timeline))
                    }
                },
                modifier = Modifier.widthIn(max = 760.dp)
            ) {
                if (diag.sanitizedTimeline.isEmpty()) {
                    Text(
                        text = stringResource(R.string.diag_timeline_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    diag.sanitizedTimeline.forEachIndexed { idx, entry ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = "[${entry.engine.name}] ${entry.stateName} -> ${entry.actionName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "outcome=${entry.outcome.name}, error=${entry.errorCategory.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < diag.sanitizedTimeline.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoKeyValueRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun outcomeTone(outcome: OperationOutcome): StatusTone {
    return when (outcome) {
        OperationOutcome.SUCCESS -> StatusTone.VERIFIED
        OperationOutcome.PENDING, OperationOutcome.UNVERIFIED -> StatusTone.WARNING
        OperationOutcome.FAILED -> StatusTone.BLOCKED
        OperationOutcome.IDLE, OperationOutcome.SKIPPED -> StatusTone.NEUTRAL
    }
}
