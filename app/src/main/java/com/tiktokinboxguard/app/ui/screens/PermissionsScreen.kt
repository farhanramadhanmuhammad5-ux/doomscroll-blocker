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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import com.tiktokinboxguard.app.R
import com.tiktokinboxguard.app.ui.GuardUiState
import com.tiktokinboxguard.app.ui.components.NoticeCard
import com.tiktokinboxguard.app.ui.components.SectionCard
import com.tiktokinboxguard.app.ui.components.StatusPill
import com.tiktokinboxguard.app.ui.components.StatusTone

@Composable
fun PermissionsScreen(
    uiState: GuardUiState,
    onMarkReviewed: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val disclosureItems = listOf(
        R.string.perm_1_title to R.string.perm_1_body,
        R.string.perm_2_title to R.string.perm_2_body,
        R.string.perm_3_title to R.string.perm_3_body,
        R.string.perm_4_title to R.string.perm_4_body,
        R.string.perm_5_title to R.string.perm_5_body,
        R.string.perm_6_title to R.string.perm_6_body
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.permissions_title),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.preferences.onboardingCompleted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(
                            text = stringResource(R.string.perm_reviewed_badge),
                            tone = StatusTone.VERIFIED,
                            themeMode = uiState.preferences.themeMode
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.permissions_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SectionCard(
                title = stringResource(R.string.service_status_title),
                icon = Icons.Outlined.PrivacyTip,
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                disclosureItems.forEachIndexed { index, (titleRes, bodyRes) ->
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(bodyRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (index < disclosureItems.lastIndex) {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onMarkReviewed()
                            onOpenAccessibilitySettings()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("permissions_open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.service_open_settings))
                    }
                    if (!uiState.preferences.onboardingCompleted) {
                        OutlinedButton(
                            onClick = onMarkReviewed,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("permissions_mark_reviewed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = stringResource(R.string.perm_mark_reviewed))
                        }
                    }
                }
            }
        }

        item {
            NoticeCard(
                title = stringResource(R.string.perm_oem_tip_title),
                body = stringResource(R.string.perm_oem_tip_body),
                icon = Icons.Outlined.BatteryAlert,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }
    }
}
