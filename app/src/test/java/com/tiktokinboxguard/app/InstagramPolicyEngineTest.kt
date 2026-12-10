package com.tiktokinboxguard.app

import com.tiktokinboxguard.app.accessibility.AccessibilityEventType
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.accessibility.UiNodeSnapshot
import com.tiktokinboxguard.app.data.InstagramPreferences
import com.tiktokinboxguard.app.data.OperationOutcome
import com.tiktokinboxguard.app.domain.SessionStateManager
import com.tiktokinboxguard.app.instagram.InstagramPolicyEngine
import com.tiktokinboxguard.app.instagram.InstagramState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramPolicyEngineTest {

    private fun createEngine(): Pair<InstagramPolicyEngine, SessionStateManager> {
        val sessionManager = SessionStateManager { 10_000L }
        return InstagramPolicyEngine(sessionManager) to sessionManager
    }

    @Test
    fun `normal Instagram surfaces remain completely usable when Reels blocking is active`() {
        val (engine, _) = createEngine()
        val prefs = InstagramPreferences()

        val allowedScreens = listOf(
            TestFixtures.igHomeFeedSnapshot(1_000L) to InstagramState.INSTAGRAM_HOME_FEED,
            TestFixtures.igFollowingFeedSnapshot(1_500L) to InstagramState.INSTAGRAM_FOLLOWING_FEED,
            TestFixtures.igStoryViewerSnapshot(2_000L) to InstagramState.INSTAGRAM_STORY_VIEWER,
            TestFixtures.igExplorePhotoGridSnapshot(2_500L) to InstagramState.INSTAGRAM_EXPLORE,
            TestFixtures.igSearchAccountsSnapshot(3_000L) to InstagramState.INSTAGRAM_SEARCH,
            TestFixtures.igProfileSnapshot(3_500L) to InstagramState.INSTAGRAM_PROFILE,
            TestFixtures.igCarouselPostSnapshot(4_000L) to InstagramState.INSTAGRAM_CAROUSEL,
            TestFixtures.igStandardVideoPostSnapshot(4_500L) to InstagramState.INSTAGRAM_STANDARD_POST,
            TestFixtures.igDmInboxSnapshot(5_000L) to InstagramState.INSTAGRAM_DM_INBOX,
            TestFixtures.igDmConversationSnapshot(5_500L) to InstagramState.INSTAGRAM_DM_CONVERSATION
        )

        allowedScreens.forEachIndexed { index, (snapshot, expectedState) ->
            val res = engine.processEvent(snapshot, prefs, isNewSession = index == 0)
            assertEquals("Expected $expectedState", expectedState, res.currentState)
            assertEquals("Expected ActionCommand.None for $expectedState", ActionCommand.None, res.action)
        }
    }

    @Test
    fun `Reels tab, Explore Reel, Search Reel, Reels Friends, and Reels Blend are blocked via soft exit`() {
        val (engine, _) = createEngine()
        val prefs = InstagramPreferences()

        // Reels tab
        val reelsTab = engine.processEvent(TestFixtures.igReelsTabSnapshot(1_000L), prefs, isNewSession = true)
        assertTrue(reelsTab.action is ActionCommand.GlobalHome)
        assertEquals(InstagramState.INSTAGRAM_EXITING, reelsTab.currentState)

        // Explore -> Reel viewer
        engine.processEvent(TestFixtures.igExplorePhotoGridSnapshot(2_500L), prefs, isNewSession = true)
        val exploreReel = engine.processEvent(TestFixtures.igReelsViewerSnapshot(3_000L), prefs, isNewSession = false)
        assertTrue(exploreReel.action is ActionCommand.GlobalHome)

        // Search -> Reel viewer
        engine.processEvent(TestFixtures.igSearchAccountsSnapshot(4_500L), prefs, isNewSession = true)
        val searchReel = engine.processEvent(TestFixtures.igReelsViewerSnapshot(5_000L), prefs, isNewSession = false)
        assertTrue(searchReel.action is ActionCommand.GlobalHome)

        // Reels Friends surface
        engine.processEvent(TestFixtures.igHomeFeedSnapshot(6_500L), prefs, isNewSession = true)
        val friendsReel = engine.processEvent(
            TestFixtures.igReelsViewerSnapshot(7_000L, friendsSurface = true),
            prefs,
            isNewSession = false
        )
        assertTrue(friendsReel.action is ActionCommand.GlobalHome)

        // Reels Blend surface
        engine.processEvent(TestFixtures.igHomeFeedSnapshot(8_500L), prefs, isNewSession = true)
        val blendReel = engine.processEvent(
            TestFixtures.igReelsViewerSnapshot(9_000L, blendSurface = true),
            prefs,
            isNewSession = false
        )
        assertTrue(blendReel.action is ActionCommand.GlobalHome)
    }

    @Test
    fun `strict one-Reel-only DM exception allows Reel A, blocks swipe to Reel B, recovers to DM, issues new token for Reel C`() {
        val (engine, sessionManager) = createEngine()
        val prefs = InstagramPreferences()

        engine.processEvent(TestFixtures.igDmInboxSnapshot(1_000L), prefs, isNewSession = true)
        val dm = engine.processEvent(TestFixtures.igDmConversationSnapshot(1_500L), prefs, isNewSession = false)
        assertEquals(InstagramState.INSTAGRAM_DM_CONVERSATION, dm.currentState)

        // Open Shared Reel A
        val reelA = engine.processEvent(
            TestFixtures.igReelsViewerSnapshot(timestampMs = 2_000L, contentFingerprint = "reel_A"),
            prefs,
            isNewSession = false
        )
        assertEquals(InstagramState.INSTAGRAM_DM_SHARED_REEL, reelA.currentState)
        assertEquals(ActionCommand.None, reelA.action)
        assertTrue(reelA.dmTokenActive)
        val tokenAId = sessionManager.currentInstagramToken()?.tokenId

        // Comment sheet scroll inside Reel A is allowed
        val commentScroll = engine.processEvent(
            TestFixtures.igReelsViewerSnapshot(
                timestampMs = 2_300L,
                contentFingerprint = "reel_A",
                eventType = AccessibilityEventType.VIEW_SCROLLED,
                scrollDeltaY = 240,
                commentSheetOpen = true
            ),
            prefs,
            isNewSession = false
        )
        assertEquals(ActionCommand.None, commentScroll.action)
        assertTrue(commentScroll.dmTokenActive)

        // Swipe vertically to Reel B -> token invalidated, GlobalBack recovery
        val swipeToB = engine.processEvent(
            TestFixtures.igReelsViewerSnapshot(
                timestampMs = 2_900L,
                contentFingerprint = "reel_B",
                eventType = AccessibilityEventType.VIEW_SCROLLED,
                scrollDeltaY = 500,
                commentSheetOpen = false
            ),
            prefs,
            isNewSession = false
        )
        assertTrue(swipeToB.action is ActionCommand.GlobalBack)
        assertEquals(InstagramState.INSTAGRAM_RECOVERING, swipeToB.currentState)
        assertFalse(swipeToB.dmTokenActive)

        // Back in DM Conversation
        val recoveredDm = engine.processEvent(TestFixtures.igDmConversationSnapshot(3_500L), prefs, isNewSession = false)
        assertEquals(InstagramState.INSTAGRAM_DM_CONVERSATION, recoveredDm.currentState)
        assertEquals(OperationOutcome.SUCCESS, recoveredDm.recoveryOutcome)

        // Open Shared Reel C -> gets separate fresh token
        val reelC = engine.processEvent(
            TestFixtures.igReelsViewerSnapshot(timestampMs = 4_000L, contentFingerprint = "reel_C"),
            prefs,
            isNewSession = false
        )
        assertTrue(reelC.dmTokenActive)
        assertTrue(sessionManager.currentInstagramToken()?.tokenId != tokenAId)

        // Navigating to Reels tab afterward is still blocked
        val reelsTab = engine.processEvent(TestFixtures.igReelsTabSnapshot(4_800L), prefs, isNewSession = false)
        assertTrue(reelsTab.action is ActionCommand.GlobalHome)
        assertFalse(reelsTab.dmTokenActive)
    }

    @Test
    fun `uncertain unknown Instagram screen fails safe without blocking`() {
        val (engine, _) = createEngine()
        val prefs = InstagramPreferences()

        val unknown = engine.processEvent(
            TestFixtures.igSnapshot(
                nodes = listOf(UiNodeSnapshot(nodeId = 1, label = "Loading...")),
                timestampMs = 1_000L
            ),
            prefs,
            isNewSession = true
        )
        assertEquals(InstagramState.INSTAGRAM_UNKNOWN, unknown.currentState)
        assertEquals(ActionCommand.None, unknown.action)
    }
}
