package com.tiktokinboxguard.app

import com.tiktokinboxguard.app.accessibility.AccessibilityEventType
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.accessibility.UiNodeSnapshot
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.OperationOutcome
import com.tiktokinboxguard.app.data.TikTokPreferences
import com.tiktokinboxguard.app.domain.SessionStateManager
import com.tiktokinboxguard.app.tiktok.TikTokPolicyEngine
import com.tiktokinboxguard.app.tiktok.TikTokState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TikTokPolicyEngineTest {

    private fun createEngine(clock: () -> Long = { 10_000L }): Pair<TikTokPolicyEngine, SessionStateManager> {
        val sessionManager = SessionStateManager(clock)
        return TikTokPolicyEngine(sessionManager) to sessionManager
    }

    @Test
    fun `launch on For You with verified Inbox tab clicks Inbox then verifies Inbox`() {
        val (engine, _) = createEngine()
        val prefs = TikTokPreferences()

        val launchResult = engine.processEvent(
            snapshot = TestFixtures.tikTokForYouSnapshot(timestampMs = 1_000L),
            preferences = prefs,
            isNewSession = true
        )
        assertTrue(launchResult.action is ActionCommand.ClickNode)
        assertEquals(2, (launchResult.action as ActionCommand.ClickNode).nodeId)
        assertEquals(OperationOutcome.PENDING, launchResult.redirectOutcome)

        val inboxResult = engine.processEvent(
            snapshot = TestFixtures.tikTokInboxSnapshot(timestampMs = 1_600L),
            preferences = prefs,
            isNewSession = false
        )
        assertEquals(TikTokState.INBOX, inboxResult.currentState)
        assertEquals(ActionCommand.None, inboxResult.action)
        assertEquals(OperationOutcome.SUCCESS, inboxResult.redirectOutcome)
    }

    @Test
    fun `indonesian For You and Kotak Masuk labels classify and redirect accurately`() {
        val (engine, _) = createEngine()
        val prefs = TikTokPreferences()

        val fypId = engine.processEvent(
            snapshot = TestFixtures.tikTokForYouSnapshot(timestampMs = 1_000L, indonesian = true),
            preferences = prefs,
            isNewSession = true
        )
        assertTrue(fypId.action is ActionCommand.ClickNode)

        val inboxId = engine.processEvent(
            snapshot = TestFixtures.tikTokInboxSnapshot(timestampMs = 1_700L, indonesian = true),
            preferences = prefs,
            isNewSession = false
        )
        assertEquals(TikTokState.INBOX, inboxId.currentState)
        assertEquals(OperationOutcome.SUCCESS, inboxId.redirectOutcome)
    }

    @Test
    fun `unverified Inbox node does not click arbitrary controls and soft exits restricted feeds`() {
        val (engine, _) = createEngine()
        val prefs = TikTokPreferences()

        // No clickable bottom nav Inbox node present (only non-clickable For You)
        val noInboxNodes = listOf(
            UiNodeSnapshot(nodeId = 1, label = "For You", isSelected = true, bounds = com.tiktokinboxguard.app.accessibility.NormalizedBounds(0.2f, 0.04f, 0.8f, 0.12f)),
            UiNodeSnapshot(nodeId = 2, viewIdResourceName = "com.zhiliaoapp.musically:id/vertical_pager", isScrollable = true)
        )
        val result = engine.processEvent(
            snapshot = TestFixtures.tikTokSnapshot(nodes = noInboxNodes, timestampMs = 1_000L),
            preferences = prefs,
            isNewSession = true
        )
        assertTrue(result.action is ActionCommand.GlobalHome)
        assertEquals(OperationOutcome.UNVERIFIED, result.redirectOutcome)
        assertEquals(ErrorCategory.INBOX_TARGET_NOT_FOUND, result.errorCategory)
    }

    @Test
    fun `Following, Explore, and Search trigger soft exit after session verified on Inbox`() {
        val (engine, _) = createEngine()
        val prefs = TikTokPreferences()

        engine.processEvent(TestFixtures.tikTokInboxSnapshot(timestampMs = 1_000L), prefs, isNewSession = true)

        val following = engine.processEvent(TestFixtures.tikTokFollowingSnapshot(timestampMs = 2_000L), prefs, isNewSession = false)
        assertTrue(following.action is ActionCommand.GlobalHome)
        assertEquals(TikTokState.EXITING, following.currentState)

        engine.processEvent(TestFixtures.tikTokInboxSnapshot(timestampMs = 3_500L), prefs, isNewSession = true)
        val explore = engine.processEvent(TestFixtures.tikTokExploreSnapshot(timestampMs = 4_500L), prefs, isNewSession = false)
        assertTrue(explore.action is ActionCommand.GlobalHome)

        engine.processEvent(TestFixtures.tikTokInboxSnapshot(timestampMs = 6_000L), prefs, isNewSession = true)
        val search = engine.processEvent(TestFixtures.tikTokSearchSnapshot(timestampMs = 7_000L), prefs, isNewSession = false)
        assertTrue(search.action is ActionCommand.GlobalHome)
    }

    @Test
    fun `DM shared post allows one post, permits comment scrolling, blocks next post and issues fresh token on return`() {
        val (engine, sessionManager) = createEngine()
        val prefs = TikTokPreferences()

        // Inbox -> DM Conversation
        engine.processEvent(TestFixtures.tikTokInboxSnapshot(timestampMs = 1_000L), prefs, isNewSession = true)
        val dm = engine.processEvent(TestFixtures.tikTokDmConversationSnapshot(timestampMs = 1_500L), prefs, isNewSession = false)
        assertEquals(TikTokState.DM_CONVERSATION, dm.currentState)
        assertFalse(dm.dmTokenActive)

        // Open Shared Post A
        val postA = engine.processEvent(
            TestFixtures.tikTokStandalonePostSnapshot(timestampMs = 2_000L, contentFingerprint = "post_A"),
            prefs,
            isNewSession = false
        )
        assertEquals(TikTokState.DM_SHARED_POST, postA.currentState)
        assertEquals(ActionCommand.None, postA.action)
        assertTrue(postA.dmTokenActive)
        val tokenAId = sessionManager.currentTikTokToken()?.tokenId

        // Comment scrolling inside Post A must NOT invalidate token
        val commentScroll = engine.processEvent(
            TestFixtures.tikTokStandalonePostSnapshot(
                timestampMs = 2_400L,
                contentFingerprint = "post_A",
                eventType = AccessibilityEventType.VIEW_SCROLLED,
                scrollDeltaY = 200,
                commentSheetOpen = true
            ),
            prefs,
            isNewSession = false
        )
        assertEquals(ActionCommand.None, commentScroll.action)
        assertTrue(commentScroll.dmTokenActive)

        // Attempt vertical swipe to Post B -> blocks & triggers GlobalBack recovery
        val swipeToB = engine.processEvent(
            TestFixtures.tikTokStandalonePostSnapshot(
                timestampMs = 3_000L,
                contentFingerprint = "post_B",
                eventType = AccessibilityEventType.VIEW_SCROLLED,
                scrollDeltaY = 450,
                commentSheetOpen = false
            ),
            prefs,
            isNewSession = false
        )
        assertTrue(swipeToB.action is ActionCommand.GlobalBack)
        assertEquals(TikTokState.RECOVERING, swipeToB.currentState)
        assertFalse(swipeToB.dmTokenActive)

        // Verify recovery back to DM Conversation
        val recoveredDm = engine.processEvent(
            TestFixtures.tikTokDmConversationSnapshot(timestampMs = 3_600L),
            prefs,
            isNewSession = false
        )
        assertEquals(TikTokState.DM_CONVERSATION, recoveredDm.currentState)
        assertEquals(OperationOutcome.SUCCESS, recoveredDm.recoveryOutcome)

        // Open another shared Post C -> receives brand new independent token
        val postC = engine.processEvent(
            TestFixtures.tikTokStandalonePostSnapshot(timestampMs = 4_200L, contentFingerprint = "post_C"),
            prefs,
            isNewSession = false
        )
        assertTrue(postC.dmTokenActive)
        assertTrue(sessionManager.currentTikTokToken()?.tokenId != tokenAId)
    }

    @Test
    fun `friends Stories are allowed and navigating to linked original post recovers via GlobalBack`() {
        val (engine, _) = createEngine()
        val prefs = TikTokPreferences()

        engine.processEvent(TestFixtures.tikTokInboxSnapshot(timestampMs = 1_000L), prefs, isNewSession = true)
        val story = engine.processEvent(TestFixtures.tikTokStorySnapshot(timestampMs = 1_500L), prefs, isNewSession = false)
        assertEquals(TikTokState.STORY_VIEWER, story.currentState)
        assertEquals(ActionCommand.None, story.action)

        // User taps Original Post from Story -> recovers back to Story
        val originalPost = engine.processEvent(
            TestFixtures.tikTokStandalonePostSnapshot(timestampMs = 2_000L, contentFingerprint = "origin_post"),
            prefs,
            isNewSession = false
        )
        assertEquals(TikTokState.RECOVERING, originalPost.currentState)
        assertTrue(originalPost.action is ActionCommand.GlobalBack)

        val backInStory = engine.processEvent(TestFixtures.tikTokStorySnapshot(timestampMs = 2_600L), prefs, isNewSession = false)
        assertEquals(TikTokState.STORY_VIEWER, backInStory.currentState)
        assertEquals(OperationOutcome.SUCCESS, backInStory.recoveryOutcome)
    }
}
