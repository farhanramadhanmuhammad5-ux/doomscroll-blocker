package com.tiktokinboxguard.app.tiktok

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.AccessibilityEventType
import com.tiktokinboxguard.app.accessibility.ScrollTransitionType
import com.tiktokinboxguard.app.accessibility.UiNodeSnapshot

data class TikTokClassification(
    val detectedState: TikTokState,
    val confidence: Float,
    val verifiedInboxNodeId: Int? = null,
    val isCommentOrCaptionSheetOpen: Boolean = false,
    val isPostViewerSurface: Boolean = false,
    val hasOriginalPostLinkCue: Boolean = false,
    val scrollTransitionType: ScrollTransitionType = ScrollTransitionType.NONE,
    val signalTags: Set<String> = emptySet()
)

class TikTokPageClassifier {

    fun classify(
        snapshot: AccessibilityEventSnapshot,
        currentState: TikTokState
    ): TikTokClassification {
        if (!snapshot.rootAvailable || snapshot.nodes.isEmpty()) {
            return TikTokClassification(
                detectedState = if (snapshot.eventType == AccessibilityEventType.WINDOW_STATE_CHANGED &&
                    currentState == TikTokState.UNKNOWN
                ) {
                    TikTokState.TIKTOK_LAUNCHING
                } else {
                    TikTokState.UNKNOWN
                },
                confidence = 0.1f,
                signalTags = setOf("NO_ROOT_OR_NODES")
            )
        }

        val nodes = snapshot.nodes
        val signalTags = mutableSetOf<String>()

        val verifiedInboxNode = findVerifiedInboxNavNode(nodes)
        val isCommentSheetOpen = hasCommentOrCaptionOverlay(nodes)
        val scrollType = classifyScroll(snapshot, isCommentSheetOpen)

        val scores = mutableMapOf<TikTokState, Float>()
        fun addScore(state: TikTokState, delta: Float, tag: String) {
            scores[state] = (scores[state] ?: 0f) + delta
            signalTags.add(tag)
        }

        val hasBottomNav = nodes.any {
            it.inBottomNavZone && (
                it.combinedLowerText.containsAny(INBOX_LABELS) ||
                    it.combinedLowerText.containsAny(HOME_TAB_LABELS) ||
                    it.combinedLowerText.containsAny(PROFILE_TAB_LABELS) ||
                    it.viewIdResourceName.containsAny(BOTTOM_TAB_ID_HINTS)
                )
        }
        val hasEditableChatInput = nodes.any {
            it.isEditable && (
                it.combinedLowerText.containsAny(DM_INPUT_HINTS) ||
                    it.viewIdResourceName.containsAny(DM_INPUT_IDS) ||
                    (it.bounds != null && it.bounds.top >= 0.72f)
                )
        }
        val hasEditableSearchInput = nodes.any {
            (it.isEditable || it.className.contains("EditText", ignoreCase = true)) &&
                it.inTopHeaderZone &&
                (it.combinedLowerText.containsAny(SEARCH_LABELS) || it.viewIdResourceName.containsAny(SEARCH_IDS))
        }

        // 1. DM Conversation signals
        if (hasEditableChatInput && !hasEditableSearchInput) {
            addScore(TikTokState.DM_CONVERSATION, 0.55f, "DM_EDITABLE_INPUT")
        }
        if (nodes.any { it.viewIdResourceName.containsAny(DM_CHAT_IDS) }) {
            addScore(TikTokState.DM_CONVERSATION, 0.40f, "DM_CHAT_VIEW_ID")
        }
        if (nodes.any { it.combinedLowerText.containsAny(DM_ACTION_HINTS) } && !hasBottomNav) {
            addScore(TikTokState.DM_CONVERSATION, 0.25f, "DM_ACTION_HINTS")
        }

        // 2. Story Viewer signals (only when bottom nav is NOT visible)
        val hasStoryProgress = nodes.any { it.viewIdResourceName.containsAny(STORY_PROGRESS_IDS) }
        val hasStoryLabel = nodes.any {
            it.combinedLowerText.containsAny(STORY_LABELS) ||
                it.viewIdResourceName.containsAny(STORY_CONTAINER_IDS)
        }
        val hasOriginalPostLink = nodes.any {
            it.combinedLowerText.containsAny(ORIGINAL_POST_LINK_LABELS) ||
                it.viewIdResourceName.containsAny(ORIGINAL_POST_LINK_IDS)
        }
        if (hasStoryProgress && !hasBottomNav) {
            addScore(TikTokState.STORY_VIEWER, 0.55f, "STORY_PROGRESS_BAR")
        }
        if (hasStoryLabel && !hasBottomNav) {
            addScore(TikTokState.STORY_VIEWER, 0.35f, "STORY_LABELS")
        }

        // 3. Search signals
        if (hasEditableSearchInput) {
            addScore(TikTokState.SEARCH, 0.60f, "SEARCH_TOP_EDIT_TEXT")
        }
        if (nodes.any {
                it.viewIdResourceName.containsAny(SEARCH_RESULT_IDS) ||
                    (it.inTopHeaderZone && it.combinedLowerText.containsAny(SEARCH_PAGE_HINTS))
            }
        ) {
            addScore(TikTokState.SEARCH, 0.35f, "SEARCH_RESULTS_OR_HEADER")
        }

        // 4. Inbox signals
        val inboxTabSelected = verifiedInboxNode?.effectivelySelected == true ||
            nodes.any {
                it.inBottomNavZone &&
                    it.effectivelySelected &&
                    (it.combinedLowerText.containsAny(INBOX_LABELS) || it.viewIdResourceName.containsAny(INBOX_TAB_IDS))
            }
        if (inboxTabSelected) {
            addScore(TikTokState.INBOX, 0.70f, "INBOX_TAB_SELECTED")
        }
        val hasInboxHeader = nodes.any {
            it.inTopHeaderZone && it.combinedLowerText.containsAny(INBOX_HEADER_LABELS)
        }
        if (hasInboxHeader && hasBottomNav) {
            addScore(TikTokState.INBOX, 0.50f, "INBOX_TOP_HEADER")
        }
        if (nodes.any { it.viewIdResourceName.containsAny(INBOX_CONTAINER_IDS) }) {
            addScore(TikTokState.INBOX, 0.45f, "INBOX_CONTAINER_ID")
        }

        // 5. Explore / Discover signals (distinct from profile & inbox)
        val hasExploreSelected = nodes.any {
            (it.effectivelySelected || it.inTopHeaderZone || it.inBottomNavZone) &&
                (it.combinedLowerText.containsAny(EXPLORE_LABELS) || it.viewIdResourceName.containsAny(EXPLORE_IDS))
        }
        val hasExploreGrid = nodes.any { it.viewIdResourceName.containsAny(EXPLORE_GRID_IDS) }
        if (hasExploreSelected && !hasInboxHeader && !hasEditableChatInput && !inboxTabSelected) {
            addScore(TikTokState.EXPLORE, 0.55f, "EXPLORE_TAB_OR_HEADER")
        }
        if (hasExploreGrid) {
            addScore(TikTokState.EXPLORE, 0.35f, "EXPLORE_GRID")
        }

        // 6. Following vs For You signals (works even with obfuscated resource IDs)
        val followingSelected = nodes.any {
            it.inTopHeaderZone && it.effectivelySelected && it.combinedLowerText.containsAny(FOLLOWING_LABELS)
        }
        val forYouSelected = nodes.any {
            it.inTopHeaderZone && it.effectivelySelected && it.combinedLowerText.containsAny(FOR_YOU_LABELS)
        }
        val hasFullScreenPager = nodes.any {
            it.isScrollable && (
                it.className.contains("ViewPager", ignoreCase = true) ||
                    (it.bounds != null && it.bounds.height >= 0.65f && it.bounds.width >= 0.75f)
                )
        }
        val hasVideoActionControls = nodes.any {
            it.viewIdResourceName.containsAny(VIDEO_ACTION_IDS) ||
                (!it.inBottomNavZone && !it.inTopHeaderZone && it.combinedLowerText.containsAny(VIDEO_ACTION_LABELS))
        }
        val hasFeedPager = nodes.any { it.viewIdResourceName.containsAny(VIDEO_PAGER_IDS) } ||
            hasFullScreenPager ||
            hasVideoActionControls

        val hasTopFeedTabs = nodes.any {
            it.inTopHeaderZone && it.combinedLowerText.containsAny(FOR_YOU_LABELS)
        } && nodes.any {
            it.inTopHeaderZone && it.combinedLowerText.containsAny(FOLLOWING_LABELS)
        }

        if (followingSelected) {
            addScore(TikTokState.FOLLOWING, 0.75f, "FOLLOWING_TAB_SELECTED")
        }
        if (forYouSelected) {
            addScore(TikTokState.FOR_YOU, 0.75f, "FOR_YOU_TAB_SELECTED")
        }
        if (hasFeedPager && hasTopFeedTabs && !followingSelected && !forYouSelected && !inboxTabSelected && !hasInboxHeader) {
            addScore(TikTokState.FOR_YOU, 0.50f, "FEED_PAGER_WITH_TOP_TABS")
        }
        if (hasFeedPager && hasBottomNav && !inboxTabSelected && !hasInboxHeader && !hasExploreSelected && !followingSelected) {
            addScore(TikTokState.FOR_YOU, 0.35f, "FEED_PAGER_WITH_BOTTOM_NAV")
        }

        // 7. Standalone single post viewer (from DM or Story original post)
        val isStandalonePostViewer = hasFeedPager && !hasBottomNav && !hasEditableChatInput && !hasStoryProgress
        if (isStandalonePostViewer) {
            if (currentState == TikTokState.DM_CONVERSATION || currentState == TikTokState.DM_SHARED_POST) {
                addScore(TikTokState.DM_SHARED_POST, 0.80f, "STANDALONE_POST_FROM_DM")
            } else if (currentState == TikTokState.STORY_VIEWER || currentState == TikTokState.ORIGINAL_POST) {
                addScore(TikTokState.ORIGINAL_POST, 0.80f, "STANDALONE_POST_FROM_STORY")
            }
        }

        // Launching state when window just appeared and nothing conclusive yet
        val bestEntry = scores.maxByOrNull { it.value }
        val resolvedState: TikTokState
        val confidence: Float

        if (bestEntry == null || bestEntry.value < 0.35f) {
            resolvedState = if (snapshot.eventType == AccessibilityEventType.WINDOW_STATE_CHANGED &&
                (currentState == TikTokState.UNKNOWN || currentState == TikTokState.EXITING)
            ) {
                TikTokState.TIKTOK_LAUNCHING
            } else {
                TikTokState.UNKNOWN
            }
            confidence = bestEntry?.value ?: 0.15f
        } else {
            resolvedState = bestEntry.key
            confidence = bestEntry.value.coerceIn(0f, 1f)
        }

        return TikTokClassification(
            detectedState = resolvedState,
            confidence = confidence,
            verifiedInboxNodeId = verifiedInboxNode?.effectiveClickableId,
            isCommentOrCaptionSheetOpen = isCommentSheetOpen,
            isPostViewerSurface = hasFeedPager || isStandalonePostViewer,
            hasOriginalPostLinkCue = hasOriginalPostLink,
            scrollTransitionType = scrollType,
            signalTags = signalTags
        )
    }

