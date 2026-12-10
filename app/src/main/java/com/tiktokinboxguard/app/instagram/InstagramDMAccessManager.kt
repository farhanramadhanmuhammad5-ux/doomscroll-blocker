package com.tiktokinboxguard.app.instagram

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.ScrollTransitionType
import com.tiktokinboxguard.app.domain.InstagramReelToken
import com.tiktokinboxguard.app.domain.SessionStateManager

enum class DmReelDecision {
    NOT_IN_DM_REEL,
    AUTHORIZED_NEW_SESSION,
    AUTHORIZED_CONTINUING,
    UNAUTHORIZED_ORIGIN,
    TRANSITION_BLOCKED_RECOVER
}

class InstagramReelSessionManager(
    private val sessionStateManager: SessionStateManager
) {
    fun currentToken(): InstagramReelToken? = sessionStateManager.currentInstagramToken()

    fun issueToken(originState: InstagramState, contentFingerprint: String): InstagramReelToken {
        return sessionStateManager.issueInstagramReelToken(
            originStateName = originState.name,
            contentFingerprint = contentFingerprint
        )
    }

    fun expireToken() {
        sessionStateManager.invalidateInstagramReelToken()
    }
}

class InstagramDMAccessManager(
    private val reelSessionManager: InstagramReelSessionManager
) {
    fun evaluate(
        previousState: InstagramState,
        classification: InstagramClassification,
        snapshot: AccessibilityEventSnapshot,
        allowSingleDmReel: Boolean,
        blockVerticalNavigation: Boolean
    ): DmReelDecision {
        val state = classification.detectedState

        if (state == InstagramState.INSTAGRAM_DM_CONVERSATION || state == InstagramState.INSTAGRAM_DM_INBOX) {
            reelSessionManager.expireToken()
            return DmReelDecision.NOT_IN_DM_REEL
        }

        if (state != InstagramState.INSTAGRAM_DM_SHARED_REEL) {
            if (state != InstagramState.INSTAGRAM_RECOVERING) {
                reelSessionManager.expireToken()
            }
            return DmReelDecision.NOT_IN_DM_REEL
        }

        if (!allowSingleDmReel) {
            reelSessionManager.expireToken()
            return DmReelDecision.UNAUTHORIZED_ORIGIN
        }

        val existingToken = reelSessionManager.currentToken()
        if (existingToken == null) {
            return if (previousState == InstagramState.INSTAGRAM_DM_CONVERSATION) {
                reelSessionManager.issueToken(
                    originState = InstagramState.INSTAGRAM_DM_CONVERSATION,
                    contentFingerprint = snapshot.contentFingerprint
                )
                DmReelDecision.AUTHORIZED_NEW_SESSION
            } else {
                DmReelDecision.UNAUTHORIZED_ORIGIN
            }
        }

        if (!blockVerticalNavigation) {
            return DmReelDecision.AUTHORIZED_CONTINUING
        }

        if (classification.isCommentOrCaptionSheetOpen ||
            classification.scrollTransitionType == ScrollTransitionType.COMMENT_OR_CAPTION_SCROLL ||
            classification.scrollTransitionType == ScrollTransitionType.HORIZONTAL_SWIPE
        ) {
            return DmReelDecision.AUTHORIZED_CONTINUING
        }

        val fingerprintChanged = snapshot.contentFingerprint.isNotEmpty() &&
            existingToken.contentFingerprint.isNotEmpty() &&
            snapshot.contentFingerprint != existingToken.contentFingerprint

        val verticalTransition =
            classification.scrollTransitionType == ScrollTransitionType.VERTICAL_CONTENT_TRANSITION

        if (verticalTransition || fingerprintChanged) {
            reelSessionManager.expireToken()
            return DmReelDecision.TRANSITION_BLOCKED_RECOVER
        }

        return DmReelDecision.AUTHORIZED_CONTINUING
    }

    fun hasActiveToken(): Boolean = reelSessionManager.currentToken() != null

    fun expireToken() {
        reelSessionManager.expireToken()
    }
}
