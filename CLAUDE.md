# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

TIA Exams: native Android app (Kotlin 2.0, Jetpack Compose Material 3, Navigation Compose, Retrofit 2.11 + OkHttp, kotlinx.serialization, single `:app` module). Customers take the certification practice exams they already own and review their results. Backend is `https://exams.tertiaryinfotech.com/`, routes under `/api/mobile/*`, the same contract the iOS app uses. iOS twin: `/Users/alfredang/projects/tertiary/mobile/iOS/aiexamapp`.

## Identity (do not change)

- `applicationId` `sg.com.tertiarycourses.aiexams`; `namespace` and Kotlin package `com.tertiaryinfotech.aiexams`. They differ on purpose: 1.4 was republished as a new app on the corporate Play account, and the old `com.tertiaryinfotech.aiexams` listing (personal account) is unpublished. Do not "fix" the mismatch.
- URL scheme `aiexams://auth/callback` (Google sign-in return) is registered in the manifest and expected by the server.
- Published on the corporate Google Play account only (Tertiary Infotech Academy Pte Ltd), production track.

## Commands

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :app:assembleDebug        # debug APK against production
./gradlew :app:assembleDebug -PapiBase=http://10.0.2.2:3040/   # debug APK against a local dev server
./gradlew :app:testDebugUnitTest    # JVM unit tests
./gradlew :app:testDebugUnitTest --tests "com.tertiaryinfotech.aiexams.data.SessionPolicyTest.defaultIsThirtyDays"
./gradlew :app:lintDebug            # stock AGP lint; no lint config in the repo
./gradlew :app:bundleRelease        # app/build/outputs/bundle/release/app-release.aab
```

Tests: one JVM class, `app/src/test/java/com/tertiaryinfotech/aiexams/data/SessionPolicyTest.kt` (stay-signed-in expiry and background lock timing). There are no instrumented tests (`app/src/androidTest` does not exist).

There is no release script in this repo. The CHANGELOG records releases made through the Android Publisher API with the shared service account; `playstore/PLAY_STORE.md` is the older manual console guide. Project skills for Play work are in `.claude/skills/` (`android-app-submission`, `android-auto-release`, `android-feedback-about`).

## Architecture

Package root `app/src/main/java/com/tertiaryinfotech/aiexams/`.

- `data/`: `ApiService` (Retrofit interface), `ApiClient` (adds the bearer token, turns HTTP and parse failures into an `ApiException` whose message is shown to the user, calls `onUnauthorized` on 401), `ApiModels` (DTOs that match the `/api/mobile/*` JSON exactly; `Json { ignoreUnknownKeys = true; explicitNulls = false }`), `SessionStore` (DataStore `ai_exams_session`, token encrypted by `TokenCipher` with an Android Keystore AES-GCM key), `DevicePrefs` (device settings that survive sign-out, in their own SharedPreferences file), `SessionPolicy` (pure rules for stay-signed-in and the lock, no Android types, the unit-tested part), `GoogleSignIn` (Custom Tab + PKCE).
- `ui/`: `SessionViewModel` (auth state and the token-bound `ApiClient` every screen uses), `ExamsState` (library plus history, shared by the My Exams and History tabs), `RunnerViewModel` (one attempt), `Biometrics`, `AppRoot` (signed out shows sign-in; signed in shows three tabs plus the full-screen runner and score report in a `NavHost`), `ui/screens/`, `ui/theme/`.
- `MainActivity` is a `FragmentActivity` because `BiometricPrompt` needs one. It holds the splash screen until the session is restored, forwards `aiexams://auth/callback` to `SessionViewModel.handleGoogleCallback` (cold start and `onNewIntent`), reports foreground and background times for the lock, and draws `LockOverlay` above everything including a running exam.
- Server owns the exam: every answer is saved through `attempts/answer` (debounced), flags through `attempts/mark`, Exam mode counts down from the server's `remainingSec`, and the score always comes from `attempts/submit`. Nothing is scored on the device.
- Google sign-in has no Google client id in the app: it opens `/api/mobile/auth/google/start` with a PKCE challenge and trades the returned code at `/api/mobile/auth/google/exchange`. The verifier and state are kept in SharedPreferences so the callback survives the app being killed.
- Config: the base URL is `BuildConfig.API_BASE_URL`, set in `app/build.gradle.kts`; only the debug build type honours `-PapiBase`. `local.properties` holds `sdk.dir`. `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) and `aiexams-upload.jks` are gitignored.

## Gotchas

- Scope is fixed by the README: no catalogue, checkout, admin features or links to buying. Buying happens only on the website.
- The release build is minified and resource-shrunk (R8). `app/proguard-rules.pro` keeps the kotlinx.serialization serializers of `com.tertiaryinfotech.aiexams.data.**`; a serializable class outside `data/` is not covered.
- Without `keystore.properties` the release build type gets no signing config (it does not fall back to the debug key).
- Cleartext HTTP is allowed in debug builds only, and only for `10.0.2.2` (`app/src/debug/res/xml/network_security_config.xml`).
- Light theme only and portrait only (`android:screenOrientation="portrait"`), to match iOS. The app theme's parent is AppCompat because `androidx.biometric:1.1.0` needs it for its dialog on Android 7 to 8.1; `fragment-ktx` is pinned for the same library.
- minSdk is 24 here (the other Tertiary apps use 26).
- Play screenshots are 1080x2160: `playstore/PLAY_STORE.md` notes that 1080x2400 breaks Play's 2:1 limit. Store copy is in `playstore/listing-description.txt`, screenshots in `playstore/screenshots/`.
- `playstore/PLAY_STORE.md` still shows 1.4 (6) and a manual console flow; the current version is in `app/build.gradle.kts` and the top `CHANGELOG.md` entry, which is also the release-notes source.
- Password sign-in is kept for the store reviewers' demo account.
