# Test Results — TikTok Inbox Guard

## Build & Verification Summary

- **Gradle Test (`./gradlew :app:testDebugUnitTest`)**: **PASSED** — 20 tests run, 20 passed, 0 failed, 0 skipped.
- **Android Lint (`./gradlew :app:lintDebug`)**: **PASSED** (report generated at `app/build/reports/lint-results-debug.html`).
- **Debug APK Build (`./gradlew :app:assembleDebug`)**: **PASSED** — `app/build/outputs/apk/debug/app-debug.apk` generated and verified (18 MB).

---

## 1. Unit-Tested Functionality (Deterministic JVM Suites — 18 Tests Passed)

### `TikTokPolicyEngineTest` (7/7 passed)
- Verified automatic launch redirect from For You -> clicks verified Inbox tab node -> verifies `INBOX` destination (`OperationOutcome.SUCCESS`).
- Verified Bahasa Indonesia UI classification (`Untuk Anda` / `Kotak Masuk` / `Mengikuti` / `Jelajahi` / `Cari`).
- Verified unverified Inbox node does NOT click arbitrary controls, reports `UNVERIFIED` / `INBOX_TARGET_NOT_FOUND`, and triggers soft exit (`GLOBAL_ACTION_HOME`).
- Verified Following, Explore, and Search restriction after Inbox verification.
- Verified DM single-post exception: allows one post opened from `DM_CONVERSATION`, permits comment sheet scrolling, invalidates token and triggers `GLOBAL_ACTION_BACK` recovery on vertical swipe to next post, and issues a brand-new independent token upon returning to DM and opening another post.
- Verified Friends' Stories remain allowed while navigating from Story to linked original post triggers `GLOBAL_ACTION_BACK` recovery to Story.
- Verified Indonesia/Southeast Asia regional TikTok package (`com.ss.android.ugc.trill`) with obfuscated view IDs and clickable parent container holding child `Kotak Masuk` label waits gracefully during `PENDING` Inbox redirect instead of prematurely triggering soft exit, and succeeds upon Inbox navigation completion.

### `InstagramPolicyEngineTest` (4/4 passed)
- Verified normal Instagram surfaces remain usable (`INSTAGRAM_HOME_FEED`, `INSTAGRAM_FOLLOWING_FEED`, `INSTAGRAM_STORY_VIEWER`, `INSTAGRAM_EXPLORE`, `INSTAGRAM_SEARCH`, `INSTAGRAM_PROFILE`, `INSTAGRAM_CAROUSEL`, `INSTAGRAM_STANDARD_POST`, `INSTAGRAM_DM_INBOX`, `INSTAGRAM_DM_CONVERSATION`) without false blocking.
- Verified soft exit (`GLOBAL_ACTION_HOME`) on dedicated Reels tab, Explore Reel viewer, Search Reel viewer, Reels Friends surface, and Reels Blend surface.
- Verified strict one-Reel-only DM exception: allows Reel A from DM, permits comment sheet scroll, invalidates token and recovers via `GLOBAL_ACTION_BACK` on vertical swipe to Reel B, issues a separate token for Reel C after returning to DM, and keeps general Reels tab blocked.
- Verified uncertain `INSTAGRAM_UNKNOWN` screens fail safe without blocking normal Instagram usage.

### `CrossAppIsolationAndRouterTest` (5/5 passed)
- Verified unrelated packages (`com.android.settings`, etc.) are ignored and expire active target tokens.
- Verified alternating TikTok and Instagram sessions keep state machines and tokens completely isolated.
- Verified disabling Instagram Protection leaves TikTok Protection fully active, and vice versa.
- Verified `AccessibilityEventProcessor` debounces burst `WINDOW_CONTENT_CHANGED` events without dropping `WINDOW_STATE_CHANGED`.
- Verified `DiagnosticsRepository` records sanitized state transitions without storing private message text.

### `SettingsDataStoreTest` (2/2 passed)
- Verified DataStore persistence across reads/writes for TikTok toggles, Instagram toggles, Theme (`SYSTEM`/`LIGHT`/`DARK`), Language (`SYSTEM`/`ENGLISH`/`INDONESIAN`), and onboarding completion.
- Verified mutating TikTok settings leaves Instagram preferences unchanged.

---

## 2. Robolectric-Tested Functionality (Local JVM Android SDK 36 — 2 Tests Passed)

### `SettingsDataStoreAndUiRobolectricTest` (2/2 passed)
- Verified localized string resources (`TikTok Inbox Guard` in English; `Dasbor` in Bahasa Indonesia `values-in`).
- Verified `MainActivity` launches, renders both TikTok and Instagram protection cards on the Dashboard, and navigates cleanly across Settings (TikTok/Instagram tabs), Permissions, Diagnostics, About, and back to Dashboard.

---

## 3. Not-Yet-Tested Functionality (Requires Physical Device or Live Emulator with Target APKs)

Because this cloud build environment has no attached Android Emulator or ADB daemon, the following remain **not yet tested** on live third-party APKs and must be verified on a physical Android device after installing `app-debug.apk`:
- Live `UnifiedAccessibilityService` binding and `AccessibilityNodeInspector` traversal against production releases of `com.zhiliaoapp.musically` / `com.ss.android.ugc.trill` (TikTok) and `com.instagram.android` (Instagram) across different app versions and regional A/B UI variations.
- Real-device notification-launch and external-link-launch transitions into TikTok/Instagram.
- Real-device OEM battery optimization / background process persistence across Xiaomi, Samsung, Oppo, and Vivo firmware.
- `GuardInstrumentedTest` (`androidTest/`) execution via `connectedDebugAndroidTest` on a physical device.

---

## 4. Technically Limited Functionality

- Soft exit uses `AccessibilityService.performGlobalAction(GLOBAL_ACTION_HOME)` rather than force-stopping target packages.
- Vertical swipe blocking operates post-scroll / post-transition via supported accessibility events (`TYPE_VIEW_SCROLLED`, `TYPE_WINDOW_STATE_CHANGED`, `TYPE_WINDOW_CONTENT_CHANGED`) rather than pre-touch input interception.
- See `TECHNICAL_LIMITATIONS.md` for complete engineering disclosure.
