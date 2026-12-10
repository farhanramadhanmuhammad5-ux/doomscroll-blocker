package com.tiktokinboxguard.app

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.AccessibilityEventType
import com.tiktokinboxguard.app.accessibility.NormalizedBounds
import com.tiktokinboxguard.app.accessibility.UiNodeSnapshot
import com.tiktokinboxguard.app.domain.PackageConstants

object TestFixtures {

    private val bottomNavBounds = NormalizedBounds(0.40f, 0.90f, 0.60f, 0.99f)
    private val topTabBounds = NormalizedBounds(0.20f, 0.04f, 0.80f, 0.12f)
    private val chatInputBounds = NormalizedBounds(0.05f, 0.88f, 0.85f, 0.96f)

    fun tikTokBottomNavNodes(
        selectedTab: String,
        inboxLabel: String = "Inbox",
        forYouLabel: String = "For You",
        followingLabel: String = "Following",
        exploreLabel: String = "Explore"
    ): List<UiNodeSnapshot> = listOf(
        UiNodeSnapshot(
            nodeId = 1,
            viewIdResourceName = "com.zhiliaoapp.musically:id/tab_home",
            label = "Home",
            isSelected = selectedTab == "Home",
            isClickable = true,
            bounds = NormalizedBounds(0.02f, 0.90f, 0.18f, 0.99f)
        ),
        UiNodeSnapshot(
            nodeId = 2,
            viewIdResourceName = "com.zhiliaoapp.musically:id/tab_inbox",
            label = inboxLabel,
            contentDescription = inboxLabel,
            isSelected = selectedTab == inboxLabel,
            isClickable = true,
            bounds = bottomNavBounds
        ),
        UiNodeSnapshot(
            nodeId = 3,
            viewIdResourceName = "com.zhiliaoapp.musically:id/tab_profile",
            label = "Profile",
            isSelected = selectedTab == "Profile",
            isClickable = true,
            bounds = NormalizedBounds(0.80f, 0.90f, 0.98f, 0.99f)
        ),
        UiNodeSnapshot(
            nodeId = 4,
            viewIdResourceName = "com.zhiliaoapp.musically:id/top_for_you",
            label = forYouLabel,
            isSelected = selectedTab == forYouLabel,
            isClickable = true,
            bounds = topTabBounds
        ),
        UiNodeSnapshot(
            nodeId = 5,
            viewIdResourceName = "com.zhiliaoapp.musically:id/top_following",
            label = followingLabel,
            isSelected = selectedTab == followingLabel,
            isClickable = true,
            bounds = topTabBounds
        ),
        UiNodeSnapshot(
            nodeId = 6,
            viewIdResourceName = "com.zhiliaoapp.musically:id/tab_explore",
            label = exploreLabel,
            isSelected = selectedTab == exploreLabel,
            isClickable = true,
            bounds = topTabBounds
        )
    )

    fun tikTokSnapshot(
        nodes: List<UiNodeSnapshot>,
        eventType: AccessibilityEventType = AccessibilityEventType.WINDOW_STATE_CHANGED,
        timestampMs: Long = 1_000L,
        contentFingerprint: String = "fp_default",
        scrollDeltaX: Int = 0,
        scrollDeltaY: Int = 0,
        fromIndex: Int = -1,
        toIndex: Int = -1,
        sourceViewId: String = "",
        sourceClassName: String = "",
        rootAvailable: Boolean = true
    ) = AccessibilityEventSnapshot(
        packageName = PackageConstants.TIKTOK_PACKAGE,
        eventType = eventType,
        timestampMs = timestampMs,
        nodes = nodes,
        rootAvailable = rootAvailable,
        contentFingerprint = contentFingerprint,
        scrollDeltaX = scrollDeltaX,
        scrollDeltaY = scrollDeltaY,
        fromIndex = fromIndex,
        toIndex = toIndex,
        sourceNodeViewId = sourceViewId,
        sourceNodeClassName = sourceClassName
    )

