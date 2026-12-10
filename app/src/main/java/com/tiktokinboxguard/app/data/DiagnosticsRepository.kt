package com.tiktokinboxguard.app.data

import com.tiktokinboxguard.app.instagram.InstagramState
import com.tiktokinboxguard.app.tiktok.TikTokState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class OperationOutcome {
    IDLE,
    PENDING,
    SUCCESS,
    UNVERIFIED,
    FAILED,
    SKIPPED
}

enum class ErrorCategory {
    NONE,
    SERVICE_DISCONNECTED,
    NULL_ROOT_WINDOW,
    INBOX_TARGET_NOT_FOUND,
    REDIRECT_VERIFICATION_FAILED,
    RECOVERY_FAILED_SOFT_EXIT,
    LOW_CONFIDENCE_CLASSIFICATION,
    EVENT_PROCESSING_EXCEPTION
}

enum class EngineType {
    SYSTEM,
    TIKTOK,
    INSTAGRAM
}

data class SanitizedDiagnosticEntry(
    val timestampMs: Long,
    val engine: EngineType,
    val stateName: String,
    val actionName: String,
    val outcome: OperationOutcome,
    val errorCategory: ErrorCategory = ErrorCategory.NONE
)

data class DiagnosticsSnapshot(
    val serviceConnected: Boolean = false,
    val lastServiceConnectionTimeMs: Long? = null,
    val lastActiveTargetPackage: String? = null,
    val eventsProcessedCount: Long = 0L,
    val tikTokState: TikTokState = TikTokState.UNKNOWN,
    val tikTokLastPageCategory: String = TikTokState.UNKNOWN.name,
    val tikTokRedirectOutcome: OperationOutcome = OperationOutcome.IDLE,
    val tikTokRecoveryOutcome: OperationOutcome = OperationOutcome.IDLE,
    val tikTokErrorCategory: ErrorCategory = ErrorCategory.NONE,
    val tikTokDmTokenActive: Boolean = false,
    val instagramState: InstagramState = InstagramState.INSTAGRAM_UNKNOWN,
    val instagramLastPageCategory: String = InstagramState.INSTAGRAM_UNKNOWN.name,
    val instagramRecoveryOutcome: OperationOutcome = OperationOutcome.IDLE,
    val instagramErrorCategory: ErrorCategory = ErrorCategory.NONE,
    val instagramDmTokenActive: Boolean = false,
    val sanitizedTimeline: List<SanitizedDiagnosticEntry> = emptyList()
)

class DiagnosticsRepository {
    private val _snapshot = MutableStateFlow(DiagnosticsSnapshot())
    val snapshot: StateFlow<DiagnosticsSnapshot> = _snapshot.asStateFlow()

    fun updateServiceConnection(connected: Boolean, timestampMs: Long = System.currentTimeMillis()) {
        _snapshot.update { current ->
            current.copy(
                serviceConnected = connected,
                lastServiceConnectionTimeMs = if (connected) timestampMs else current.lastServiceConnectionTimeMs,
                tikTokErrorCategory = if (!connected) ErrorCategory.SERVICE_DISCONNECTED else current.tikTokErrorCategory,
                instagramErrorCategory = if (!connected) ErrorCategory.SERVICE_DISCONNECTED else current.instagramErrorCategory
            )
        }
    }

    fun recordTikTokUpdate(
        state: TikTokState,
        pageCategory: String,
        redirectOutcome: OperationOutcome,
        recoveryOutcome: OperationOutcome,
        errorCategory: ErrorCategory,
        dmTokenActive: Boolean,
        actionName: String,
        recordTimeline: Boolean,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        _snapshot.update { current ->
            val shouldAppend = recordTimeline && (
                current.tikTokState != state ||
                    actionName != "NONE" ||
                    errorCategory != ErrorCategory.NONE
                )
            val updatedTimeline = if (shouldAppend) {
                (listOf(
                    SanitizedDiagnosticEntry(
                        timestampMs = timestampMs,
                        engine = EngineType.TIKTOK,
                        stateName = state.name,
                        actionName = actionName,
                        outcome = when {
                            recoveryOutcome != OperationOutcome.IDLE -> recoveryOutcome
                            redirectOutcome != OperationOutcome.IDLE -> redirectOutcome
                            else -> OperationOutcome.SUCCESS
                        },
                        errorCategory = errorCategory
                    )
                ) + current.sanitizedTimeline).take(MAX_TIMELINE_ENTRIES)
            } else {
                current.sanitizedTimeline
            }

            current.copy(
                lastActiveTargetPackage = com.tiktokinboxguard.app.domain.PackageConstants.TIKTOK_PACKAGE,
                eventsProcessedCount = current.eventsProcessedCount + 1,
                tikTokState = state,
                tikTokLastPageCategory = pageCategory,
                tikTokRedirectOutcome = redirectOutcome,
                tikTokRecoveryOutcome = recoveryOutcome,
                tikTokErrorCategory = errorCategory,
                tikTokDmTokenActive = dmTokenActive,
                sanitizedTimeline = updatedTimeline
            )
        }
    }

    fun recordInstagramUpdate(
        state: InstagramState,
        pageCategory: String,
        recoveryOutcome: OperationOutcome,
        errorCategory: ErrorCategory,
        dmTokenActive: Boolean,
        actionName: String,
        recordTimeline: Boolean,
        timestampMs: Long = System.currentTimeMillis()
    ) {
        _snapshot.update { current ->
            val shouldAppend = recordTimeline && (
                current.instagramState != state ||
                    actionName != "NONE" ||
                    errorCategory != ErrorCategory.NONE
                )
            val updatedTimeline = if (shouldAppend) {
                (listOf(
                    SanitizedDiagnosticEntry(
                        timestampMs = timestampMs,
                        engine = EngineType.INSTAGRAM,
                        stateName = state.name,
                        actionName = actionName,
                        outcome = if (recoveryOutcome != OperationOutcome.IDLE) recoveryOutcome else OperationOutcome.SUCCESS,
                        errorCategory = errorCategory
                    )
                ) + current.sanitizedTimeline).take(MAX_TIMELINE_ENTRIES)
            } else {
                current.sanitizedTimeline
            }

            current.copy(
                lastActiveTargetPackage = com.tiktokinboxguard.app.domain.PackageConstants.INSTAGRAM_PACKAGE,
                eventsProcessedCount = current.eventsProcessedCount + 1,
                instagramState = state,
                instagramLastPageCategory = pageCategory,
                instagramRecoveryOutcome = recoveryOutcome,
                instagramErrorCategory = errorCategory,
                instagramDmTokenActive = dmTokenActive,
                sanitizedTimeline = updatedTimeline
            )
        }
    }

    fun clearSessionTelemetry() {
        _snapshot.update { current ->
            current.copy(
                eventsProcessedCount = 0L,
                tikTokRedirectOutcome = OperationOutcome.IDLE,
                tikTokRecoveryOutcome = OperationOutcome.IDLE,
                tikTokErrorCategory = ErrorCategory.NONE,
                instagramRecoveryOutcome = OperationOutcome.IDLE,
                instagramErrorCategory = ErrorCategory.NONE,
                sanitizedTimeline = emptyList()
            )
        }
    }

    companion object {
        private const val MAX_TIMELINE_ENTRIES = 25
    }
}
