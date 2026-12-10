package com.tiktokinboxguard.app.tiktok

import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.OperationOutcome
import com.tiktokinboxguard.app.data.TikTokPreferences

data class TikTokRestrictionOutput(
    val nextState: TikTokState,
    val action: ActionCommand,
    val redirectOutcome: OperationOutcome,
    val recoveryOutcome: OperationOutcome,
    val errorCategory: ErrorCategory,
    val actionName: String
)

class TikTokRestrictionManager(
    private val redirectManager: TikTokInboxRedirectManager,
    private val dmAccessManager: TikTokDMAccessManager,
    private val storyAccessManager: TikTokStoryAccessManager
) {
    private var recoveryBackAttempts: Int = 0

    fun evaluate(
        sessionId: Long,
        currentState: TikTokState,
        classification: TikTokClassification,
        preferences: TikTokPreferences,
        isNewSession: Boolean,
        nowMs: Long,
        canRedirectToInbox: Boolean
    ): TikTokRestrictionOutput {
        val detected = classification.detectedState

        if (!preferences.enabled) {
            dmAccessManager.expireToken()
            recoveryBackAttempts = 0
            return TikTokRestrictionOutput(
                nextState = detected,
                action = ActionCommand.None,
                redirectOutcome = OperationOutcome.SKIPPED,
                recoveryOutcome = OperationOutcome.IDLE,
                errorCategory = ErrorCategory.NONE,
                actionName = "ENGINE_DISABLED"
            )
        }

        // 1. Check Story & Original Post from Story
        val storyDecision = storyAccessManager.evaluate(
            previousState = currentState,
            classification = classification,
            allowFriendsStories = preferences.allowFriendsStories,
            blockOriginalPostFromStory = preferences.blockOriginalPostFromStory
        )
        when (storyDecision) {
            StoryAccessDecision.ALLOWED_STORY -> {
                recoveryBackAttempts = 0
                return TikTokRestrictionOutput(
                    nextState = TikTokState.STORY_VIEWER,
                    action = ActionCommand.None,
                    redirectOutcome = currentRedirectOutcome(),
                    recoveryOutcome = if (currentState == TikTokState.RECOVERING) {
                        OperationOutcome.SUCCESS
                    } else {
                        OperationOutcome.IDLE
                    },
                    errorCategory = ErrorCategory.NONE,
                    actionName = "ALLOW_STORY"
                )
            }
            StoryAccessDecision.BLOCKED_STORY -> {
                return softExit(ErrorCategory.NONE, "BLOCK_STORY_EXIT")
            }
            StoryAccessDecision.ORIGINAL_POST_RECOVERY -> {
                return recoverOrExit(
                    targetReason = "TIKTOK_RETURN_FROM_ORIGINAL_POST",
                    actionLabel = "RECOVER_TO_STORY"
                )
            }
            StoryAccessDecision.ORIGINAL_POST_ALLOWED -> {
                return TikTokRestrictionOutput(
                    nextState = TikTokState.ORIGINAL_POST,
                    action = ActionCommand.None,
                    redirectOutcome = currentRedirectOutcome(),
                    recoveryOutcome = OperationOutcome.IDLE,
                    errorCategory = ErrorCategory.NONE,
                    actionName = "ALLOW_ORIGINAL_POST"
                )
            }
            StoryAccessDecision.NOT_STORY -> Unit
        }

        // 2. Check DM Conversation & Single Shared Post
        val dmDecision = dmAccessManager.evaluate(
            previousState = currentState,
            classification = classification,
            snapshot = com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot(
                packageName = com.tiktokinboxguard.app.domain.PackageConstants.TIKTOK_PACKAGE,
                eventType = com.tiktokinboxguard.app.accessibility.AccessibilityEventType.OTHER,
                timestampMs = nowMs
            ), // Placeholder not used here — handled in PolicyEngine overload below!
            allowSingleDmPost = preferences.allowSingleDmPost,
            blockVerticalNavigation = preferences.blockVerticalPostNavigation
        )
        // Note: PolicyEngine calls evaluateWithSnapshot directly; keep this safe helper aligned.
        return evaluateRest(
            sessionId = sessionId,
            currentState = currentState,
            classification = classification,
            dmDecision = dmDecision,
            preferences = preferences,
            isNewSession = isNewSession,
            nowMs = nowMs,
            canRedirectToInbox = canRedirectToInbox
        )
    }

    fun evaluateWithSnapshot(
        sessionId: Long,
        currentState: TikTokState,
        classification: TikTokClassification,
        snapshot: com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot,
        preferences: TikTokPreferences,
        isNewSession: Boolean,
        nowMs: Long,
        canRedirectToInbox: Boolean
    ): TikTokRestrictionOutput {
        val detected = classification.detectedState

        if (!preferences.enabled) {
            dmAccessManager.expireToken()
            recoveryBackAttempts = 0
            return TikTokRestrictionOutput(
                nextState = detected,
                action = ActionCommand.None,
                redirectOutcome = OperationOutcome.SKIPPED,
                recoveryOutcome = OperationOutcome.IDLE,
                errorCategory = ErrorCategory.NONE,
                actionName = "ENGINE_DISABLED"
            )
        }

        val storyDecision = storyAccessManager.evaluate(
            previousState = currentState,
            classification = classification,
            allowFriendsStories = preferences.allowFriendsStories,
            blockOriginalPostFromStory = preferences.blockOriginalPostFromStory
        )
        when (storyDecision) {
            StoryAccessDecision.ALLOWED_STORY -> {
                recoveryBackAttempts = 0
                return TikTokRestrictionOutput(
                    nextState = TikTokState.STORY_VIEWER,
                    action = ActionCommand.None,
                    redirectOutcome = currentRedirectOutcome(),
                    recoveryOutcome = if (currentState == TikTokState.RECOVERING) {
                        OperationOutcome.SUCCESS
                    } else {
                        OperationOutcome.IDLE
                    },
                    errorCategory = ErrorCategory.NONE,
                    actionName = "ALLOW_STORY"
                )
            }
            StoryAccessDecision.BLOCKED_STORY -> {
                return softExit(ErrorCategory.NONE, "BLOCK_STORY_EXIT")
            }
            StoryAccessDecision.ORIGINAL_POST_RECOVERY -> {
                return recoverOrExit(
                    targetReason = "TIKTOK_RETURN_FROM_ORIGINAL_POST",
                    actionLabel = "RECOVER_TO_STORY"
                )
            }
            StoryAccessDecision.ORIGINAL_POST_ALLOWED -> {
                return TikTokRestrictionOutput(
                    nextState = TikTokState.ORIGINAL_POST,
                    action = ActionCommand.None,
                    redirectOutcome = currentRedirectOutcome(),
                    recoveryOutcome = OperationOutcome.IDLE,
                    errorCategory = ErrorCategory.NONE,
                    actionName = "ALLOW_ORIGINAL_POST"
                )
            }
            StoryAccessDecision.NOT_STORY -> Unit
        }

        val dmDecision = dmAccessManager.evaluate(
            previousState = currentState,
            classification = classification,
            snapshot = snapshot,
            allowSingleDmPost = preferences.allowSingleDmPost,
            blockVerticalNavigation = preferences.blockVerticalPostNavigation
        )

        return evaluateRest(
            sessionId = sessionId,
            currentState = currentState,
            classification = classification,
            dmDecision = dmDecision,
            preferences = preferences,
            isNewSession = isNewSession,
            nowMs = nowMs,
            canRedirectToInbox = canRedirectToInbox
        )
    }

    private fun evaluateRest(
        sessionId: Long,
        currentState: TikTokState,
        classification: TikTokClassification,
        dmDecision: DmPostDecision,
        preferences: TikTokPreferences,
        isNewSession: Boolean,
        nowMs: Long,
        canRedirectToInbox: Boolean
    ): TikTokRestrictionOutput {
        val detected = classification.detectedState

        when (dmDecision) {
            DmPostDecision.AUTHORIZED_NEW_SESSION,
            DmPostDecision.AUTHORIZED_CONTINUING -> {
                recoveryBackAttempts = 0
                return TikTokRestrictionOutput(
                    nextState = TikTokState.DM_SHARED_POST,
                    action = ActionCommand.None,
                    redirectOutcome = currentRedirectOutcome(),
                    recoveryOutcome = OperationOutcome.IDLE,
                    errorCategory = ErrorCategory.NONE,
                    actionName = if (dmDecision == DmPostDecision.AUTHORIZED_NEW_SESSION) {
                        "ISSUE_DM_POST_TOKEN"
                    } else {
                        "ALLOW_DM_POST"
                    }
                )
            }
            DmPostDecision.TRANSITION_BLOCKED_RECOVER -> {
                return recoverOrExit(
                    targetReason = "TIKTOK_BLOCK_VERTICAL_DM_POST",
                    actionLabel = "RECOVER_TO_DM"
                )
            }
            DmPostDecision.UNAUTHORIZED_ORIGIN -> {
                return softExit(ErrorCategory.NONE, "BLOCK_UNAUTHORIZED_POST_EXIT")
            }
            DmPostDecision.NOT_IN_DM_POST -> Unit
        }

        // If recovering, verify destination
        if (currentState == TikTokState.RECOVERING) {
            if (detected == TikTokState.DM_CONVERSATION || detected == TikTokState.INBOX || detected == TikTokState.STORY_VIEWER) {
                recoveryBackAttempts = 0
                return TikTokRestrictionOutput(
                    nextState = detected,
                    action = ActionCommand.None,
                    redirectOutcome = currentRedirectOutcome(),
                    recoveryOutcome = OperationOutcome.SUCCESS,
                    errorCategory = ErrorCategory.NONE,
                    actionName = "RECOVERY_VERIFIED"
                )
            }
            if (isRestrictedFeed(detected, preferences)) {
                return softExit(ErrorCategory.RECOVERY_FAILED_SOFT_EXIT, "RECOVERY_LANDED_RESTRICTED_EXIT")
            }
        }

        // Allowed Inbox and DM Conversation
        if (detected == TikTokState.INBOX) {
            recoveryBackAttempts = 0
            val redirectOutcome = if (preferences.redirectToInbox) {
                redirectManager.evaluate(sessionId, detected, classification.verifiedInboxNodeId, nowMs).outcome
            } else {
                OperationOutcome.SKIPPED
            }
            return TikTokRestrictionOutput(
                nextState = TikTokState.INBOX,
                action = ActionCommand.None,
                redirectOutcome = redirectOutcome,
                recoveryOutcome = OperationOutcome.IDLE,
                errorCategory = ErrorCategory.NONE,
                actionName = "VERIFIED_INBOX"
            )
        }

        if (detected == TikTokState.DM_CONVERSATION) {
            recoveryBackAttempts = 0
            return TikTokRestrictionOutput(
                nextState = TikTokState.DM_CONVERSATION,
                action = ActionCommand.None,
                redirectOutcome = currentRedirectOutcome(),
                recoveryOutcome = OperationOutcome.IDLE,
                errorCategory = ErrorCategory.NONE,
                actionName = "ALLOW_DM_CONVERSATION"
            )
        }

        // Auto-redirect on new session or launch when enabled and verified Inbox node is present
        if (preferences.redirectToInbox && canRedirectToInbox &&
            (isNewSession || detected == TikTokState.TIKTOK_LAUNCHING ||
                (detected == TikTokState.FOR_YOU && !redirectManager.isRedirectVerified() && classification.verifiedInboxNodeId != null))
        ) {
            val redirectDecision = redirectManager.evaluate(
                sessionId = sessionId,
                classifiedState = detected,
                verifiedInboxNodeId = classification.verifiedInboxNodeId,
                nowMs = nowMs
            )
            if (redirectDecision.action is ActionCommand.ClickNode) {
                return TikTokRestrictionOutput(
                    nextState = detected,
                    action = redirectDecision.action,
                    redirectOutcome = redirectDecision.outcome,
                    recoveryOutcome = OperationOutcome.IDLE,
                    errorCategory = redirectDecision.errorCategory,
                    actionName = "REDIRECT_CLICK_INBOX"
                )
            }
            if (redirectDecision.outcome == OperationOutcome.PENDING &&
                (detected == TikTokState.TIKTOK_LAUNCHING || detected == TikTokState.UNKNOWN)
            ) {
                return TikTokRestrictionOutput(
                    nextState = detected,
                    action = ActionCommand.None,
                    redirectOutcome = OperationOutcome.PENDING,
                    recoveryOutcome = OperationOutcome.IDLE,
                    errorCategory = ErrorCategory.NONE,
                    actionName = "AWAIT_INBOX_TARGET"
                )
            }
        }

        // Block prohibited feeds (For You, Following, Explore, Search)
        if (isRestrictedFeed(detected, preferences) && classification.confidence >= 0.45f) {
            val redirectOutcome = if (preferences.redirectToInbox && !redirectManager.isRedirectVerified()) {
                OperationOutcome.UNVERIFIED
            } else {
                currentRedirectOutcome()
            }
            return softExit(
                errorCategory = if (redirectOutcome == OperationOutcome.UNVERIFIED) {
                    ErrorCategory.INBOX_TARGET_NOT_FOUND
                } else {
                    ErrorCategory.NONE
                },
                actionName = "SOFT_EXIT_${detected.name}",
                redirectOutcome = redirectOutcome
            )
        }

        return TikTokRestrictionOutput(
            nextState = detected,
            action = ActionCommand.None,
            redirectOutcome = currentRedirectOutcome(),
            recoveryOutcome = OperationOutcome.IDLE,
            errorCategory = if (detected == TikTokState.UNKNOWN) ErrorCategory.LOW_CONFIDENCE_CLASSIFICATION else ErrorCategory.NONE,
            actionName = "OBSERVE_${detected.name}"
        )
    }

    private fun isRestrictedFeed(state: TikTokState, prefs: TikTokPreferences): Boolean {
        return when (state) {
            TikTokState.FOR_YOU -> prefs.blockForYou
            TikTokState.FOLLOWING -> prefs.blockFollowing
            TikTokState.EXPLORE -> prefs.blockExplore
            TikTokState.SEARCH -> prefs.blockSearch
            TikTokState.RESTRICTED -> true
            else -> false
        }
    }

    private fun recoverOrExit(targetReason: String, actionLabel: String): TikTokRestrictionOutput {
        return if (recoveryBackAttempts < MAX_RECOVERY_BACK_ATTEMPTS) {
            recoveryBackAttempts += 1
            TikTokRestrictionOutput(
                nextState = TikTokState.RECOVERING,
                action = ActionCommand.GlobalBack(targetReason),
                redirectOutcome = currentRedirectOutcome(),
                recoveryOutcome = OperationOutcome.PENDING,
                errorCategory = ErrorCategory.NONE,
                actionName = actionLabel
            )
        } else {
            recoveryBackAttempts = 0
            softExit(ErrorCategory.RECOVERY_FAILED_SOFT_EXIT, "${actionLabel}_ESCALATED_EXIT")
        }
    }

    private fun softExit(
        errorCategory: ErrorCategory,
        actionName: String,
        redirectOutcome: OperationOutcome = currentRedirectOutcome()
    ): TikTokRestrictionOutput {
        dmAccessManager.expireToken()
        recoveryBackAttempts = 0
        return TikTokRestrictionOutput(
            nextState = TikTokState.EXITING,
            action = ActionCommand.GlobalHome("TIKTOK_$actionName"),
            redirectOutcome = redirectOutcome,
            recoveryOutcome = if (errorCategory == ErrorCategory.RECOVERY_FAILED_SOFT_EXIT) {
                OperationOutcome.FAILED
            } else {
                OperationOutcome.IDLE
            },
            errorCategory = errorCategory,
            actionName = actionName
        )
    }

    private fun currentRedirectOutcome(): OperationOutcome {
        return if (redirectManager.isRedirectVerified()) {
            OperationOutcome.SUCCESS
        } else {
            OperationOutcome.IDLE
        }
    }

    fun resetRecovery() {
        recoveryBackAttempts = 0
    }

    companion object {
        private const val MAX_RECOVERY_BACK_ATTEMPTS = 2
    }
}
