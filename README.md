# AI Exams — Android

Native **Kotlin + Jetpack Compose** client for Tertiary AI Exams mobile practice — the Android counterpart to the [iOS app](https://github.com/alfredang/aiexamapp).

It talks to the same backend (`https://exams.tertiaryinfotech.com`) and mirrors every feature of the iOS client.

> **Status:** 1.3 (versionCode 5) — adds Sign in with Google — is on Google Play **Closed testing** on the corporate developer account (Tertiary Infotech Academy Pte Ltd). Production access was refused on 2026-10-31 ("requires more testing"); the closed test must run with 12+ testers for 14 more days, so re-apply on or after 2026-11-14. See [CHANGELOG.md](CHANGELOG.md).

<p>
  <img src="screenshot.png" alt="AI Exams — sign-in screen with email code and Sign in with Google" width="280">
</p>

## Scope

The app does one job: customers take the practice exams **they already own** on the move, and review how they did. Buying practice exams or exam vouchers happens only on the website. The app has no catalog, checkout or admin features, and no links to buying.

- **Sign in** with a one-time email code (passwordless) or **Sign in with Google**, or **create an account** with full name + email (or Sign up with Google). Password sign-in stays available (used by store reviewers' demo account).
  - Google uses the website's own Google login: the app opens `/api/mobile/auth/google/start` in a Custom Tab with a PKCE challenge, the server redirects to `aiexams://auth/callback?code=…&state=…`, and the app trades the code at `/api/mobile/auth/google/exchange` for its token. No Google client id lives in the app.
- **My Exams** — owned practice exams with best/latest score and one-tap **Exam mode** (timed, primary) or **Practice mode**; unfinished attempts resume.
- **Exam mode** — countdown from the server's `remainingSec`, flag for review, Review Screen (Completed / Flagged / Incomplete, Review All / Review Flagged / Submit Exam), submit only when every question is answered, auto-submit at 0, domain hidden until results.
- **Practice mode** — pick an answer, then **Check answer** to reveal right / wrong, the explanation, exam domain and references; finish any time.
- Question types: single answer, multiple select ("Select N answers"), true/false, sequencing (tap Step 1…N in order).
- **Score report** — correct / total, PASS / FAIL, domains weakest first, review list (All / Missed / Flagged), Retake.
- **History** — per-exam best / average / latest and domain performance, every attempt.
- **Account** — profile, WhatsApp feedback, privacy policy, about/version, sign out, in-app account deletion.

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
| Min / Target   | Android 7.0 (API 24) / Android 16 (API 36) |

## Architecture

```
data/        ApiModels · ApiService (Retrofit) · ApiClient · SessionStore (DataStore) · TokenCipher (Keystore) · GoogleSignIn (Custom Tab + PKCE)
ui/          SessionViewModel · ExamsState (library + history) · RunnerViewModel · AppRoot (tabs + NavHost)
ui/theme/    Brand palette (light only, matching iOS and the website), pass/fail colours
ui/screens/  Auth · MyExams · History · ExamRunner · Results · Account · QuestionViews · Components
```

The DTOs in `data/ApiModels.kt` match the `/api/mobile/*` JSON contract exactly, so the same backend serves both the iOS and Android apps.

## Build

```sh
# Uses the Android Studio bundled JDK 21
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"

# Debug APK
./gradlew :app:assembleDebug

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

Releases go to the **corporate** developer account (Tertiary Infotech Academy Pte Ltd, `6132721113732535566`) through the Android Publisher API with the shared service account — track `alpha` (Closed testing) today, `production` once production access is granted. Play App Signing manages the final distribution key; the keystore above is your upload key. Store listing copy and screenshots live in [`playstore/`](playstore/).

## License

Proprietary © Tertiary Infotech.
