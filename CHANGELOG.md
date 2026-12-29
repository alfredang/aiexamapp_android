# Changelog

All notable changes to the TIA Exams Android app are documented here.
Format follows [Keep a Changelog](https://keepachangelog.com).

## [1.9] — 2026-12-29 · versionCode 9

### Changed
- AI Exams is now TIA Exams: a new name to go with the new app icon.

### Play submission
- Production track, full rollout, 2026-12-29, via the Android Publisher API. The same edit renamed the store listing (title and description) and replaced the feature graphic. Read back: production 1.9 [9] completed.

## [1.9] — 2026-12-29 · versionCode 8

Version name jumps from 1.5 to 1.9 to match the iOS app.

### Changed
- New app icon: TIA Exams, in the same style as our other Tertiary apps.

### Added
- Terms of use link in Account.

### Play submission
- Production track, full rollout, 2026-12-29, via the Android Publisher API, with the new 512 px store icon in the same edit (ownership on the corporate account 6132721113732535566 proven by `users.list`, 403 on the personal account). Read back: production 1.9 [8] completed.

## [1.5] — 2026-12-04 · versionCode 7

### Added
- Biometric unlock: open AI Exams with your fingerprint or face. Turn it on in Account → Security.
- Stay signed in for 1, 3, 7 or 30 days (default 30). Choose in Account → Security or on the sign-in screen.
- After you sign in, a one-time prompt asks if you want to turn on biometric unlock.

### Play submission
- Production track, full rollout, 2026-12-04, via the Android Publisher API (shared service account; ownership on the corporate account 6132721113732535566 proven by `users.list`, 403 on the personal account). Read back: production 1.5 [7] completed.
- Theme parent moved to AppCompat, which androidx.biometric 1.1.0 needs for its dialog on Android 7–8.1.

## [1.4] — 2026-11-03 · versionCode 6

Published as a **new app**, `sg.com.tertiarycourses.aiexams`, created on the corporate Play account so it can go straight to production (the old `com.tertiaryinfotech.aiexams` came from the personal account and kept its closed-testing gate).

### Changed
- Same design and behaviour as the iOS app (1.5):
  - New app icon (the iOS answer sheet and seal) and a plain light-blue launch screen held until your session loads.
  - Large titles on My Exams, History and Account collapse as you scroll.
  - On tablets, content stays at a readable width, centred.
  - Question text can be selected.
  - The 6-digit code field is focused when it appears.
  - Scores, counts and the timer use fixed-width digits.
  - Primary buttons have a soft shadow.
  - Results has a **Done** button.
- Any pick now counts as answered, including a partial sequence, and **Check answer** is enabled as soon as something is picked (as on iOS).
- Multiple-select questions fall back to the answer key's size when the server sends no select count.
- My Exams keeps the website's order.
- Error messages match iOS ("You appear to be offline…", "Your session has ended…", "Something went wrong (HTTP n)…").
- Portrait only on phones.

### Play submission
- New app `sg.com.tertiarycourses.aiexams` (Play app id 4974597761554398508), created 2026-11-03 on the corporate account. Its store listing was copied from the old app; the icon is new.
- Declarations:
  - Privacy policy https://www.tertiaryinfotech.com/privacy.
  - No ads, no advertising ID, no financial or health features, not a government app.
  - Target audience 18+. Content rating Everyone / PEGI 3; online content declared: exam questions load from the server.
  - Sign in details: the App Review demo account.
  - Data safety: imported from the old app, plus Google sign-in as an account-creation method and exam answers as user content.
  - Category Education.
- **Production** release "1.4" (versionCode 6), full rollout to 178 countries/regions, sent for review 2026-11-03.
- Old app `com.tertiaryinfotech.aiexams` **unpublished** 2026-11-03 (not deleted).

## [1.3] — 2026-11-03 · versionCode 5

### Added
- **Sign in with Google** (and **Sign up with Google** on Create account), under the email-code form — same as the iOS app. Google opens in a browser tab, and you come straight back to the app signed in to the same account as the Tertiary Exams website.

### Play submission
- Production release refused by the API ("Precondition check failed"): Play Console shows the 2026-10-30 production-access application was **rejected on 2026-10-31** — "Your app requires more testing". The closed test must keep 12+ opted-in testers for 14 more days from that review, so re-apply on or after **2026-11-14**.
- Released to **Closed testing (alpha)** on 2026-11-03 as release "1.3" (versionCode 5), status completed; sent for review.

## [1.2] — 2026-10-29 · versionCode 4

Same design and features as the iOS app (AI Exams 1.3).

### Changed
- New look matching the iOS app and the Tertiary Exams website: light theme, brand blue, white cards, navy test-centre bar in the exam runner.
- Sign-in screen: Tertiary Exams logo, "Certificate Practice Exams." headline, and the sign-in steps in one card. "Resend code" and "Use a different email" sit side by side.
- My Exams: "Welcome back" greeting; each exam shows its code, vendor, best / latest / attempts, and full-width **Start Exam mode (timed)** and **Start Practice mode** buttons (or **Resume**). Exam mode now starts straight away, as on iOS.
- Practice mode: pick an answer, then tap **Check answer** to see right / wrong, the explanation and the exam domain. Answers no longer reveal on tap.
- Exam runner: timer and answered count in the navy status bar (the timer turns orange in the last 5 minutes); **Exit**, **Review** and **Finish** in the title bar; Previous / Next at the bottom. Sequencing: tap a step again to remove it.
- Time's up: the exam submits and opens the score report on its own.
- Score report: "By exam domain", weakest first, with every domain missing two or more marked **NEXT STUDY TARGET**; review cards show the key, your answer, the domain and the explanation.
- History: per-exam best / average / latest, the weakest domains under "Focus on", and Resume / Unfinished badges on open attempts.
- Account: Signed in as, privacy policy, version, sign out and delete account, plus WhatsApp feedback.

### Removed
- Dark theme (the iOS app is light-only).

### Play submission
- 1.1 (versionCode 3) was never uploaded; 1.2 is the first release after 1.0 (2).
- App transferred to the corporate developer account (Tertiary Infotech Academy Pte Ltd, 6132721113732535566) on 2026-10-29.
- Production release **blocked**: the API returns "Precondition check failed". The transferred app kept its "apply for production access" gate (the organization-account exemption covers only apps created on that account), and the 2026-08-05 application had been **rejected**.
- Released to **Closed testing (alpha)** on 2026-10-29 as release "1.2" (versionCode 4), status completed, with the new store listing (description rewritten — the old one still listed the catalog and free teasers) and 7 new phone screenshots.
- **Re-applied for production access** on 2026-10-30 (Play Console: "Applied today, 1:30 AM"). Answers given:
  - Recruiting: internal staff at Tertiary Infotech Academy; no paid provider; rated Easy.
  - Engagement: accounts, sign-in, catalog, both Practice and timed Exam modes, score review; no crashes or blocking defects reported.
  - Feedback: in-app Feedback tab (WhatsApp) and direct discussion.
  - Audience: students and working professionals preparing for IT/AI certification exams; 0–10K first-year installs.
  - Changes / what's different: the 1.1–1.2 rebuild (email-code sign-in, real-test Exam mode, Check answer, per-domain reports, history, iOS-matching design), released to the closed test; app now on the organization account.
  - Readiness: closed test of 12+ testers over 14+ days with no crashes; 1.2 tested end to end on Android 16 against production.
- Next: once access is granted, release versionCode 4 to Production (the Play API call is ready: track "production", status "completed").

## [1.1] — 2026-10-25 · versionCode 3 (not released)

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