    fun tikTokForYouSnapshot(timestampMs: Long = 1_000L, indonesian: Boolean = false): AccessibilityEventSnapshot {
        val label = if (indonesian) "Untuk Anda" else "For You"
        val inboxLabel = if (indonesian) "Kotak Masuk" else "Inbox"
        val nodes = tikTokBottomNavNodes(
            selectedTab = label,
            inboxLabel = inboxLabel,
            forYouLabel = label,
            followingLabel = if (indonesian) "Mengikuti" else "Following",
            exploreLabel = if (indonesian) "Jelajahi" else "Explore"
        ) + UiNodeSnapshot(
            nodeId = 10,
            viewIdResourceName = "com.zhiliaoapp.musically:id/vertical_pager",
            isScrollable = true
        )
        return tikTokSnapshot(nodes = nodes, timestampMs = timestampMs, contentFingerprint = "tt_fyp")
    }

    fun tikTokFollowingSnapshot(timestampMs: Long = 1_000L, indonesian: Boolean = false): AccessibilityEventSnapshot {
        val label = if (indonesian) "Mengikuti" else "Following"
        val nodes = tikTokBottomNavNodes(
            selectedTab = label,
            inboxLabel = if (indonesian) "Kotak Masuk" else "Inbox",
            forYouLabel = if (indonesian) "Untuk Anda" else "For You",
            followingLabel = label
        ) + UiNodeSnapshot(nodeId = 10, viewIdResourceName = "com.zhiliaoapp.musically:id/vertical_pager", isScrollable = true)
        return tikTokSnapshot(nodes = nodes, timestampMs = timestampMs, contentFingerprint = "tt_following")
    }

    fun tikTokExploreSnapshot(timestampMs: Long = 1_000L, indonesian: Boolean = false): AccessibilityEventSnapshot {
        val label = if (indonesian) "Jelajahi" else "Explore"
        val nodes = tikTokBottomNavNodes(
            selectedTab = label,
            inboxLabel = if (indonesian) "Kotak Masuk" else "Inbox",
            exploreLabel = label
        ) + UiNodeSnapshot(nodeId = 11, viewIdResourceName = "com.zhiliaoapp.musically:id/explore_grid", isScrollable = true)
        return tikTokSnapshot(nodes = nodes, timestampMs = timestampMs, contentFingerprint = "tt_explore")
    }

    fun tikTokSearchSnapshot(timestampMs: Long = 1_000L, indonesian: Boolean = false): AccessibilityEventSnapshot {
        val hint = if (indonesian) "Cari" else "Search"
        val nodes = listOf(
            UiNodeSnapshot(
                nodeId = 1,
                viewIdResourceName = "com.zhiliaoapp.musically:id/search_edit",
                className = "android.widget.EditText",
                label = hint,
                isEditable = true,
                bounds = topTabBounds
            ),
            UiNodeSnapshot(
                nodeId = 2,
                viewIdResourceName = "com.zhiliaoapp.musically:id/search_result_list",
                isScrollable = true
            )
        )
        return tikTokSnapshot(nodes = nodes, timestampMs = timestampMs, contentFingerprint = "tt_search")
    }

    fun tikTokInboxSnapshot(timestampMs: Long = 1_000L, indonesian: Boolean = false): AccessibilityEventSnapshot {
        val inboxLabel = if (indonesian) "Kotak Masuk" else "Inbox"
        val nodes = tikTokBottomNavNodes(selectedTab = inboxLabel, inboxLabel = inboxLabel) +
            UiNodeSnapshot(
                nodeId = 10,
                viewIdResourceName = "com.zhiliaoapp.musically:id/inbox_list",
                label = inboxLabel,
                bounds = topTabBounds
            )
        return tikTokSnapshot(nodes = nodes, timestampMs = timestampMs, contentFingerprint = "tt_inbox")
    }

    fun tikTokDmConversationSnapshot(timestampMs: Long = 1_000L): AccessibilityEventSnapshot {
        val nodes = listOf(
            UiNodeSnapshot(
                nodeId = 1,
                viewIdResourceName = "com.zhiliaoapp.musically:id/im_message_list",
                isScrollable = true
            ),
            UiNodeSnapshot(
                nodeId = 2,
                viewIdResourceName = "com.zhiliaoapp.musically:id/chat_input",
                className = "android.widget.EditText",
                label = "Send a message...",
                isEditable = true,
                bounds = chatInputBounds
            )
        )
        return tikTokSnapshot(nodes = nodes, timestampMs = timestampMs, contentFingerprint = "tt_dm_conv")
    }

