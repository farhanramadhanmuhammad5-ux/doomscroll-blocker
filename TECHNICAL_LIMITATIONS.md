# Technical Limitations Report — TikTok Inbox Guard

TikTok Inbox Guard is engineered exclusively with **public, non-privileged Android APIs** (`AccessibilityService`, `AccessibilityNodeInfo`, `performGlobalAction`, `Preferences DataStore`). No root access, Xposed/LSPosed, Frida, APK patching, network/TLS interception, or private APIs are used.

The following technical constraints are inherent to Android's public accessibility framework and must be understood accurately:

## 1. Soft Exit (`GLOBAL_ACTION_HOME`) vs. Process Force-Stop
- Android does not permit third-party apps without system/privileged signatures to call `forceStopPackage()` on other applications.
- When a prohibited screen is positively identified, the app performs `AccessibilityService.performGlobalAction(GLOBAL_ACTION_HOME)` (soft exit) or `GLOBAL_ACTION_BACK` (recovery).
- **Limitation**: A soft exit returns the user to the device home screen; it does not terminate the target app's background process.

## 2. Post-Event Detection vs. Pre-Touch Gesture Interception
- `AccessibilityService` delivers `TYPE_VIEW_SCROLLED`, `TYPE_WINDOW_STATE_CHANGED`, and `TYPE_WINDOW_CONTENT_CHANGED` events **after** the target app begins processing a gesture or layout transition.
- **Limitation**: Android `AccessibilityService` is not a universal pre-touch interception hook. When a user swipes vertically from an authorized DM post or DM Reel toward a second item, the app detects the verified scroll/content transition immediately after it occurs, invalidates the temporary session token, and performs `GLOBAL_ACTION_BACK` (or `GLOBAL_ACTION_HOME` if recovery fails).

## 3. Third-Party UI Hierarchy & Obfuscation Variance
- Both TikTok (`com.zhiliaoapp.musically`) and Instagram (`com.instagram.android`) ship frequent server-driven A/B tests, regional UI variations, and obfuscated or dynamically generated view resource IDs.
- **Limitation**: If a future version of TikTok or Instagram hides navigation labels, removes accessibility descriptions, or alters view hierarchies so that confidence is low:
  - **TikTok Inbox Redirection**: Will NOT click unverified arbitrary controls; reports `UNVERIFIED` / `INBOX_TARGET_NOT_FOUND`.
  - **Instagram Classification**: Fails safe (`INSTAGRAM_UNKNOWN`) to preserve normal messaging, Home Feed, Explore photos, and Profiles rather than falsely blocking legitimate content.

## 4. AccessibilityService Lifecycle & OEM Process Management
- Android and OEM skins (MIUI, ColorOS, OneUI, FuntouchOS) may unbind or stop `AccessibilityService` due to battery optimization, low memory, or app updates.
- **Limitation**: The app cannot silently re-enable itself or prevent the user from disabling it. The Dashboard and Diagnostics screen honestly distinguish between "Enabled in Settings (Reconnecting...)" and "Active & Connected".

## 5. Google Play Eligibility vs. Local APK Distribution
- Local APK installation for personal digital wellbeing use is distinct from Google Play Store distribution.
- Google Play enforces strict review policies for `AccessibilityService` declarations. This project does not claim Google Play Store approval and intentionally avoids `android:isAccessibilityTool="true"`.
