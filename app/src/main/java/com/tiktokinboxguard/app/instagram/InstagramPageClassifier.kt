package com.tiktokinboxguard.app.instagram

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.AccessibilityEventType
import com.tiktokinboxguard.app.accessibility.ScrollTransitionType
import com.tiktokinboxguard.app.accessibility.UiNodeSnapshot

enum class ReelsSurfaceCategory {
    NONE,
    DEDICATED_REELS_TAB_OR_FEED,
    REELS_VIEWER_DISCOVERY,
    REELS_RECOMMENDATIONS_OR_BLEND,
    REELS_FRIENDS_SURFACE,
    DM_SHARED_REEL
}

data class InstagramClassification(
    val detectedState: InstagramState,
    val confidence: Float,
    val reelsSurfaceCategory: ReelsSurfaceCategory = ReelsSurfaceCategory.NONE,
    val isCommentOrCaptionSheetOpen: Boolean = false,
    val scrollTransitionType: ScrollTransitionType = ScrollTransitionType.NONE,
    val signalTags: Set<String> = emptySet()
)

class InstagramScrollDetectionManager {

    fun detectScrollTransition(
        snapshot: AccessibilityEventSnapshot,
        isCommentOrCaptionOpen: Boolean
    ): ScrollTransitionType {
        if (snapshot.eventType != AccessibilityEventType.VIEW_SCROLLED) {
            return ScrollTransitionType.NONE
        }
        if (isCommentOrCaptionOpen ||
            snapshot.sourceNodeViewId.containsAny(COMMENT_OR_CAPTION_IDS)
        ) {
            return ScrollTransitionType.COMMENT_OR_CAPTION_SCROLL
        }
        val absX = kotlin.math.abs(snapshot.scrollDeltaX)
        val absY = kotlin.math.abs(snapshot.scrollDeltaY)
        if (absX > absY && absX > 20) {
            return ScrollTransitionType.HORIZONTAL_SWIPE
        }
        val isVerticalReelPager = snapshot.sourceNodeViewId.containsAny(REELS_PAGER_IDS) ||
            snapshot.sourceNodeClassName.contains("ViewPager", ignoreCase = true) ||
            (snapshot.fromIndex >= 0 && snapshot.toIndex >= 0 && snapshot.fromIndex != snapshot.toIndex) ||
            absY >= 120
        return if (isVerticalReelPager) {
            ScrollTransitionType.VERTICAL_CONTENT_TRANSITION
        } else {
            ScrollTransitionType.AMBIGUOUS_SCROLL
        }
    }

    private fun String.containsAny(keys: List<String>): Boolean =
        isNotEmpty() && keys.any { this.contains(it, ignoreCase = true) }

    companion object {
        private val COMMENT_OR_CAPTION_IDS = listOf(
            "comment_list", "comment_sheet", "bottom_sheet", "caption_sheet", "clips_caption"
        )
        private val REELS_PAGER_IDS = listOf(
            "clips_viewer_view_pager", "reels_viewer_pager", "clips_pager", "view_pager"
        )
    }
}

