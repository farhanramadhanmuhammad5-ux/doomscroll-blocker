package com.tiktokinboxguard.app.domain

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.AppPreferences
import com.tiktokinboxguard.app.data.DiagnosticsRepository
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.data.OperationOutcome

class RestrictionCoordinator(
    private val router: AccessibilityEventRouter,
    private val diagnosticsRepository: DiagnosticsRepository
) {
    fun handleEvent(
        snapshot: AccessibilityEventSnapshot,
        preferences: AppPreferences
    ): ActionCommand {
        return when (val routed = router.route(snapshot, preferences)) {
            is RoutedPolicyOutcome.TikTok -> {
                val r = routed.result
                diagnosticsRepository.recordTikTokUpdate(
                    state = r.currentState,
                    pageCategory = r.currentState.name,
                    redirectOutcome = r.redirectOutcome,
                    recoveryOutcome = r.recoveryOutcome,
                    errorCategory = r.errorCategory,
                    dmTokenActive = r.dmTokenActive,
                    actionName = r.actionName,
                    recordTimeline = preferences.recordDiagnosticTimeline,
                    timestampMs = snapshot.timestampMs
                )
                r.action
            }
            is RoutedPolicyOutcome.Instagram -> {
                val r = routed.result
                diagnosticsRepository.recordInstagramUpdate(
                    state = r.currentState,
                    pageCategory = r.currentState.name,
                    recoveryOutcome = r.recoveryOutcome,
                    errorCategory = r.errorCategory,
                    dmTokenActive = r.dmTokenActive,
                    actionName = r.actionName,
                    recordTimeline = preferences.recordDiagnosticTimeline,
                    timestampMs = snapshot.timestampMs
                )
                r.action
            }
            is RoutedPolicyOutcome.EngineFailure -> {
                if (routed.packageName == PackageConstants.TIKTOK_PACKAGE) {
                    diagnosticsRepository.recordTikTokUpdate(
                        state = com.tiktokinboxguard.app.tiktok.TikTokState.UNKNOWN,
                        pageCategory = "ENGINE_ERROR",
                        redirectOutcome = OperationOutcome.FAILED,
                        recoveryOutcome = OperationOutcome.IDLE,
                        errorCategory = ErrorCategory.EVENT_PROCESSING_EXCEPTION,
                        dmTokenActive = false,
                        actionName = "ISOLATED_FAILURE",
                        recordTimeline = preferences.recordDiagnosticTimeline,
                        timestampMs = snapshot.timestampMs
                    )
                } else if (routed.packageName == PackageConstants.INSTAGRAM_PACKAGE) {
                    diagnosticsRepository.recordInstagramUpdate(
                        state = com.tiktokinboxguard.app.instagram.InstagramState.INSTAGRAM_UNKNOWN,
                        pageCategory = "ENGINE_ERROR",
                        recoveryOutcome = OperationOutcome.FAILED,
                        errorCategory = ErrorCategory.EVENT_PROCESSING_EXCEPTION,
                        dmTokenActive = false,
                        actionName = "ISOLATED_FAILURE",
                        recordTimeline = preferences.recordDiagnosticTimeline,
                        timestampMs = snapshot.timestampMs
                    )
                }
                ActionCommand.None
            }
            RoutedPolicyOutcome.IgnoredPackage -> ActionCommand.None
        }
    }

    fun onServiceConnected(timestampMs: Long = System.currentTimeMillis()) {
        diagnosticsRepository.updateServiceConnection(connected = true, timestampMs = timestampMs)
    }

    fun onServiceDisconnected(timestampMs: Long = System.currentTimeMillis()) {
        router.onServiceDisconnected()
        diagnosticsRepository.updateServiceConnection(connected = false, timestampMs = timestampMs)
    }
}
