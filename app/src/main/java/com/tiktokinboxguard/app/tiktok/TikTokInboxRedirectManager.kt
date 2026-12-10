package com.tiktokinboxguard.app.tiktok

import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.OperationOutcome

data class InboxRedirectDecision(
    val action: ActionCommand,
    val outcome: OperationOutcome,
    val errorCategory: ErrorCategory = ErrorCategory.NONE,
    val redirectCompleted: Boolean = false
)

class TikTokInboxRedirectManager(
    private val maxRedirectAttempts: Int = 3,
    private val attemptDebounceMs: Long = 600L
) {
    private var attemptsInCurrentSession: Int = 0
    private var lastAttemptTimestampMs: Long = 0L
    private var sessionRedirectVerified: Boolean = false
    private var lastRedirectSessionId: Long = -1L

    fun resetForSession(sessionId: Long) {
        if (lastRedirectSessionId != sessionId) {
            lastRedirectSessionId = sessionId
            attemptsInCurrentSession = 0
            lastAttemptTimestampMs = 0L
            sessionRedirectVerified = false
        }
    }

    fun evaluate(
        sessionId: Long,
        classifiedState: TikTokState,
        verifiedInboxNodeId: Int?,
        nowMs: Long
    ): InboxRedirectDecision {
        resetForSession(sessionId)

        if (classifiedState == TikTokState.INBOX) {
            sessionRedirectVerified = true
            attemptsInCurrentSession = 0
            return InboxRedirectDecision(
                action = ActionCommand.None,
                outcome = OperationOutcome.SUCCESS,
                redirectCompleted = true
            )
        }

        if (sessionRedirectVerified) {
            return InboxRedirectDecision(
                action = ActionCommand.None,
                outcome = OperationOutcome.SUCCESS,
                redirectCompleted = true
            )
        }

        if (verifiedInboxNodeId != null) {
            if (attemptsInCurrentSession >= maxRedirectAttempts) {
                return InboxRedirectDecision(
                    action = ActionCommand.None,
                    outcome = OperationOutcome.UNVERIFIED,
                    errorCategory = ErrorCategory.REDIRECT_VERIFICATION_FAILED
                )
            }
            if (nowMs - lastAttemptTimestampMs < attemptDebounceMs) {
                return InboxRedirectDecision(
                    action = ActionCommand.None,
                    outcome = OperationOutcome.PENDING
                )
            }
            attemptsInCurrentSession += 1
            lastAttemptTimestampMs = nowMs
            return InboxRedirectDecision(
                action = ActionCommand.ClickNode(
                    nodeId = verifiedInboxNodeId,
                    reason = "TIKTOK_VERIFIED_INBOX_REDIRECT"
                ),
                outcome = OperationOutcome.PENDING
            )
        }

        if (classifiedState == TikTokState.TIKTOK_LAUNCHING || classifiedState == TikTokState.UNKNOWN) {
            if (attemptsInCurrentSession >= maxRedirectAttempts) {
                return InboxRedirectDecision(
                    action = ActionCommand.None,
                    outcome = OperationOutcome.UNVERIFIED,
                    errorCategory = ErrorCategory.INBOX_TARGET_NOT_FOUND
                )
            }
            return InboxRedirectDecision(
                action = ActionCommand.None,
                outcome = OperationOutcome.PENDING
            )
        }

        return InboxRedirectDecision(
            action = ActionCommand.None,
            outcome = OperationOutcome.UNVERIFIED,
            errorCategory = ErrorCategory.INBOX_TARGET_NOT_FOUND
        )
    }

    fun isRedirectVerified(): Boolean = sessionRedirectVerified
}
