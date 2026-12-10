package com.tiktokinboxguard.app

import android.app.Application
import android.content.Context
import com.tiktokinboxguard.app.accessibility.AccessibilityEventProcessor
import com.tiktokinboxguard.app.data.DiagnosticsRepository
import com.tiktokinboxguard.app.data.PackageStatusChecker
import com.tiktokinboxguard.app.data.SettingsDataStore
import com.tiktokinboxguard.app.domain.AccessibilityEventRouter
import com.tiktokinboxguard.app.domain.RestrictionCoordinator
import com.tiktokinboxguard.app.domain.SessionStateManager
import com.tiktokinboxguard.app.instagram.InstagramPolicyEngine
import com.tiktokinboxguard.app.tiktok.TikTokPolicyEngine

class AppContainer(context: Context) {
    val settingsDataStore = SettingsDataStore(context)
    val diagnosticsRepository = DiagnosticsRepository()
    val packageStatusChecker = PackageStatusChecker(context)
    val sessionStateManager = SessionStateManager()
    val tikTokPolicyEngine = TikTokPolicyEngine(sessionStateManager)
    val instagramPolicyEngine = InstagramPolicyEngine(sessionStateManager)
    val eventRouter = AccessibilityEventRouter(
        sessionStateManager = sessionStateManager,
        tikTokPolicyEngine = tikTokPolicyEngine,
        instagramPolicyEngine = instagramPolicyEngine
    )
    val restrictionCoordinator = RestrictionCoordinator(
        router = eventRouter,
        diagnosticsRepository = diagnosticsRepository
    )
    val eventProcessor = AccessibilityEventProcessor(restrictionCoordinator)
}

class GuardApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
