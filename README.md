# TikTok Inbox Guard

Native Android application built with Kotlin, Jetpack Compose, Material 3, Preferences DataStore, and a unified `AccessibilityService` combining two isolated local-first protection engines:

1. **Engine A — TikTok Protection (`com.zhiliaoapp.musically` / `com.ss.android.ugc.trill`)**: Auto-redirects new sessions toward Inbox when the Inbox navigation element is positively verified, blocks For You, Following, Explore, and Search via soft exit (`GLOBAL_ACTION_HOME`), permits one DM-shared post per verified session (blocking vertical navigation to subsequent posts), and preserves Friends' Stories while blocking navigation to linked original posts.
2. **Engine B — Instagram Protection (`com.instagram.android`)**: Blocks Reels discovery surfaces (Reels tab, Reels viewers from Explore/Search, Reels recommendations/Blends, Reels Friends surfaces) while keeping Home Feed, Following Feed, Stories, DMs, Group Chats, Notes, Profiles, Photos, Carousels, and standard non-Reel videos usable. Permits one DM-shared Reel per verified conversation origin and triggers recovery (`GLOBAL_ACTION_BACK` or soft exit) on vertical swipe to another Reel.

---

## Architecture

- **Presentation Layer (`ui/`)**: Material 3 Jetpack Compose UI (`DashboardScreen`, `SettingsScreen`, `PermissionsScreen`, `DiagnosticsScreen`, `AboutScreen`), adaptive `NavigationBar` / `NavigationRail`, System/Light/Dark themes, and English + Bahasa Indonesia (`values` / `values-in`) localization.
- **Domain Layer (`domain/`)**:
  - `AccessibilityEventRouter`: Strict package-name routing (`com.zhiliaoapp.musically` and `com.ss.android.ugc.trill` -> TikTok engine only; `com.instagram.android` -> Instagram engine only; all other apps ignored).
  - `SessionStateManager`: Volatile in-memory single-post and single-Reel tokens—never persisted to disk and never shared across engines.
  - `NavigationController` & `RestrictionCoordinator`: Debounced action gating and sanitized telemetry updates.
- **TikTok Module (`tiktok/`)**: `TikTokPageClassifier`, `TikTokInboxRedirectManager`, `TikTokDMAccessManager`, `TikTokStoryAccessManager`, `TikTokRestrictionManager`, `TikTokPolicyEngine`, `TikTokState` (14 states).
- **Instagram Module (`instagram/`)**: `InstagramPageClassifier`, `InstagramScrollDetectionManager`, `InstagramReelSessionManager`, `InstagramDMAccessManager`, `InstagramReelsRestrictionManager`, `InstagramPolicyEngine`, `InstagramState` (18 states).
- **Accessibility Layer (`accessibility/`)**: `UnifiedAccessibilityService`, `AccessibilityNodeInspector`, `AccessibilityEventProcessor`.
- **Data Layer (`data/`)**: `SettingsDataStore` (Preferences DataStore), `DiagnosticsRepository` (sanitized non-PII state timeline), `PackageStatusChecker`.

---

## Privacy & Permissions

- **100% Offline**: No `INTERNET` permission, no Firebase, no cloud backend, no analytics SDK, and no AI API calls.
- **Zero Message Collection**: Private DM messages, usernames, passwords, OTPs, and media are never stored or logged.
- **Scoped Visibility**: `<queries>` in `AndroidManifest.xml` and `android:packageNames` in `accessibility_service_config.xml` are restricted exclusively to `com.zhiliaoapp.musically`, `com.ss.android.ugc.trill`, and `com.instagram.android`.
- **Transparent Accessibility**: `android:isAccessibilityTool` is NOT set to `true`; the user manually enables and can disable the service at any time.

---

## Build & Installation Instructions

### Building from Source
```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```
Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`

### Automatic GitHub Release (`release.apk`)
This repository includes `.github/workflows/android-release.yml` to automatically run tests, Lint, and attach APKs to a GitHub Release:
1. Create your upload keystore locally if you do not have one yet (alias `upload`):
   ```bash
   keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   base64 -w 0 my-upload-key.jks
   ```
2. In your GitHub repository, open **Settings → Secrets and variables → Actions** and add:
   - `ANDROID_KEYSTORE_BASE64`: the base64 output of `my-upload-key.jks`
   - `STORE_PASSWORD`: your keystore password
   - `KEY_PASSWORD`: your `upload` key password
3. Push a version tag (`git tag v1.0.0 && git push origin v1.0.0`) or run the **Build and Release Android APK** workflow manually with a `release_tag`. GitHub will automatically attach `release.apk` (and `app-debug.apk`) directly to your **GitHub Releases** page.

### Installing & Configuring on Android
1. Download `app-debug.apk` to your Android device (Android 7.0 / API 24 or higher).
2. Open the APK file and allow installation from your installer source if prompted.
3. Launch **TikTok Inbox Guard**.
4. Open the **Permissions** tab, read the 6-point Accessibility disclosure, and tap **Mark Disclosure Reviewed**.
5. Tap **Open Accessibility Settings**, select **TikTok Inbox Guard Service**, and toggle it **On**.
6. Return to the **Dashboard** and verify the status pill shows **Active & Connected**.
7. Enable **TikTok Protection** and/or **Instagram Protection** independently using their switches or the **Settings** tab.
8. Test each scenario (TikTok launch -> Inbox redirect, For You/Following/Explore/Search block, TikTok DM single post, TikTok Story; Instagram Home/Explore/DMs preserved, Reels tab blocked, Instagram DM single Reel).
9. To disable protection anytime, toggle off the engine inside the app or turn off **TikTok Inbox Guard Service** in Android Settings -> Accessibility.

> **OEM Background Note**: Battery-saving policies on Xiaomi/MIUI, Samsung OneUI, Oppo/ColorOS, Vivo/Funtouch, and similar OEM skins may stop background `AccessibilityService` processes. If protection pauses, reopen Android Accessibility Settings and re-enable **TikTok Inbox Guard Service**.
