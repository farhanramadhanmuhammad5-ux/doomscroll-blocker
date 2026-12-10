package com.tiktokinboxguard.app.data

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.tiktokinboxguard.app.accessibility.UnifiedAccessibilityService
import com.tiktokinboxguard.app.domain.PackageConstants

data class SystemEnvironmentStatus(
    val tikTokInstalled: Boolean,
    val detectedTikTokPackage: String? = null,
    val instagramInstalled: Boolean,
    val accessibilityEnabledInSettings: Boolean,
    val accessibilityServiceBound: Boolean
)

class PackageStatusChecker(
    private val context: Context
) {
    fun getEnvironmentStatus(isServiceBound: Boolean): SystemEnvironmentStatus {
        val detectedTikTok = PackageConstants.TIKTOK_PACKAGES.firstOrNull { isPackageInstalled(it) }
        return SystemEnvironmentStatus(
            tikTokInstalled = detectedTikTok != null,
            detectedTikTokPackage = detectedTikTok,
            instagramInstalled = isPackageInstalled(PackageConstants.INSTAGRAM_PACKAGE),
            accessibilityEnabledInSettings = isAccessibilityServiceEnabled(),
            accessibilityServiceBound = isServiceBound
        )
    }

    fun isPackageInstalled(packageName: String): Boolean {
        return try {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = ComponentName(context, UnifiedAccessibilityService::class.java)
        val accessibilityManager =
            context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        val enabledServices = accessibilityManager?.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        ).orEmpty()

        val matchedInManager = enabledServices.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
            serviceInfo.packageName == expectedComponent.packageName &&
                serviceInfo.name == expectedComponent.className
        }
        if (matchedInManager) return true

        val enabledSetting = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull().orEmpty()

        val flattened = expectedComponent.flattenToString()
        val shortFlattened = expectedComponent.flattenToShortString()
        return enabledSetting.split(':')
            .any { it.equals(flattened, ignoreCase = true) || it.equals(shortFlattened, ignoreCase = true) }
    }
}
