# Compatibility Matrix — TikTok Inbox Guard

## SDK & Platform Configuration

| Parameter | Configured Value | Notes |
|---|---|---|
| Application ID | `com.tiktokinboxguard.app` | Unique application identifier |
| Namespace | `com.tiktokinboxguard.app` | Matches Kotlin source root |
| Minimum SDK | **API 24 (Android 7.0 Nougat)** | Lowest practical SDK compatible with Compose + DataStore + Accessibility APIs used |
| Target SDK | **API 36 (Android 16)** | Latest stable SDK configured in build environment |
| Compile SDK | **API 36 (minorApiLevel 1)** | Matches build toolchain |
| Build Tooling | AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2024.09.00 | Standard Gradle Kotlin DSL |

## Supported Form Factors & Modes

- **Orientations**: Portrait and Landscape (`BoxWithConstraints` adaptive layout).
- **Navigation Modes**: Android Gesture Navigation and 3-Button Navigation (`enableEdgeToEdge()` + `WindowInsets.safeDrawing`).
- **Screen Classes**: Compact (`NavigationBar`) and Medium/Expanded (`NavigationRail` + 2-column dashboard cards).
- **Themes**: Material 3 Light, Dark, and System Default.
- **Languages**: English (`values/strings.xml`) and Bahasa Indonesia (`values-in/strings.xml`), selectable via System Default or in-app override.

## Verification Status Matrix

| Target / Environment | Verification Status | Notes |
|---|---|---|
| JVM Unit Tests (`TikTokPolicyEngineTest`, `InstagramPolicyEngineTest`, `CrossAppIsolationAndRouterTest`) | Executed in build environment | Deterministic multi-signal fixtures (EN & ID) |
| Robolectric UI & DataStore Tests (`SettingsDataStoreAndUiRobolectricTest`, SDK 36) | Executed in build environment | Verifies Compose navigation, card rendering, and DataStore persistence |
| Physical Android Devices (Samsung, Pixel, Xiaomi, Oppo, Vivo) | **Not yet tested** | No physical device or ADB attached to cloud build container |
| Live `com.zhiliaoapp.musically` / `com.ss.android.ugc.trill` (TikTok) APK versions | **Not yet tested in container** | Regional packages supported; validated by user feedback on real device |
| Live `com.instagram.android` (Instagram) APK versions | **Not yet tested** | Must be validated on device; view IDs & layouts evolve across releases |

## Known Environmental Considerations

- **OEM Battery Optimization**: Some OEM Android builds terminate `AccessibilityService` bindings when screen is off or memory is constrained. Users may need to exempt the app from aggressive battery optimization or re-enable it in Android Settings.
- **Regional & App-Version UI Drift**: Classifiers rely on multi-signal English/Indonesian labels, layout zones, and common view ID hints rather than single hardcoded IDs, yet future TikTok or Instagram updates can alter accessibility trees.
