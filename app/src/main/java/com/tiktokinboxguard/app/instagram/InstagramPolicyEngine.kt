package com.tiktokinboxguard.app.instagram

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.InstagramPreferences
import com.tiktokinboxguard.app.data.OperationOutcome
import com.tiktokinboxguard.app.domain.NavigationController
import com.tiktokinboxguard.app.domain.PackageConstants
import com.tiktokinboxguard.app.domain.SessionStateManager

data class InstagramPolicyResult(
    val currentState: InstagramState,
    val previousState: InstagramState,
    val navigationOrigin: InstagramState,
    val action: ActionCommand,
    val recoveryOutcome: OperationOutcome,
    val errorCategory: ErrorCategory,
    val dmTokenActive: Boolean,
    val actionName: String
)

class InstagramPolicyEngine(
    private val sessionStateManager: SessionStateManager,
    private val classifier: InstagramPageClassifier = InstagramPageClassifier(),
    private val reelSessionManager: InstagramReelSessionManager = InstagramReelSessionManager(sessionStateManager),
    private val dmAccessManager: InstagramDMAccessManager = InstagramDMAccessManager(reelSessionManager),
    private val restrictionManager: InstagramReelsRestrictionManager = InstagramReelsRestrictionManager(dmAccessManager),
    private val navigationController: NavigationController = NavigationController()
) {
    private var currentState: InstagramState = InstagramState.INSTAGRAM_UNKNOWN
    private var previousState: InstagramState = InstagramState.INSTAGRAM_UNKNOWN
    private var navigationOrigin: InstagramState = InstagramState.INSTAGRAM_UNKNOWN

    fun onSessionEntered(): Long {
        val sessionId = sessionStateManager.startNewInstagramSession()
        restrictionManager.resetRecovery()
        navigationController.reset()
        previousState = currentState
        currentState = InstagramState.INSTAGRAM_LAUNCHING
        navigationOrigin = InstagramState.INSTAGRAM_LAUNCHING
        return sessionId
    }

    fun onSessionLeft() {
        dmAccessManager.expireToken()
        restrictionManager.resetRecovery()
        previousState = currentState
        currentState = InstagramState.INSTAGRAM_UNKNOWN
    }

    fun processEvent(
        snapshot: AccessibilityEventSnapshot,
        preferences: InstagramPreferences,
        isNewSession: Boolean
    ): InstagramPolicyResult {
        require(snapshot.packageName == PackageConstants.INSTAGRAM_PACKAGE) {
            "InstagramPolicyEngine cannot process package: ${snapshot.packageName}"
        }

        if (isNewSession || sessionStateManager.currentInstagramSessionId() == 0L) {
            onSessionEntered()
        }

        val classification = classifier.classify(snapshot, currentState)
        val output = restrictionManager.evaluate(
            currentState = currentState,
            classification = classification,
            snapshot = snapshot,
            preferences = preferences
        )

        val gatedAction = if (navigationController.canExecute(output.action, snapshot.timestampMs)) {
            output.action
        } else {
            ActionCommand.None
        }

        if (output.nextState != currentState) {
            previousState = currentState
            if (currentState == InstagramState.INSTAGRAM_DM_CONVERSATION ||
                currentState == InstagramState.INSTAGRAM_DM_INBOX ||
                currentState == InstagramState.INSTAGRAM_HOME_FEED ||
                currentState == InstagramState.INSTAGRAM_EXPLORE ||
                currentState == InstagramState.INSTAGRAM_SEARCH
            ) {
                navigationOrigin = currentState
            }
            currentState = output.nextState
        }

        return InstagramPolicyResult(
            currentState = currentState,
            previousState = previousState,
            navigationOrigin = navigationOrigin,
            action = gatedAction,
            recoveryOutcome = output.recoveryOutcome,
            errorCategory = output.errorCategory,
            dmTokenActive = dmAccessManager.hasActiveToken(),
            actionName = if (gatedAction == output.action) output.actionName else "${output.actionName}_DEBOUNCED"
        )
    }

    fun getCurrentState(): InstagramState = currentState
    fun getPreviousState(): InstagramState = previousState
    fun getNavigationOrigin(): InstagramState = navigationOrigin
}