    private fun findVerifiedInboxNavNode(nodes: List<UiNodeSnapshot>): UiNodeSnapshot? {
        return nodes.firstOrNull { node ->
            node.effectiveClickableId != null &&
                node.inBottomNavZone &&
                (
                    node.combinedLowerText.containsAny(INBOX_LABELS) ||
                        node.viewIdResourceName.containsAny(INBOX_TAB_IDS)
                    )
        }
    }

    private fun hasCommentOrCaptionOverlay(nodes: List<UiNodeSnapshot>): Boolean {
        return nodes.any { node ->
            node.viewIdResourceName.containsAny(COMMENT_OVERLAY_IDS) ||
                (node.combinedLowerText.containsAny(COMMENT_HEADER_LABELS) &&
                    nodes.any { it.isEditable && (it.bounds?.top ?: 0f) > 0.7f })
        }
    }

    private fun classifyScroll(
        snapshot: AccessibilityEventSnapshot,
        isCommentSheetOpen: Boolean
    ): ScrollTransitionType {
        if (snapshot.eventType != AccessibilityEventType.VIEW_SCROLLED) {
            return ScrollTransitionType.NONE
        }
        if (isCommentSheetOpen || snapshot.sourceNodeViewId.containsAny(COMMENT_OVERLAY_IDS)) {
            return ScrollTransitionType.COMMENT_OR_CAPTION_SCROLL
        }
        if (kotlin.math.abs(snapshot.scrollDeltaX) > kotlin.math.abs(snapshot.scrollDeltaY) &&
            kotlin.math.abs(snapshot.scrollDeltaX) > 20
        ) {
            return ScrollTransitionType.HORIZONTAL_SWIPE
        }
        val isVerticalPagerScroll = snapshot.sourceNodeViewId.containsAny(VIDEO_PAGER_IDS) ||
            snapshot.sourceNodeClassName.contains("ViewPager", ignoreCase = true) ||
            (snapshot.fromIndex >= 0 && snapshot.toIndex >= 0 && snapshot.fromIndex != snapshot.toIndex) ||
            kotlin.math.abs(snapshot.scrollDeltaY) >= 120
        return if (isVerticalPagerScroll) {
            ScrollTransitionType.VERTICAL_CONTENT_TRANSITION
        } else {
            ScrollTransitionType.AMBIGUOUS_SCROLL
        }
    }

