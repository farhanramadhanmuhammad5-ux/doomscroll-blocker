package com.tiktokinboxguard.app.tiktok

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.ScrollTransitionType
import com.tiktokinboxguard.app.domain.SessionStateManager

enum class DmPostDecision {
    NOT_IN_DM_POST,
    AUTHORIZED_NEW_SESSION,
    AUTHORIZED_CONTINUING,
    UNAUTHORIZED_ORIGIN,
    TRANSITION_BLOCKED_RECOVER
}

class TikTokDMAccessManager(
    private val sessionStateManager: SessionStateManager
) {
    fun evaluate(
        previousState: TikTokState,
        classification: TikTokClassification,
        snapshot: AccessibilityEventSnapshot,
        allowSingleDmPost: Boolean,
        blockVerticalNavigation: Boolean
    ): DmPostDecision {
        val state = classification.detectedState

        if (state == TikTokState.DM_CONVERSATION || state == TikTokState.INBOX) {
            sessionStateManager.invalidateTikTokPostToken()
            return DmPostDecision.NOT_IN_DM_POST
        }

        if (state != TikTokState.DM_SHARED_POST) {
            if (state != TikTokState.RECOVERING) {
                sessionStateManager.invalidateTikTokPostToken()
            }
            return DmPostDecision.NOT_IN_DM_POST
        }

        if (!allowSingleDmPost) {
            sessionStateManager.invalidateTikTokPostToken()
            return DmPostDecision.UNAUTHORIZED_ORIGIN
        }

        val existingToken = sessionStateManager.currentTikTokToken()
        if (existingToken == null) {
            return if (previousState == TikTokState.DM_CONVERSATION) {
                sessionStateManager.issueTikTokPostToken(
                    originStateName = TikTokState.DM_CONVERSATION.name,
                    contentFingerprint = snapshot.contentFingerprint
                )
                DmPostDecision.AUTHORIZED_NEW_SESSION
            } else {
                DmPostDecision.UNAUTHORIZED_ORIGIN
            }
        }

        if (!blockVerticalNavigation) {
            return DmPostDecision.AUTHORIZED_CONTINUING
        }

        if (classification.isCommentOrCaptionSheetOpen ||
            classification.scrollTransitionType == ScrollTransitionType.COMMENT_OR_CAPTION_SCROLL ||
            classification.scrollTransitionType == ScrollTransitionType.HORIZONTAL_SWIPE
        ) {
            return DmPostDecision.AUTHORIZED_CONTINUING
        }

        val fingerprintChanged = snapshot.contentFingerprint.isNotEmpty() &&
            existingToken.contentFingerprint.isNotEmpty() &&
            snapshot.contentFingerprint != existingToken.contentFingerprint

        val verticalTransitionDetected =
            classification.scrollTransitionType == ScrollTransitionType.VERTICAL_CONTENT_TRANSITION

        if (verticalTransitionDetected || fingerprintChanged) {
            sessionStateManager.invalidateTikTokPostToken()
            return DmPostDecision.TRANSITION_BLOCKED_RECOVER
        }

        return DmPostDecision.AUTHORIZED_CONTINUING
    }

    fun hasActiveToken(): Boolean = sessionStateManager.currentTikTokToken() != null

    fun expireToken() {
        sessionStateManager.invalidateTikTokPostToken()
    }
}