    fun tikTokStandalonePostSnapshot(
        timestampMs: Long = 1_000L,
        contentFingerprint: String = "tt_post_A",
        eventType: AccessibilityEventType = AccessibilityEventType.WINDOW_STATE_CHANGED,
        scrollDeltaY: Int = 0,
        commentSheetOpen: Boolean = false,
        sourceViewId: String = "com.zhiliaoapp.musically:id/vertical_pager"
    ): AccessibilityEventSnapshot {
        val nodes = buildList {
            add(UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.zhiliaoapp.musically:id/vertical_pager", isScrollable = true))
            add(UiNodeSnapshot(nodeId = 2, viewIdResourceName = "com.zhiliaoapp.musically:id/like_layout", isClickable = true))
            if (commentSheetOpen) {
                add(UiNodeSnapshot(nodeId = 3, viewIdResourceName = "com.zhiliaoapp.musically:id/comment_list", isScrollable = true))
            }
        }
        return tikTokSnapshot(
            nodes = nodes,
            eventType = eventType,
            timestampMs = timestampMs,
            contentFingerprint = contentFingerprint,
            scrollDeltaY = scrollDeltaY,
            sourceViewId = if (commentSheetOpen) "com.zhiliaoapp.musically:id/comment_list" else sourceViewId
        )
    }

    fun tikTokStorySnapshot(timestampMs: Long = 1_000L): AccessibilityEventSnapshot {
        val nodes = listOf(
            UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.zhiliaoapp.musically:id/story_progress", label = "Story"),
            UiNodeSnapshot(nodeId = 2, viewIdResourceName = "com.zhiliaoapp.musically:id/story_original_post", label = "Original post", isClickable = true)
        )
        return tikTokSnapshot(nodes = nodes, timestampMs = timestampMs, contentFingerprint = "tt_story_1")
    }

    // Instagram fixtures
    fun igSnapshot(
        nodes: List<UiNodeSnapshot>,
        eventType: AccessibilityEventType = AccessibilityEventType.WINDOW_STATE_CHANGED,
        timestampMs: Long = 1_000L,
        contentFingerprint: String = "ig_default",
        scrollDeltaX: Int = 0,
        scrollDeltaY: Int = 0,
        sourceViewId: String = "",
        sourceClassName: String = "",
        rootAvailable: Boolean = true
    ) = AccessibilityEventSnapshot(
        packageName = PackageConstants.INSTAGRAM_PACKAGE,
        eventType = eventType,
        timestampMs = timestampMs,
        nodes = nodes,
        rootAvailable = rootAvailable,
        contentFingerprint = contentFingerprint,
        scrollDeltaX = scrollDeltaX,
        scrollDeltaY = scrollDeltaY,
        sourceNodeViewId = sourceViewId,
        sourceNodeClassName = sourceClassName
    )

    fun igBottomNav(selectedTab: String): List<UiNodeSnapshot> = listOf(
        UiNodeSnapshot(
            nodeId = 1,
            viewIdResourceName = "com.instagram.android:id/feed_tab",
            label = "Home",
            isSelected = selectedTab == "Home",
            isClickable = true,
            bounds = NormalizedBounds(0.02f, 0.90f, 0.18f, 0.99f)
        ),
        UiNodeSnapshot(
            nodeId = 2,
            viewIdResourceName = "com.instagram.android:id/search_tab",
            label = "Explore",
            isSelected = selectedTab == "Explore",
            isClickable = true,
            bounds = NormalizedBounds(0.20f, 0.90f, 0.38f, 0.99f)
        ),
        UiNodeSnapshot(
            nodeId = 3,
            viewIdResourceName = "com.instagram.android:id/clips_tab",
            label = "Reels",
            isSelected = selectedTab == "Reels",
            isClickable = true,
            bounds = bottomNavBounds
        ),
        UiNodeSnapshot(
            nodeId = 4,
            viewIdResourceName = "com.instagram.android:id/profile_tab",
            label = "Profile",
            isSelected = selectedTab == "Profile",
            isClickable = true,
            bounds = NormalizedBounds(0.80f, 0.90f, 0.98f, 0.99f)
        )
    )

    fun igHomeFeedSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = igBottomNav("Home") + UiNodeSnapshot(
            nodeId = 10,
            viewIdResourceName = "com.instagram.android:id/row_feed_media"
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_home"
    )

    fun igFollowingFeedSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = igBottomNav("Home") + UiNodeSnapshot(
            nodeId = 10,
            label = "Following",
            bounds = topTabBounds
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_following"
    )

    fun igExplorePhotoGridSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = igBottomNav("Explore") + UiNodeSnapshot(
            nodeId = 10,
            viewIdResourceName = "com.instagram.android:id/explore_grid"
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_explore_grid"
    )

    fun igSearchAccountsSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = listOf(
            UiNodeSnapshot(
                nodeId = 1,
                viewIdResourceName = "com.instagram.android:id/action_bar_search_edit_text",
                className = "android.widget.EditText",
                label = "Search",
                isEditable = true,
                bounds = topTabBounds
            )
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_search"
    )

    fun igCarouselPostSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = listOf(
            UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.instagram.android:id/carousel_media_group"),
            UiNodeSnapshot(nodeId = 2, viewIdResourceName = "com.instagram.android:id/carousel_page_indicator", label = "1/5"),
            UiNodeSnapshot(nodeId = 3, viewIdResourceName = "com.instagram.android:id/row_feed_media")
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_carousel"
    )

    fun igStandardVideoPostSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = listOf(
            UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.instagram.android:id/row_feed_photo_profile"),
            UiNodeSnapshot(nodeId = 2, viewIdResourceName = "com.instagram.android:id/row_feed_media")
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_std_video"
    )

    fun igStoryViewerSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = listOf(
            UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.instagram.android:id/story_progress_bar"),
            UiNodeSnapshot(nodeId = 2, label = "Send message", isEditable = true, bounds = chatInputBounds)
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_story"
    )

    fun igProfileSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = igBottomNav("Profile") + UiNodeSnapshot(
            nodeId = 10,
            viewIdResourceName = "com.instagram.android:id/profile_header"
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_profile"
    )

    fun igDmInboxSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = listOf(
            UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.instagram.android:id/direct_inbox", label = "Messages", bounds = topTabBounds),
            UiNodeSnapshot(nodeId = 2, viewIdResourceName = "com.instagram.android:id/inbox_recycler", isScrollable = true)
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_dm_inbox"
    )

    fun igDmConversationSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = listOf(
            UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.instagram.android:id/message_list", isScrollable = true),
            UiNodeSnapshot(
                nodeId = 2,
                viewIdResourceName = "com.instagram.android:id/row_thread_composer_edittext",
                className = "android.widget.EditText",
                label = "Message...",
                isEditable = true,
                bounds = chatInputBounds
            )
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_dm_conv"
    )

    fun igReelsTabSnapshot(timestampMs: Long = 1_000L) = igSnapshot(
        nodes = igBottomNav("Reels") + UiNodeSnapshot(
            nodeId = 10,
            viewIdResourceName = "com.instagram.android:id/clips_viewer",
            isScrollable = true
        ),
        timestampMs = timestampMs,
        contentFingerprint = "ig_reels_tab"
    )

    fun igReelsViewerSnapshot(
        timestampMs: Long = 1_000L,
        contentFingerprint: String = "ig_reel_A",
        eventType: AccessibilityEventType = AccessibilityEventType.WINDOW_STATE_CHANGED,
        scrollDeltaY: Int = 0,
        commentSheetOpen: Boolean = false,
        friendsSurface: Boolean = false,
        blendSurface: Boolean = false
    ): AccessibilityEventSnapshot {
        val nodes = buildList {
            add(UiNodeSnapshot(nodeId = 1, viewIdResourceName = "com.instagram.android:id/clips_viewer_view_pager", isScrollable = true))
            add(UiNodeSnapshot(nodeId = 2, label = "Original audio", contentDescription = "Reels"))
            if (friendsSurface) {
                add(UiNodeSnapshot(nodeId = 3, viewIdResourceName = "com.instagram.android:id/clips_friends", label = "Friends", bounds = topTabBounds))
            }
            if (blendSurface) {
                add(UiNodeSnapshot(nodeId = 4, viewIdResourceName = "com.instagram.android:id/clips_blend", label = "Blend", bounds = topTabBounds))
            }
            if (commentSheetOpen) {
                add(UiNodeSnapshot(nodeId = 5, viewIdResourceName = "com.instagram.android:id/comment_list", isScrollable = true))
            }
        }
        return igSnapshot(
            nodes = nodes,
            eventType = eventType,
            timestampMs = timestampMs,
            contentFingerprint = contentFingerprint,
            scrollDeltaY = scrollDeltaY,
            sourceViewId = if (commentSheetOpen) {
                "com.instagram.android:id/comment_list"
            } else {
                "com.instagram.android:id/clips_viewer_view_pager"
            }
        )
    }
}
