package com.tiktokinboxguard.app.domain

import com.tiktokinboxguard.app.accessibility.AccessibilityEventSnapshot
import com.tiktokinboxguard.app.accessibility.ActionCommand
import com.tiktokinboxguard.app.data.AppPreferences
import com.tiktokinboxguard.app.data.ErrorCategory
import com.tiktokinboxguard.app.instagram.InstagramPolicyEngine
import com.tiktokinboxguard.app.instagram.InstagramPolicyResult
import com.tiktokinboxguard.app.tiktok.TikTokPolicyEngine
import com.tiktokinboxguard.app.tiktok.TikTokPolicyResult

sealed class RoutedPolicyOutcome {
    data object IgnoredPackage : RoutedPolicyOutcome()
    data class TikTok(val result: TikTokPolicyResult) : RoutedPolicyOutcome()
    data class Instagram(val result: InstagramPolicyResult) : RoutedPolicyOutcome()
    data class EngineFailure(
        val packageName: String,
        val errorCategory: ErrorCategory = ErrorCategory.EVENT_PROCESSING_EXCEPTION
    ) : RoutedPolicyOutcome()
}

class AccessibilityEventRouter(
    private val sessionStateManager: SessionStateManager,
    private val tikTokPolicyEngine: TikTokPolicyEngine,
    private val instagramPolicyEngine: InstagramPolicyEngine
) {
    private var lastForegroundPackage: String? = null

    fun route(
        snapshot: AccessibilityEventSnapshot,
        preferences: AppPreferences
    ): RoutedPolicyOutcome {
        val pkg = snapshot.packageName

        val switchedPackage = lastForegroundPackage != null &&
            !(PackageConstants.isTikTokPackage(lastForegroundPackage) && PackageConstants.isTikTokPackage(pkg)) &&
            lastForegroundPackage != pkg
        if (switchedPackage) {
            if (PackageConstants.isTikTokPackage(lastForegroundPackage)) {
                tikTokPolicyEngine.onSessionLeft()
            } else if (PackageConstants.isInstagramPackage(lastForegroundPackage)) {
                instagramPolicyEngine.onSessionLeft()
            }
            sessionStateManager.onPackageFocused(pkg)
        }

        val isNewTargetSession = if (PackageConstants.isTikTokPackage(pkg)) {
            !PackageConstants.isTikTokPackage(lastForegroundPackage)
        } else {
            lastForegroundPackage != pkg
        }

        if (PackageConstants.isTikTokPackage(pkg)) {
            lastForegroundPackage = pkg
            return try {
                val result = tikTokPolicyEngine.processEvent(
                    snapshot = snapshot,
                    preferences = preferences.tiktok,
                    isNewSession = isNewTargetSession
                )
                RoutedPolicyOutcome.TikTok(result)
            } catch (_: Exception) {
                tikTokPolicyEngine.onSessionLeft()
                RoutedPolicyOutcome.EngineFailure(pkg)
            }
        }

        if (pkg == PackageConstants.INSTAGRAM_PACKAGE) {
            lastForegroundPackage = pkg
            return try {
                val result = instagramPolicyEngine.processEvent(
                    snapshot = snapshot,
                    preferences = preferences.instagram,
                    isNewSession = isNewTargetSession
                )
                RoutedPolicyOutcome.Instagram(result)
            } catch (_: Exception) {
                instagramPolicyEngine.onSessionLeft()
                RoutedPolicyOutcome.EngineFailure(pkg)
            }
        }

        lastForegroundPackage = pkg
        sessionStateManager.onPackageFocused(pkg)
        return RoutedPolicyOutcome.IgnoredPackage
    }

    fun onServiceDisconnected() {
        lastForegroundPackage = null
        tikTokPolicyEngine.onSessionLeft()
        instagramPolicyEngine.onSessionLeft()
        sessionStateManager.invalidateAll()
    }

    fun getLastForegroundPackage(): String? = lastForegroundPackage
}
