package com.tiktokinboxguard.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.tiktokinboxguard.app.GuardApplication
import com.tiktokinboxguard.app.data.AppPreferences
import com.tiktokinboxguard.app.domain.PackageConstants
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class UnifiedAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val nodeInspector = AccessibilityNodeInspector()

    @Volatile
    private var latestPreferences: AppPreferences = AppPreferences()

    private val appContainer by lazy {
        (application as GuardApplication).container
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        appContainer.restrictionCoordinator.onServiceConnected()
        serviceScope.launch {
            appContainer.settingsDataStore.preferencesFlow.collectLatest { prefs ->
                latestPreferences = prefs
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return

        val prefs = latestPreferences
        if (pkg !in PackageConstants.SUPPORTED_PACKAGES) {
            appContainer.eventProcessor.processSnapshot(
                snapshot = AccessibilityEventSnapshot(
                    packageName = pkg,
                    eventType = AccessibilityEventType.WINDOW_STATE_CHANGED,
                    timestampMs = System.currentTimeMillis(),
                    rootAvailable = false
                ),
                preferences = prefs
            )
            return
        }

        val nowMs = System.currentTimeMillis()
        val inspection = try {
            nodeInspector.inspect(
                event = event,
                rootNode = rootInActiveWindow,
                timestampMs = nowMs
            )
        } catch (_: Exception) {
            return
        }

        val command = appContainer.eventProcessor.processSnapshot(
            snapshot = inspection.snapshot,
            preferences = prefs
        )

        executeCommand(command, inspection.clickableNodeMap)
    }

    private fun executeCommand(
        command: ActionCommand,
        clickableNodeMap: Map<Int, AccessibilityNodeInfo>
    ) {
        when (command) {
            ActionCommand.None -> Unit
            is ActionCommand.ClickNode -> {
                val targetNode = clickableNodeMap[command.nodeId] ?: return
                runCatching {
                    targetNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }
            is ActionCommand.GlobalBack -> {
                runCatching {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
            is ActionCommand.GlobalHome -> {
                runCatching {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                }
            }
        }
    }

    override fun onInterrupt() {
        appContainer.eventProcessor.reset()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        appContainer.restrictionCoordinator.onServiceDisconnected()
        appContainer.eventProcessor.reset()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        appContainer.restrictionCoordinator.onServiceDisconnected()
        serviceScope.cancel()
        super.onDestroy()
    }
}