class InstagramPageClassifier(
    private val scrollDetectionManager: InstagramScrollDetectionManager = InstagramScrollDetectionManager()
) {
    fun classify(
        snapshot: AccessibilityEventSnapshot,
        currentState: InstagramState
    ): InstagramClassification {
        if (!snapshot.rootAvailable || snapshot.nodes.isEmpty()) {
            val fallbackState = if (snapshot.eventType == AccessibilityEventType.WINDOW_STATE_CHANGED &&
                (currentState == InstagramState.INSTAGRAM_UNKNOWN || currentState == InstagramState.INSTAGRAM_EXITING)
            ) {
                InstagramState.INSTAGRAM_LAUNCHING
            } else {
                InstagramState.INSTAGRAM_UNKNOWN
            }
            return InstagramClassification(
                detectedState = fallbackState,
                confidence = 0.1f,
                signalTags = setOf("NO_ROOT_OR_NODES")
            )
        }

        val nodes = snapshot.nodes
        val tags = mutableSetOf<String>()
        val isCommentOrCaptionOpen = hasCommentOrCaptionOverlay(nodes)
        val scrollTransition = scrollDetectionManager.detectScrollTransition(snapshot, isCommentOrCaptionOpen)

        val scores = mutableMapOf<InstagramState, Float>()
        fun addScore(state: InstagramState, delta: Float, tag: String) {
            scores[state] = (scores[state] ?: 0f) + delta
            tags.add(tag)
        }

        val hasBottomNav = nodes.any {
            it.inBottomNavZone && (
                it.viewIdResourceName.containsAny(BOTTOM_NAV_IDS) ||
                    it.combinedLowerText.containsAny(HOME_TAB_LABELS) ||
                    it.combinedLowerText.containsAny(REELS_TAB_LABELS)
                )
        }

        // 1. Carousel vs Standard Photo/Video Post (MUST NOT be misclassified as Reels)
        val hasCarouselIndicator = nodes.any {
            it.viewIdResourceName.containsAny(CAROUSEL_IDS) ||
                it.combinedLowerText.containsAny(CAROUSEL_LABELS)
        }
        val hasFeedPostChrome = nodes.any {
            it.viewIdResourceName.containsAny(STANDARD_POST_IDS)
        }

        // 2. DM Conversation & DM Inbox
        val hasDmChatInput = nodes.any {
            it.isEditable && (
                it.combinedLowerText.containsAny(DM_INPUT_HINTS) ||
                    it.viewIdResourceName.containsAny(DM_INPUT_IDS) ||
                    (it.bounds != null && it.bounds.top >= 0.78f)
                )
        }
        val hasSearchEditTop = nodes.any {
            (it.isEditable || it.className.contains("EditText", ignoreCase = true)) &&
                it.inTopHeaderZone &&
                (it.combinedLowerText.containsAny(SEARCH_LABELS) || it.viewIdResourceName.containsAny(SEARCH_INPUT_IDS))
        }

        if (hasDmChatInput && !hasSearchEditTop) {
            addScore(InstagramState.INSTAGRAM_DM_CONVERSATION, 0.65f, "IG_DM_CHAT_INPUT")
        }
        if (nodes.any { it.viewIdResourceName.containsAny(DM_THREAD_IDS) }) {
            addScore(InstagramState.INSTAGRAM_DM_CONVERSATION, 0.40f, "IG_DM_THREAD_ID")
        }

        val hasDmInboxHeader = nodes.any {
            it.inTopHeaderZone && (
                it.combinedLowerText.containsAny(DM_INBOX_LABELS) ||
                    it.viewIdResourceName.containsAny(DM_INBOX_IDS)
                )
        }
        if (hasDmInboxHeader && !hasDmChatInput) {
            addScore(InstagramState.INSTAGRAM_DM_INBOX, 0.65f, "IG_DM_INBOX_HEADER")
        }
        if (nodes.any { it.viewIdResourceName.containsAny(DM_INBOX_LIST_IDS) } && !hasDmChatInput) {
            addScore(InstagramState.INSTAGRAM_DM_INBOX, 0.35f, "IG_DM_INBOX_LIST")
        }

        // 3. Story Viewer
        val hasStoryViewer = nodes.any { it.viewIdResourceName.containsAny(STORY_IDS) } ||
            (nodes.any { it.combinedLowerText.containsAny(STORY_REPLY_HINTS) } && !hasBottomNav)
        if (hasStoryViewer) {
            addScore(InstagramState.INSTAGRAM_STORY_VIEWER, 0.75f, "IG_STORY_VIEWER")
        }

        // 4. Reels Tab, Reels Friends, Reels Blends & Reels Viewer
        val reelsTabSelected = nodes.any {
            it.inBottomNavZone && it.isSelected &&
                (it.combinedLowerText.containsAny(REELS_TAB_LABELS) || it.viewIdResourceName.containsAny(REELS_TAB_IDS))
        }
        val hasReelsViewerMarkers = nodes.any {
            !it.inBottomNavZone && (
                it.viewIdResourceName.containsAny(REELS_VIEWER_IDS) ||
                    it.combinedLowerText.containsAny(REELS_VIEWER_LABELS)
                )
        }
        val hasReelsFriendsMarkers = nodes.any {
            !it.inBottomNavZone && (
                it.combinedLowerText.containsAny(REELS_FRIENDS_LABELS) ||
                    it.viewIdResourceName.containsAny(REELS_FRIENDS_IDS)
                )
        }
        val hasReelsBlendMarkers = nodes.any {
            !it.inBottomNavZone && (
                it.combinedLowerText.containsAny(REELS_BLEND_LABELS) ||
                    it.viewIdResourceName.containsAny(REELS_BLEND_IDS)
                )
        }
        val hasReelsHeader = nodes.any {
            it.inTopHeaderZone && it.combinedLowerText.containsAny(REELS_TAB_LABELS)
        }

        var detectedReelsCategory = ReelsSurfaceCategory.NONE

        if (reelsTabSelected) {
            addScore(InstagramState.INSTAGRAM_REELS_FEED, 0.80f, "IG_REELS_TAB_SELECTED")
            detectedReelsCategory = ReelsSurfaceCategory.DEDICATED_REELS_TAB_OR_FEED
        }
        if (hasReelsFriendsMarkers && (hasReelsViewerMarkers || hasReelsHeader)) {
            addScore(InstagramState.INSTAGRAM_REELS_FEED, 0.75f, "IG_REELS_FRIENDS_SURFACE")
            detectedReelsCategory = ReelsSurfaceCategory.REELS_FRIENDS_SURFACE
        }
        if (hasReelsBlendMarkers && (hasReelsViewerMarkers || hasReelsHeader)) {
            addScore(InstagramState.INSTAGRAM_REELS_FEED, 0.75f, "IG_REELS_BLEND_SURFACE")
            detectedReelsCategory = ReelsSurfaceCategory.REELS_RECOMMENDATIONS_OR_BLEND
        }
        if (hasReelsViewerMarkers && !reelsTabSelected && !hasFeedPostChrome && !hasCarouselIndicator) {
            val fromDm = currentState == InstagramState.INSTAGRAM_DM_CONVERSATION ||
                currentState == InstagramState.INSTAGRAM_DM_SHARED_REEL
            if (fromDm) {
                addScore(InstagramState.INSTAGRAM_DM_SHARED_REEL, 0.85f, "IG_DM_SHARED_REEL")
                detectedReelsCategory = ReelsSurfaceCategory.DM_SHARED_REEL
            } else {
                addScore(InstagramState.INSTAGRAM_REELS_VIEWER, 0.80f, "IG_REELS_VIEWER")
                if (detectedReelsCategory == ReelsSurfaceCategory.NONE) {
                    detectedReelsCategory = ReelsSurfaceCategory.REELS_VIEWER_DISCOVERY
                }
            }
        }

        // 5. Explore (photo/grid browsing ALLOWED)
        val exploreTabSelected = nodes.any {
            it.inBottomNavZone && it.isSelected &&
                (it.combinedLowerText.containsAny(EXPLORE_LABELS) || it.viewIdResourceName.containsAny(EXPLORE_TAB_IDS))
        }
        val hasExploreGrid = nodes.any { it.viewIdResourceName.containsAny(EXPLORE_GRID_IDS) }
        if ((exploreTabSelected || hasExploreGrid) && !hasReelsViewerMarkers && !hasSearchEditTop) {
            addScore(InstagramState.INSTAGRAM_EXPLORE, 0.70f, "IG_EXPLORE_GRID")
        }

        // 6. Search (accounts/tags/content search ALLOWED, unless opening a Reel)
        if (hasSearchEditTop && !hasReelsViewerMarkers) {
            addScore(InstagramState.INSTAGRAM_SEARCH, 0.70f, "IG_SEARCH_ACTIVE")
        }

        // 7. Profile (ALLOWED)
        val profileTabSelected = nodes.any {
            it.inBottomNavZone && it.isSelected &&
                (it.combinedLowerText.containsAny(PROFILE_LABELS) || it.viewIdResourceName.containsAny(PROFILE_TAB_IDS))
        }
        val hasProfileHeader = nodes.any { it.viewIdResourceName.containsAny(PROFILE_HEADER_IDS) }
        if ((profileTabSelected || hasProfileHeader) && !hasReelsViewerMarkers && !hasDmChatInput) {
            addScore(InstagramState.INSTAGRAM_PROFILE, 0.65f, "IG_PROFILE")
        }

        // 8. Carousel & Standard Post (ALLOWED — explicitly separated from Reels)
        if (hasCarouselIndicator && !hasReelsViewerMarkers) {
            addScore(InstagramState.INSTAGRAM_CAROUSEL, 0.65f, "IG_CAROUSEL_POST")
        } else if (hasFeedPostChrome && !hasReelsViewerMarkers && !hasBottomNav) {
            addScore(InstagramState.INSTAGRAM_STANDARD_POST, 0.60f, "IG_STANDARD_POST")
        }

        // 9. Following Feed vs Home Feed (ALLOWED)
        val hasFollowingHeader = nodes.any {
            it.inTopHeaderZone && it.combinedLowerText.containsAny(FOLLOWING_LABELS)
        }
        val homeTabSelected = nodes.any {
            it.inBottomNavZone && it.isSelected &&
                (it.combinedLowerText.containsAny(HOME_TAB_LABELS) || it.viewIdResourceName.containsAny(HOME_TAB_IDS))
        }
        if (homeTabSelected && hasFollowingHeader) {
            addScore(InstagramState.INSTAGRAM_FOLLOWING_FEED, 0.70f, "IG_FOLLOWING_FEED")
        } else if (homeTabSelected || (hasBottomNav && hasFeedPostChrome && !reelsTabSelected && !exploreTabSelected && !profileTabSelected)) {
            addScore(InstagramState.INSTAGRAM_HOME_FEED, 0.65f, "IG_HOME_FEED")
        }

        val best = scores.maxByOrNull { it.value }
        val resolvedState: InstagramState
        val confidence: Float

        if (best == null || best.value < 0.35f) {
            resolvedState = if (snapshot.eventType == AccessibilityEventType.WINDOW_STATE_CHANGED &&
                (currentState == InstagramState.INSTAGRAM_UNKNOWN || currentState == InstagramState.INSTAGRAM_EXITING)
            ) {
                InstagramState.INSTAGRAM_LAUNCHING
            } else {
                InstagramState.INSTAGRAM_UNKNOWN
            }
            confidence = best?.value ?: 0.15f
        } else {
            resolvedState = best.key
            confidence = best.value.coerceIn(0f, 1f)
        }

        return InstagramClassification(
            detectedState = resolvedState,
            confidence = confidence,
            reelsSurfaceCategory = if (resolvedState == InstagramState.INSTAGRAM_REELS_FEED ||
                resolvedState == InstagramState.INSTAGRAM_REELS_VIEWER ||
                resolvedState == InstagramState.INSTAGRAM_DM_SHARED_REEL
            ) {
                detectedReelsCategory
            } else {
                ReelsSurfaceCategory.NONE
            },
            isCommentOrCaptionSheetOpen = isCommentOrCaptionOpen,
            scrollTransitionType = scrollTransition,
            signalTags = tags
        )
    }

    private fun hasCommentOrCaptionOverlay(nodes: List<UiNodeSnapshot>): Boolean {
        return nodes.any { node ->
            node.viewIdResourceName.containsAny(COMMENT_OVERLAY_IDS) ||
                (node.combinedLowerText.containsAny(COMMENT_HEADER_LABELS) &&
                    nodes.any { it.isEditable && (it.bounds?.top ?: 0f) > 0.70f })
        }
    }

    private fun String.containsAny(keywords: List<String>): Boolean =
        isNotEmpty() && keywords.any { this.contains(it, ignoreCase = true) }

    companion object {
        private val HOME_TAB_LABELS = listOf("home", "beranda")
        private val FOLLOWING_LABELS = listOf("following", "mengikuti")
        private val REELS_TAB_LABELS = listOf("reels", "reel")
        private val REELS_VIEWER_LABELS = listOf("remix", "use audio", "gunakan audio", "original audio", "audio asli", "reels")
        private val REELS_FRIENDS_LABELS = listOf("friends", "teman")
        private val REELS_BLEND_LABELS = listOf("blend", "blends")
        private val EXPLORE_LABELS = listOf("explore", "search and explore", "jelajahi")
        private val SEARCH_LABELS = listOf("search", "cari", "telusuri")
        private val PROFILE_LABELS = listOf("profile", "profil")
        private val DM_INBOX_LABELS = listOf("messages", "pesan", "chats", "obrolan", "notes", "catatan")
        private val DM_INPUT_HINTS = listOf("message...", "kirim pesan", "pesan...")
        private val STORY_REPLY_HINTS = listOf("send message", "kirim pesan", "reply to")
        private val CAROUSEL_LABELS = listOf("slide", "photo", "carousel", "1/", "2/")
        private val COMMENT_HEADER_LABELS = listOf("comments", "komentar", "add a comment", "tambahkan komentar")

        private val BOTTOM_NAV_IDS = listOf("tab_bar", "feed_tab", "clips_tab", "profile_tab", "search_tab")
        private val HOME_TAB_IDS = listOf("feed_tab", "tab_home")
        private val REELS_TAB_IDS = listOf("clips_tab", "reels_tab")
        private val EXPLORE_TAB_IDS = listOf("search_tab", "explore_tab")
        private val PROFILE_TAB_IDS = listOf("profile_tab")
        private val SEARCH_INPUT_IDS = listOf("action_bar_search_edit_text", "search_edit_text")
        private val EXPLORE_GRID_IDS = listOf("explore_grid", "discovery_grid", "grid_card")
        private val PROFILE_HEADER_IDS = listOf("profile_header", "row_profile_header")
        private val DM_INBOX_IDS = listOf("direct_inbox", "inbox_title")
        private val DM_INBOX_LIST_IDS = listOf("inbox_recycler", "direct_inbox_recycler", "notes_tray")
        private val DM_INPUT_IDS = listOf("row_thread_composer_edittext", "direct_composer")
        private val DM_THREAD_IDS = listOf("message_list", "thread_fragment", "direct_thread")
        private val STORY_IDS = listOf("reel_viewer", "story_progress_bar", "stories_viewer")
        private val REELS_VIEWER_IDS = listOf("clips_viewer", "clips_video_container", "clips_media", "reels_viewer")
        private val REELS_FRIENDS_IDS = listOf("clips_friends", "friends_reels")
        private val REELS_BLEND_IDS = listOf("clips_blend", "reels_blend")
        private val STANDARD_POST_IDS = listOf("row_feed_photo_profile", "row_feed_media", "media_group")
        private val CAROUSEL_IDS = listOf("carousel_media_group", "carousel_page_indicator", "carousel_viewpager")
        private val COMMENT_OVERLAY_IDS = listOf("comment_composer", "comment_list", "clips_caption_sheet")
    }
}
