# Changelog

All notable changes to the AI Exams Android app are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com).

## [1.1] — 2026-10-25 · versionCode 3

Rebuilt for one job: taking the practice exams you already own, on the move.

### Added
- Sign in with a one-time email code — no password needed. New users create an account with their full name and email. Password sign-in is still available.
- Exam mode like the real test: countdown timer, flag for review, Review Screen (Completed / Flagged / Incomplete) and automatic submit when time runs out.
- Practice mode shows the correct answer, explanation and exam domain as soon as you answer.
- Multiple-select ("Select TWO answers") and sequencing questions.
- Score report after every attempt: correct / total, PASS / FAIL, performance by exam domain (weakest first) and a review of every question. Retake in one tap.
- History tab: best, average and latest score per exam, plus every attempt.
- Unfinished attempts resume where you left off. Answers save as you go.

### Changed
- Your sign-in is stored encrypted on the device.
- Feedback (WhatsApp), privacy policy and About moved into the Account tab.
- Dark theme refreshed; targets Android 16 (API 36).

### Removed
- Catalog browsing and free teasers. The app now shows only the practice exams on your account.

## [1.0] — 2026-06-22 · versionCode 1

### Added
- Native Kotlin + Jetpack Compose (Material 3) client mirroring the iOS AI Exams app.
- Email/password sign-in & registration (token persisted via DataStore).
- Catalog browsing with search, and bundle detail with free teasers.
- "My Exams" library of purchased entitlements with Practice/Exam mode toggle.
- Exam runner: single/multi answers, Check (Practice) / Save (Exam), explanations,
  submit, and scored result summary.
- **About** tab (developer + version info) and **Feedback** tab that opens WhatsApp
  to +65 8866 6375 for feature requests and bug reports.
- Account management: website link, sign out, delete account.

### Play submission
- Track: **Closed testing — Alpha**. Testers: **All Testers** list. Country: **Singapore**.
- AAB signed by Google Play; targetSdk 35, minSdk 24.
- All 10 App content declarations completed; content rating Everyone; target audience 18+.
- Privacy policy: https://www.tertiaryinfotech.com/privacy
- Submitted for review on 2026-06-22.
- Notes: store-listing contact-email save required clicking the *visible* (not the
  hidden duplicate) Save button; Google's pre-check rejected the original
  `exams.tertiaryinfotech.com/privacy` URL (404) — switched to the company policy URL.

### Production access application — 2026-08-05
- Closed-test criteria **met**: closed release published, 12+ testers opted in,
  test run ≥14 days. Play Console showed all three checks satisfied.
- **Applied for production access** on 2026-08-05 (Play Console: "Applied today,
  12:24 AM"). Google reviews the application form; email to the account owner,
  usually ≤7 days.
- Application answers (recorded for consistency on any future re-application):
  - Testers recruited from **internal staff** at Tertiary Infotech Academy;
    recruiting rated **Easy**; no paid testing provider.
  - Engagement: account creation, catalog browsing, and exams in **both Practice
    and Exam mode**; no crashes or blocking defects reported.
  - Feedback collected via the in-app Feedback tab (WhatsApp) and direct discussion.
  - Audience: adult (18+) certification learners; expected first-year installs **0–10K**.
  - Changes from the closed test: **none**. Verified against git — the last commit
    touching `app/src` was `8697598` (2026-06-21 02:47), a day *before* the closed
    test was submitted; `c4f9a81` was docs-only. The app has **no checkout/payment
    flow** (web-only purchases) and **no Google Sign-In** (email/password only).
- Next step once access is granted: create the Production release. Intended artifact
  is **versionCode 1** — the exact binary the closed testers validated.
