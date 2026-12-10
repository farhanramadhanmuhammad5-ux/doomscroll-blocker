package com.tiktokinboxguard.app.tiktok

enum class StoryAccessDecision {
    NOT_STORY,
    ALLOWED_STORY,
    BLOCKED_STORY,
    ORIGINAL_POST_RECOVERY,
    ORIGINAL_POST_ALLOWED
}

class TikTokStoryAccessManager {

    fun evaluate(
        previousState: TikTokState,
        classification: TikTokClassification,
        allowFriendsStories: Boolean,
        blockOriginalPostFromStory: Boolean
    ): StoryAccessDecision {
        return when (classification.detectedState) {
            TikTokState.STORY_VIEWER -> {
                if (allowFriendsStories) {
                    StoryAccessDecision.ALLOWED_STORY
                } else {
                    StoryAccessDecision.BLOCKED_STORY
                }
            }
            TikTokState.ORIGINAL_POST -> {
                if (blockOriginalPostFromStory &&
                    (previousState == TikTokState.STORY_VIEWER || previousState == TikTokState.ORIGINAL_POST)
                ) {
                    StoryAccessDecision.ORIGINAL_POST_RECOVERY
                } else if (!blockOriginalPostFromStory) {
                    StoryAccessDecision.ORIGINAL_POST_ALLOWED
                } else {
                    StoryAccessDecision.ORIGINAL_POST_RECOVERY
                }
            }
            else -> StoryAccessDecision.NOT_STORY
        }
    }
}
