package com.tiktokinboxguard.app.instagram

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.InstagramPreferences
import com.tiktokinboxguard.app.data.OperationOutcome

data class InstagramRestrictionOutput(
    val nextState: InstagramState,
    val action: ActionCommand,
    val recoveryOutcome: OperationOutcome,
    val errorCategory: ErrorCategory,
    val actionName: String
)

class InstagramReelsRestrictionManager(
    private val dmAccessManager: InstagramDMAccessManager
) {
    private var recoveryBackAttempts: Int = 0

    fun evaluate(
        currentState: InstagramState,
        classification: InstagramClassification,
        snapshot: AccessibilityEventSnapshot,
        preferences: InstagramPreferences
    ): InstagramRestrictionOutput {
        val detected = classification.detectedState

        if (!preferences.enabled) {
            dmAccessManager.expireToken()
            recoveryBackAttempts = 0
            return InstagramRestrictionOutput(
                nextState = detected,
                action = ActionCommand.None,
                recoveryOutcome = OperationOutcome.IDLE,
                errorCategory = ErrorCategory.NONE,
                actionName = "ENGINE_DISABLED"
            )
        }

        val dmDecision = dmAccessManager.evaluate(
            previousState = currentState,
            classification = classification,
            snapshot = snapshot,
            allowSingleDmReel = preferences.allowSingleDmReel,
            blockVerticalNavigation = preferences.blockVerticalReelNavigation
        )

        when (dmDecision) {
            DmReelDecision.AUTHORIZED_NEW_SESSION,
            DmReelDecision.AUTHORIZED_CONTINUING -> {
                recoveryBackAttempts = 0
                return InstagramRestrictionOutput(
                    nextState = InstagramState.INSTAGRAM_DM_SHARED_REEL,
                    action = ActionCommand.None,
                    recoveryOutcome = OperationOutcome.IDLE,
                    errorCategory = ErrorCategory.NONE,
                    actionName = if (dmDecision == DmReelDecision.AUTHORIZED_NEW_SESSION) {
                        "ISSUE_DM_REEL_TOKEN"
                    } else {
                        "ALLOW_DM_SHARED_REEL"
                    }
                )
            }
            DmReelDecision.TRANSITION_BLOCKED_RECOVER -> {
                return recoverToDmOrExit("IG_BLOCK_NEXT_REEL", "RECOVER_TO_DM")
            }
            DmReelDecision.UNAUTHORIZED_ORIGIN -> {
                return softExit(ErrorCategory.NONE, "BLOCK_UNAUTHORIZED_DM_REEL_EXIT")
            }
            DmReelDecision.NOT_IN_DM_REEL -> Unit
        }

        if (currentState == InstagramState.INSTAGRAM_RECOVERING) {
            if (detected == InstagramState.INSTAGRAM_DM_CONVERSATION ||
                detected == InstagramState.INSTAGRAM_DM_INBOX
            ) {
                recoveryBackAttempts = 0
                return InstagramRestrictionOutput(
                    nextState = detected,
                    action = ActionCommand.None,
                    recoveryOutcome = OperationOutcome.SUCCESS,
                    errorCategory = ErrorCategory.NONE,
                    actionName = "IG_RECOVERY_VERIFIED"
                )
            }
            if (isProhibitedReelSurface(classification, preferences)) {
                return softExit(ErrorCategory.RECOVERY_FAILED_SOFT_EXIT, "IG_RECOVERY_LANDED_REEL_EXIT")
            }
        }

        if (isProhibitedReelSurface(classification, preferences) && classification.confidence >= 0.45f) {
            return softExit(ErrorCategory.NONE, "SOFT_EXIT_${detected.name}")
        }

        return InstagramRestrictionOutput(
            nextState = detected,
            action = ActionCommand.None,
            recoveryOutcome = OperationOutcome.IDLE,
            errorCategory = if (detected == InstagramState.INSTAGRAM_UNKNOWN) {
                ErrorCategory.LOW_CONFIDENCE_CLASSIFICATION
            } else {
                ErrorCategory.NONE
            },
            actionName = "PRESERVE_${detected.name}"
        )
    }

    private fun isProhibitedReelSurface(
        classification: InstagramClassification,
        preferences: InstagramPreferences
    ): Boolean {
        val state = classification.detectedState
        if (state == InstagramState.INSTAGRAM_REEL_RESTRICTED) return true
        if (state != InstagramState.INSTAGRAM_REELS_FEED &&
            state != InstagramState.INSTAGRAM_REELS_VIEWER
        ) {
            return false
        }
        return when (classification.reelsSurfaceCategory) {
            ReelsSurfaceCategory.DEDICATED_REELS_TAB_OR_FEED,
            ReelsSurfaceCategory.REELS_VIEWER_DISCOVERY -> preferences.blockReels
            ReelsSurfaceCategory.REELS_RECOMMENDATIONS_OR_BLEND ->
                preferences.blockReelsRecommendations || preferences.blockReels
            ReelsSurfaceCategory.REELS_FRIENDS_SURFACE ->
                preferences.blockReelsFriends || preferences.blockReels
            ReelsSurfaceCategory.DM_SHARED_REEL,
            ReelsSurfaceCategory.NONE -> false
        }
    }

    private fun recoverToDmOrExit(reason: String, actionLabel: String): InstagramRestrictionOutput {
        return if (recoveryBackAttempts < MAX_RECOVERY_BACK_ATTEMPTS) {
            recoveryBackAttempts += 1
            InstagramRestrictionOutput(
                nextState = InstagramState.INSTAGRAM_RECOVERING,
                action = ActionCommand.GlobalBack(reason),
                recoveryOutcome = OperationOutcome.PENDING,
                errorCategory = ErrorCategory.NONE,
                actionName = actionLabel
            )
        } else {
            recoveryBackAttempts = 0
            softExit(ErrorCategory.RECOVERY_FAILED_SOFT_EXIT, "${actionLabel}_ESCALATED_EXIT")
        }
    }

    private fun softExit(errorCategory: ErrorCategory, actionName: String): InstagramRestrictionOutput {
        dmAccessManager.expireToken()
        recoveryBackAttempts = 0
        return InstagramRestrictionOutput(
            nextState = InstagramState.INSTAGRAM_EXITING,
            action = ActionCommand.GlobalHome("IG_$actionName"),
            recoveryOutcome = if (errorCategory == ErrorCategory.RECOVERY_FAILED_SOFT_EXIT) {
                OperationOutcome.FAILED
            } else {
                OperationOutcome.IDLE
            },
            errorCategory = errorCategory,
            actionName = actionName
        )
    }

    fun resetRecovery() {
        recoveryBackAttempts = 0
    }

    companion object {
        private const val MAX_RECOVERY_BACK_ATTEMPTS = 2
    }
}
