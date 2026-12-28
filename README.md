# AI Exams — Android

<p><a href="https://play.google.com/store/apps/details?id=sg.com.tertiarycourses.aiexams"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80"></a></p>

Native **Kotlin + Jetpack Compose** client for Tertiary AI Exams mobile practice — the Android counterpart to the [iOS app](https://github.com/alfredang/aiexamapp).

It talks to the same backend (`https://exams.tertiaryinfotech.com`) and mirrors every feature of the iOS client.

> **Status:** 1.9 (versionCode 8) is live on Google Play in **production** as `sg.com.tertiarycourses.aiexams` on the corporate developer account (Tertiary Infotech Academy Pte Ltd). The older `com.tertiaryinfotech.aiexams` listing is unpublished. See [CHANGELOG.md](CHANGELOG.md).

<p>
  <img src="screenshot.png" alt="AI Exams — sign-in screen with email code and Sign in with Google" width="280">
</p>

## Scope

The app does one job: customers take the practice exams **they already own** on the move, and review how they did. Buying practice exams or exam vouchers happens only on the website. The app has no catalog, checkout or admin features, and no links to buying.

- **Sign in** with a one-time email code (passwordless) or **Sign in with Google**, or **create an account** with full name + email (or Sign up with Google). Password sign-in stays available (used by store reviewers' demo account).
  - Google uses the website's own Google login: the app opens `/api/mobile/auth/google/start` in a Custom Tab with a PKCE challenge, the server redirects to `aiexams://auth/callback?code=…&state=…`, and the app trades the code at `/api/mobile/auth/google/exchange` for its token. No Google client id lives in the app.
- **Biometric unlock** (fingerprint or face, device PIN as fallback) — optional, offered once after sign-in; locks on launch and after 30 s or more in the background, above every screen including a running exam (`androidx.biometric`, `BIOMETRIC_WEAK | DEVICE_CREDENTIAL`).
- **Stay signed in** for 1, 3, 7 or 30 days (default 30), chosen on the sign-in screen or in Account → Security; the session ends on the device when it passes.
- **My Exams** — owned practice exams with best/latest score and one-tap **Exam mode** (timed, primary) or **Practice mode**; unfinished attempts resume.
- **Exam mode** — countdown from the server's `remainingSec`, flag for review, Review Screen (Completed / Flagged / Incomplete, Review All / Review Flagged / Submit Exam), submit only when every question is answered, auto-submit at 0, domain hidden until results.
- **Practice mode** — pick an answer, then **Check answer** to reveal right / wrong, the explanation, exam domain and references; finish any time.
- Question types: single answer, multiple select ("Select N answers"), true/false, sequencing (tap Step 1…N in order).
- **Score report** — correct / total, PASS / FAIL, domains weakest first, review list (All / Missed / Flagged), Retake.
- **History** — per-exam best / average / latest and domain performance, every attempt.
- **Account** — profile, Security (stay signed in, biometric unlock), WhatsApp feedback, privacy policy, terms of use, about/version, sign out, in-app account deletion.

Every answer is saved to the server as you go (`/api/mobile/attempts/answer`), and scores come from `/api/mobile/attempts/submit` — never computed on the device.

## Tech stack

| Concern        | Choice |
| -------------- | ------ |
| Language       | Kotlin 2.0 |
| UI             | Jetpack Compose + Material 3 |
| Navigation     | Navigation Compose (bottom tabs + nested routes) |
| Networking     | Retrofit 2.11 + OkHttp |
| JSON           | kotlinx.serialization |
| Persistence    | DataStore; token encrypted with an Android Keystore AES-GCM key |
| Launch / icon  | `core-splashscreen` (plain light-blue launch, like iOS) · adaptive icon (TIA Exams, drawn by the iOS repo's `scripts/make_icon.swift`), with a themed (monochrome) layer |
| Min / Target   | Android 7.0 (API 24) / Android 16 (API 36) |

## Architecture

```
data/        ApiModels · ApiService (Retrofit) · ApiClient · SessionStore (DataStore) · TokenCipher (Keystore) · GoogleSignIn (Custom Tab + PKCE) · SessionPolicy · DevicePrefs
ui/          SessionViewModel · Biometrics (BiometricPrompt) · ExamsState (library + history) · RunnerViewModel · AppRoot (tabs + NavHost)
ui/theme/    Brand palette (light only, matching iOS and the website), pass/fail colours
ui/screens/  Auth · MyExams · History · ExamRunner · Results · Account · SecurityViews (lock, prompt, duration) · QuestionViews · Components
```

The DTOs in `data/ApiModels.kt` match the `/api/mobile/*` JSON contract exactly, so the same backend serves both the iOS and Android apps.

## Build

```sh
# Uses the Android Studio bundled JDK 21
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

# Debug APK
./gradlew :app:assembleDebug

# Unit tests (session expiry and lock timing)
./gradlew :app:testDebugUnitTest

# Signed release App Bundle (requires keystore.properties + a keystore — see below)
./gradlew :app:bundleRelease
```

### Release signing

Signing config is read from `keystore.properties` at the project root (git-ignored):

```properties
storeFile=aiexams-upload.jks
storePassword=********
keyAlias=aiexams
keyPassword=********
```

Generate an upload keystore once:

```sh
keytool -genkeypair -v -keystore aiexams-upload.jks -alias aiexams \
  -keyalg RSA -keysize 2048 -validity 10000
```

Keep the keystore and `keystore.properties` private — they are required to publish updates and are intentionally excluded from version control.

## Google Play

The release artifact is an Android App Bundle at:

```
app/build/outputs/bundle/release/app-release.aab
```

Releases go to the **corporate** developer account (Tertiary Infotech Academy Pte Ltd, `6132721113732535566`) through the Android Publisher API with the shared service account — track `production` (package `sg.com.tertiarycourses.aiexams`; the Gradle `namespace` and Kotlin package stay `com.tertiaryinfotech.aiexams`). Play App Signing manages the final distribution key; the keystore above is your upload key. Store listing copy and screenshots live in [`playstore/`](playstore/).

Once Google approves 1.4, the store page is <https://play.google.com/store/apps/details?id=sg.com.tertiarycourses.aiexams>.

## License

Proprietary © Tertiary Infotech.
