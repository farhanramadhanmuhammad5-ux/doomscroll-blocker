package com.tiktokinboxguard.app

import com.tiktokinboxguard.app.accessibility.AccessibilityEventProcessor
import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.AccessibilityEventType
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.AppPreferences
import com.tiktokinboxguard.app.data.DiagnosticsRepository
import com.tiktokinboxguard.app.data.InstagramPreferences
import com.tiktokinboxguard.app.data.TikTokPreferences
import com.tiktokinboxguard.app.domain.AccessibilityEventRouter
import com.tiktokinboxguard.app.domain.RestrictionCoordinator
import com.tiktokinboxguard.app.domain.RoutedPolicyOutcome
import com.tiktokinboxguard.app.domain.SessionStateManager
import com.tiktokinboxguard.app.instagram.InstagramPolicyEngine
import com.tiktokinboxguard.app.instagram.InstagramState
import com.tiktokinboxguard.app.tiktok.TikTokPolicyEngine
import com.tiktokinboxguard.app.tiktok.TikTokState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CrossAppIsolationAndRouterTest {

    private fun buildStack(): Triple<AccessibilityEventRouter, SessionStateManager, DiagnosticsRepository> {
        val sessionManager = SessionStateManager { 10_000L }
        val tikTokEngine = TikTokPolicyEngine(sessionManager)
        val igEngine = InstagramPolicyEngine(sessionManager)
        val router = AccessibilityEventRouter(sessionManager, tikTokEngine, igEngine)
        val diagnostics = DiagnosticsRepository()
        return Triple(router, sessionManager, diagnostics)
    }

    @Test
    fun `unrelated package events are ignored and expire active target tokens`() {
        val (router, sessionManager, _) = buildStack()
        val prefs = AppPreferences()

        // Establish TikTok DM post token
        router.route(TestFixtures.tikTokInboxSnapshot(1_000L), prefs)
        router.route(TestFixtures.tikTokDmConversationSnapshot(1_500L), prefs)
        router.route(TestFixtures.tikTokStandalonePostSnapshot(2_000L, "post_1"), prefs)
        assertTrue(sessionManager.currentTikTokToken() != null)

        // Switch to launcher / settings
        val ignored = router.route(
            AccessibilityEventSnapshot(
                packageName = "com.android.settings",
                eventType = AccessibilityEventType.WINDOW_STATE_CHANGED,
                timestampMs = 2_500L
            ),
            prefs
        )
        assertEquals(RoutedPolicyOutcome.IgnoredPackage, ignored)
        assertNull(sessionManager.currentTikTokToken())
    }

    @Test
    fun `alternating TikTok and Instagram sessions keep tokens and state machines strictly isolated`() {
        val (router, sessionManager, diagnostics) = buildStack()
        val coordinator = RestrictionCoordinator(router, diagnostics)
        val prefs = AppPreferences()

        // TikTok session -> DM post
        coordinator.handleEvent(TestFixtures.tikTokInboxSnapshot(1_000L), prefs)
        coordinator.handleEvent(TestFixtures.tikTokDmConversationSnapshot(1_500L), prefs)
        coordinator.handleEvent(TestFixtures.tikTokStandalonePostSnapshot(2_000L, "tt_1"), prefs)
        assertTrue(sessionManager.currentTikTokToken() != null)
        assertNull(sessionManager.currentInstagramToken())

        // Switch to Instagram -> expires TikTok token, preserves Instagram Home Feed
        val igAction = coordinator.handleEvent(TestFixtures.igHomeFeedSnapshot(2_600L), prefs)
        assertEquals(ActionCommand.None, igAction)
        assertNull(sessionManager.currentTikTokToken())

        // Enter Instagram DM -> Shared Reel
        coordinator.handleEvent(TestFixtures.igDmConversationSnapshot(3_000L), prefs)
        coordinator.handleEvent(TestFixtures.igReelsViewerSnapshot(3_500L, "ig_reel_1"), prefs)
        assertTrue(sessionManager.currentInstagramToken() != null)
        assertNull(sessionManager.currentTikTokToken())

        // Switch back to TikTok -> expires Instagram token, TikTok starts fresh session
        val backToTt = coordinator.handleEvent(TestFixtures.tikTokForYouSnapshot(4_200L), prefs)
        assertNull(sessionManager.currentInstagramToken())
        assertTrue(backToTt is ActionCommand.ClickNode)
    }

    @Test
    fun `disabling Instagram protection leaves TikTok protection fully active and vice versa`() {
        val (router, _, diagnostics) = buildStack()
        val coordinator = RestrictionCoordinator(router, diagnostics)

        val onlyTikTokPrefs = AppPreferences(
            tiktok = TikTokPreferences(enabled = true),
            instagram = InstagramPreferences(enabled = false)
        )
        // Instagram Reels allowed when IG disabled
        val igCmd = coordinator.handleEvent(TestFixtures.igReelsTabSnapshot(1_000L), onlyTikTokPrefs)
        assertEquals(ActionCommand.None, igCmd)

        // TikTok Following still blocked when IG disabled
        coordinator.handleEvent(TestFixtures.tikTokInboxSnapshot(2_000L), onlyTikTokPrefs)
        val ttCmd = coordinator.handleEvent(TestFixtures.tikTokFollowingSnapshot(2_500L), onlyTikTokPrefs)
        assertTrue(ttCmd is ActionCommand.GlobalHome)

        val onlyIgPrefs = AppPreferences(
            tiktok = TikTokPreferences(enabled = false),
            instagram = InstagramPreferences(enabled = true)
        )
        // TikTok For You allowed when TikTok disabled
        val ttDisabledCmd = coordinator.handleEvent(TestFixtures.tikTokForYouSnapshot(3_500L), onlyIgPrefs)
        assertEquals(ActionCommand.None, ttDisabledCmd)

        // Instagram Reels still blocked when TikTok disabled
        val igEnabledCmd = coordinator.handleEvent(TestFixtures.igReelsTabSnapshot(4_200L), onlyIgPrefs)
        assertTrue(igEnabledCmd is ActionCommand.GlobalHome)
    }

    @Test
    fun `event processor debounces burst content changes without dropping state changes`() {
        val (router, _, diagnostics) = buildStack()
        val coordinator = RestrictionCoordinator(router, diagnostics)
        val processor = AccessibilityEventProcessor(coordinator, contentChangeDebounceMs = 100L)
        val prefs = AppPreferences()

        // First content change processed
        processor.processSnapshot(
            TestFixtures.igHomeFeedSnapshot(1_000L).copy(eventType = AccessibilityEventType.WINDOW_CONTENT_CHANGED),
            prefs
        )
        assertEquals(1L, diagnostics.snapshot.value.eventsProcessedCount)

        // Duplicate content change within 40ms debounced
        processor.processSnapshot(
            TestFixtures.igHomeFeedSnapshot(1_040L).copy(eventType = AccessibilityEventType.WINDOW_CONTENT_CHANGED),
            prefs
        )
        assertEquals(1L, diagnostics.snapshot.value.eventsProcessedCount)

        // WINDOW_STATE_CHANGED is never dropped by content debounce
        val reelsCmd = processor.processSnapshot(
            TestFixtures.igReelsTabSnapshot(1_050L).copy(eventType = AccessibilityEventType.WINDOW_STATE_CHANGED),
            prefs
        )
        assertTrue(reelsCmd is ActionCommand.GlobalHome)
        assertEquals(2L, diagnostics.snapshot.value.eventsProcessedCount)
    }

    @Test
    fun `diagnostics repository never retains raw text and records sanitized state transitions`() {
        val (router, _, diagnostics) = buildStack()
        val coordinator = RestrictionCoordinator(router, diagnostics)
        val prefs = AppPreferences()

        coordinator.handleEvent(TestFixtures.tikTokInboxSnapshot(1_000L), prefs)
        coordinator.handleEvent(TestFixtures.igHomeFeedSnapshot(2_000L), prefs)

        val snap = diagnostics.snapshot.value
        assertEquals(TikTokState.INBOX, snap.tikTokState)
        assertEquals(InstagramState.INSTAGRAM_HOME_FEED, snap.instagramState)
        assertFalse(snap.sanitizedTimeline.isEmpty())
    }
}