    private fun String.containsAny(keywords: List<String>): Boolean {
        if (isEmpty()) return false
        return keywords.any { this.contains(it, ignoreCase = true) }
    }

    companion object {
        private val INBOX_LABELS = listOf("inbox", "kotak masuk")
        private val INBOX_HEADER_LABELS = listOf("inbox", "kotak masuk", "activity", "aktivitas", "messages", "pesan")
        private val HOME_TAB_LABELS = listOf("home", "beranda")
        private val PROFILE_TAB_LABELS = listOf("profile", "profil")
        private val FOR_YOU_LABELS = listOf("for you", "untuk anda")
        private val FOLLOWING_LABELS = listOf("following", "mengikuti")
        private val EXPLORE_LABELS = listOf("explore", "jelajahi", "discover", "temukan")
        private val SEARCH_LABELS = listOf("search", "cari", "telusuri")
        private val SEARCH_PAGE_HINTS = listOf("recent searches", "pencarian terbaru", "you may like", "mungkin anda suka")
        private val DM_INPUT_HINTS = listOf("send a message", "message...", "kirim pesan", "tulis pesan")
        private val DM_ACTION_HINTS = listOf("shared a video", "mengirim video", "shared post", "membagikan postingan")
        private val STORY_LABELS = listOf("your story", "cerita anda", "add to story", "reply to", "balas cerita")
        private val ORIGINAL_POST_LINK_LABELS = listOf("original post", "postingan asli", "watch full video", "tonton video lengkap", "view original")
        private val COMMENT_HEADER_LABELS = listOf("comments", "komentar", "add comment", "tambahkan komentar")
        private val VIDEO_ACTION_LABELS = listOf("like video", "suka video", "comment", "komentar", "share", "bagikan", "add to favorites", "tambahkan ke favorit")

        private val INBOX_TAB_IDS = listOf("tab_inbox", "inbox_tab", "bottom_tab_inbox", "nav_inbox")
        private val INBOX_CONTAINER_IDS = listOf("inbox_list", "notification_list", "im_inbox")
        private val BOTTOM_TAB_ID_HINTS = listOf("bottom_tab", "main_tab", "tab_home", "tab_inbox", "tab_profile")
        private val DM_INPUT_IDS = listOf("msg_edit", "chat_input", "im_input")
        private val DM_CHAT_IDS = listOf("im_message_list", "chat_recycler", "dm_conversation")
        private val STORY_PROGRESS_IDS = listOf("story_progress", "progress_bar_story")
        private val STORY_CONTAINER_IDS = listOf("story_viewer", "story_player")
        private val ORIGINAL_POST_LINK_IDS = listOf("story_original_post", "origin_post_link")
        private val SEARCH_IDS = listOf("search_edit", "et_search", "search_input")
        private val SEARCH_RESULT_IDS = listOf("search_result", "search_suggest")
        private val EXPLORE_IDS = listOf("tab_explore", "explore_tab", "discover_tab")
        private val EXPLORE_GRID_IDS = listOf("explore_recycler", "explore_grid", "discover_feed")
        private val VIDEO_PAGER_IDS = listOf("vertical_pager", "feed_pager", "view_pager", "aweme_pager")
        private val VIDEO_ACTION_IDS = listOf("like_layout", "comment_layout", "share_layout", "music_layout")
        private val COMMENT_OVERLAY_IDS = listOf("comment_list", "comment_sheet", "caption_sheet", "reply_sheet")
    }
}
