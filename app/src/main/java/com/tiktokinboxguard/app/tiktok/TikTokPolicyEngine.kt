package com.tiktokinboxguard.app.tiktok

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.OperationOutcome
import com.tiktokinboxguard.app.data.TikTokPreferences
import com.tiktokinboxguard.app.domain.NavigationController
import com.tiktokinboxguard.app.domain.PackageConstants
import com.tiktokinboxguard.app.domain.SessionStateManager

data class TikTokPolicyResult(
    val currentState: TikTokState,
    val previousState: TikTokState,
    val navigationOrigin: TikTokState,
    val action: ActionCommand,
    val redirectOutcome: OperationOutcome,
    val recoveryOutcome: OperationOutcome,
    val errorCategory: ErrorCategory,
    val dmTokenActive: Boolean,
    val actionName: String
)

class TikTokPolicyEngine(
    private val sessionStateManager: SessionStateManager,
    private val classifier: TikTokPageClassifier = TikTokPageClassifier(),
    private val redirectManager: TikTokInboxRedirectManager = TikTokInboxRedirectManager(),
    private val dmAccessManager: TikTokDMAccessManager = TikTokDMAccessManager(sessionStateManager),
    private val storyAccessManager: TikTokStoryAccessManager = TikTokStoryAccessManager(),
    private val restrictionManager: TikTokRestrictionManager = TikTokRestrictionManager(
        redirectManager = redirectManager,
        dmAccessManager = dmAccessManager,
        storyAccessManager = storyAccessManager
    ),
    private val navigationController: NavigationController = NavigationController()
) {
    private var currentState: TikTokState = TikTokState.UNKNOWN
    private var previousState: TikTokState = TikTokState.UNKNOWN
    private var navigationOrigin: TikTokState = TikTokState.UNKNOWN
    private var lastEventTimestampMs: Long = 0L

    fun onSessionEntered(nowMs: Long): Long {
        val sessionId = sessionStateManager.startNewTikTokSession()
        redirectManager.resetForSession(sessionId)
        restrictionManager.resetRecovery()
        navigationController.reset()
        previousState = currentState
        currentState = TikTokState.TIKTOK_LAUNCHING
        navigationOrigin = TikTokState.TIKTOK_LAUNCHING
        lastEventTimestampMs = nowMs
        return sessionId
    }

    fun onSessionLeft() {
        dmAccessManager.expireToken()
        restrictionManager.resetRecovery()
        previousState = currentState
        currentState = TikTokState.UNKNOWN
    }

    fun processEvent(
        snapshot: AccessibilityEventSnapshot,
        preferences: TikTokPreferences,
        isNewSession: Boolean
    ): TikTokPolicyResult {
        require(snapshot.packageName == PackageConstants.TIKTOK_PACKAGE) {
            "TikTokPolicyEngine cannot process package: ${snapshot.packageName}"
        }

        val sessionId = if (isNewSession || sessionStateManager.currentTikTokSessionId() == 0L) {
            onSessionEntered(snapshot.timestampMs)
        } else {
            sessionStateManager.currentTikTokSessionId()
        }

        val classification = classifier.classify(snapshot, currentState)
        val output = restrictionManager.evaluateWithSnapshot(
            sessionId = sessionId,
            currentState = currentState,
            classification = classification,
            snapshot = snapshot,
            preferences = preferences,
            isNewSession = isNewSession,
            nowMs = snapshot.timestampMs,
            canRedirectToInbox = true
        )

        val gatedAction = if (navigationController.canExecute(output.action, snapshot.timestampMs)) {
            output.action
        } else {
            ActionCommand.None
        }

        if (output.nextState != currentState) {
            previousState = currentState
            if (currentState == TikTokState.DM_CONVERSATION ||
                currentState == TikTokState.STORY_VIEWER ||
                currentState == TikTokState.INBOX
            ) {
                navigationOrigin = currentState
            }
            currentState = output.nextState
        }

        lastEventTimestampMs = snapshot.timestampMs

        return TikTokPolicyResult(
            currentState = currentState,
            previousState = previousState,
            navigationOrigin = navigationOrigin,
            action = gatedAction,
            redirectOutcome = output.redirectOutcome,
            recoveryOutcome = output.recoveryOutcome,
            errorCategory = output.errorCategory,
            dmTokenActive = dmAccessManager.hasActiveToken(),
            actionName = if (gatedAction == output.action) output.actionName else "${output.actionName}_DEBOUNCED"
        )
    }

    fun getCurrentState(): TikTokState = currentState
    fun getPreviousState(): TikTokState = previousState
    fun getNavigationOrigin(): TikTokState = navigationOrigin
}
