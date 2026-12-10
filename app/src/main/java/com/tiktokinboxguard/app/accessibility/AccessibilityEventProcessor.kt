package com.tiktokinboxguard.app.accessibility

import com.tiktokinboxguard.app.data.AppPreferences
import com.tiktokinboxguard.app.domain.PackageConstants
import com.tiktokinboxguard.app.domain.RestrictionCoordinator

class AccessibilityEventProcessor(
    private val restrictionCoordinator: RestrictionCoordinator,
    private val contentChangeDebounceMs: Long = 80L
) {
    private var lastContentEventTimestampMs: Long = 0L
    private var lastPackageSeen: String? = null

    fun shouldProcessPackage(packageName: String?): Boolean {
        return packageName == PackageConstants.TIKTOK_PACKAGE ||
            packageName == PackageConstants.INSTAGRAM_PACKAGE
    }

    fun shouldDebounce(
        packageName: String,
        eventType: AccessibilityEventType,
        timestampMs: Long
    ): Boolean {
        if (packageName != lastPackageSeen) {
            lastPackageSeen = packageName
            lastContentEventTimestampMs = if (eventType == AccessibilityEventType.WINDOW_CONTENT_CHANGED) {
                timestampMs
            } else {
                0L
            }
            return false
        }
        if (eventType == AccessibilityEventType.WINDOW_CONTENT_CHANGED) {
            if (timestampMs - lastContentEventTimestampMs < contentChangeDebounceMs) {
                return true
            }
            lastContentEventTimestampMs = timestampMs
        }
        return false
    }

    fun processSnapshot(
        snapshot: AccessibilityEventSnapshot,
        preferences: AppPreferences
    ): ActionCommand {
        if (!shouldProcessPackage(snapshot.packageName)) {
            if (lastPackageSeen != snapshot.packageName) {
                lastPackageSeen = snapshot.packageName
                return restrictionCoordinator.handleEvent(snapshot, preferences)
            }
            return ActionCommand.None
        }

        if (shouldDebounce(snapshot.packageName, snapshot.eventType, snapshot.timestampMs)) {
            return ActionCommand.None
        }

        return restrictionCoordinator.handleEvent(snapshot, preferences)
    }

    fun reset() {
        lastContentEventTimestampMs = 0L
        lastPackageSeen = null
    }
}
