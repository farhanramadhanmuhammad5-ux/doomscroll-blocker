package com.tiktokinboxguard.app

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SettingsDataStoreAndUiRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches TikTok Inbox Guard in English and Indonesian`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("TikTok Inbox Guard", context.getString(R.string.app_name))

        val idConfig = Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("in"))
        }
        val idContext = context.createConfigurationContext(idConfig)
        assertEquals("Dasbor", idContext.getString(R.string.nav_dashboard))
    }

    @Test
    fun `dashboard renders both cards and navigates across Settings, Permissions, Diagnostics, and About`() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tiktok_protection_card").assertIsDisplayed()
        composeRule.onNodeWithTag("instagram_protection_card").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_tab_tiktok").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_tab_instagram").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setting_ig_enable").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_permissions").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("permissions_open_settings_button").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("nav_diagnostics").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("diagnostics_list")
            .performScrollToNode(hasTestTag("reset_telemetry_button"))
        composeRule.onNodeWithTag("reset_telemetry_button").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_about").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_dashboard").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("service_status_pill"))
        composeRule.onNodeWithTag("service_status_pill").assertIsDisplayed()
    }
}
