# AI Usage Log

UM AI policy Level 2 (limited use). One entry per AI-assisted session that produced code or design used in the project (see README §10).

## 2026-11-02 — Zi Hao — Project setup (Kotlin → Java switch)
- Tool: Claude Code
- Prompt(s): move the Kotlin project into the new Java project; push the branch.
- Output used: Claude moved the repo history, `README.md` and `docs/` into the Java + XML project Zi Hao created in Android Studio, renamed the package to `clandestinely`, and committed it on `switch-to-java`.
- Decisions by team: Java + XML instead of Kotlin + Compose.
- Verification: `./gradlew assembleDebug testDebugUnitTest` passed; merged in PR #5. Not run on an emulator in that session.

## 2026-11-08 — Daniel Vivian Menezes — M6 Onboarding
- Tool: Claude Code
- Prompt(s): build the onboarding screens (3 slides + permissions) in Intan's design style, kept simple, with icons from a public icon repo instead of AI-generated ones.
- Output used: Claude wrote the onboarding screens (`ui/onboarding/`, their layouts, strings and styles), added the Iconoir icons (MIT licence), made onboarding the launcher with location and notification permissions, and added ViewPager2.
- Decisions by Daniel: follow Intan's Figma Welcome page and flow board; plainer built-in font on these screens only.
- Verification: build and unit tests pass. Tested on the emulator: slides, Next, dots and Skip work; both Allow buttons show the system dialog; Get started opens sign-in even with permissions denied; relaunching skips onboarding.

## 2026-11-08 — Zi Hao — M1 Weather (WeatherRepository, Home screen)
- Tool: Claude Code
- Prompt(s): what's missing for Week 5; which exception to catch for `response.body`; what's wrong with `usAqi`; where to add permissions; fix the three review points.
- Output used: explanations and review comments (Retrofit callbacks, an async ordering bug, the separate air-quality host). Zi Hao wrote the AQI call, `temperature` field, `AQI_FIELDS` and INTERNET permission himself. Claude edited `WeatherRepository` (missing `return`, `publish()` and `fallbackAqi()` helpers, removed workarounds, fixed a typo).
- Verification: compiles. Run by Zi Hao: live weather did not show yet (fixed on 11-12).

## 2026-11-09 — Zi Hao — M1 Weather (Home screen layout, weather summary)
- Tool: Claude Code
- Prompt(s): how to build the Home weather card from the mockup as a fragment; card sizes; use the project's colour scheme; connect the text views to the weather repository; why AQI shows "unavailable"; add emojis to the summaries.
- Output used: Claude wrote `home_fragment.xml` and `bg_home_outer.xml` and edited `strings.xml` and `HomeFragment` (view ids). Explanations only, Zi Hao wrote the code: the Repository → ViewModel → Fragment flow, the AQI URL bug, `WeatherClassifier`, passing `weather_code` through.
- Decisions by Zi Hao: layout from the mockup, summary wording, emoji choice. Thresholds from `docs/weather_rules.md`.
- Verification: resources and `HomeFragment` compile. <Zi Hao to add how he tested it>

## 2026-11-12 — Zi Hao — M1 Weather (Forecast screens, FR1.2)
- Tool: Claude Code
- Prompt(s): build the hourly forecast screen from mockup 4.1; bold the current hour; AQI and rain cards; 24-hour scrolling list; a 7-day daily screen with Hourly/Daily buttons; tappable columns; why Home doesn't update. Also asked for explanations (date formatting, Logcat, RecyclerView, feels-like).
- Output used: Claude wrote the forecast fragments and adapters, `HourlyWeather`, `DailyWeather` and their layouts, and added the hourly, daily and AQI requests to `WeatherRepository`. Claude found the bug that stopped Home updating (a space in `CURRENT_FIELDS` caused HTTP 400). Bottom-nav highlight: explanation only, Zi Hao wrote the fix.
- Decisions by Zi Hao: layout, Hourly/Daily buttons, 24 hours ahead, daily averages instead of max/min, daily AQI = worst hour, emoji and AQI wording. Zi Hao also edited the forecast layout, `MainActivity` and the `aqicard_*` strings.
- Verification: API responses checked with `curl`. Run by Zi Hao: both screens, the buttons and tapping columns work.

## 2026-11-13 — Zi Hao — M2 Alerts (WorkManager background check, FR2.1–2.3)
- Tool: Claude Code
- Prompt(s): what's needed for M2 and WorkManager; "do all steps for me, don't build"; quiet hours; how to test the alert; why there's no second notification; write the PR message.
- Output used: Claude wrote `AlertCheckWorker` (runs every 15 min, checks the forecast and AQI, respects quiet hours, skips repeats) and edited the Gradle file, `CuacaApp` (notification channel), strings, `WeatherRepository` and `MainActivity`. Zi Hao added the WorkManager dependency himself. Explanations of quiet hours and adb testing; Claude drafted the PR description.
- Decisions by team: no new thresholds; 60-minute rain window from FR2.1; 15 minutes is WorkManager's minimum.
- Verification: run by Zi Hao on the emulator: scheduled after sign-in and posted "Notified: rain" (forced with a temporary test line, removed before commit).

## 2026-11-18 — Zi Hao — M1 Weather (empty Home card on Ammar's phone)
- Tool: Claude Code
- Prompt(s): the Home weather card is empty on Ammar's phone (Samsung, Android 17); resolve a `.gitignore` conflict; where to put debug logs; what `Throwable t` is; pasted Logcat output.
- Output used: Claude resolved the `.gitignore` conflict (Zi Hao made the merge commit). Explanations only: traced the data flow and read the logs (data reached Home; the text view had zero width). Zi Hao added the debug lines.
- Verification: logs from Ammar's phone showed the data arriving. <Zi Hao to add the final fix and who made it>

## 2026-12-04 — Daniel Vivian Menezes — M6 Sign-in, M6 Settings, M3 AI timeout
- Tool: Claude Code
- Prompt(s): fix Google sign-in so it works on every teammate's build; set the AI tip timeout to 5 s (team NFR); use the classic Google button; fix the stuck spinner after backing out; fix the dropdown; then /code-review and /simplify.
- Output used: Claude added a shared debug key, switched sign-in to Google's button flow, moved sign-in into a ViewModel (fixes the stuck spinner), made the standard Google button and a readable dropdown highlight, and changed the AI timeout to 5 s. Daniel registered the key in Firebase and replaced `google-services.json` himself.
- Decisions by Daniel/team: 5 s timeout; shared debug key; classic button look; dropdown fix on one screen only.
- Verification: build passes; APK signed with the shared key. Tested on the emulator: sign-in, cancel, rotate, sign out and in, settings save and survive a restart.

## 2026-12-05 to 12-09 — Ammar Kapadia — M3b Ask CuacaUM, M3a fixes
- Tool: Claude Code
- Prompt(s): build Ask CuacaUM to meet FR3.4–3.6 and NFR1; feed daily campus info to the AI; fix AI timeouts and a refused on-topic question.
- Output used: Claude wrote the Ask CuacaUM code (`ask/`, `ui/ask/`), the campus notes script and tests; edits to the AI tip prompt, model and guardrail.
- Decisions by Ammar/team: 30 questions/day limit, 36 h campus notes, peak hours 07–09 and 17–19, guests allowed, chat history not saved.
- Verification: tested on phone by Ammar; found timeouts (fixed, now ~2.4 s), slow Malay answers (summary shown first, AI answer replaces it), an on-topic question refused (prompt widened). Unit tests pass.

## 2026-12-06 — Ammar Kapadia — PM interview questions
- Tool: Claude
- Prompt(s): prepare interview questions for the Pembantu Mahasiswa.
- Output used: draft question list (EN/BM) and consent script; revised after Thaya's review.
- Verification: reviewed by Ammar and Thaya before the interviews.

## 2026-12-10 — Ammar Kapadia — M3 AI tip evaluation
- Tool: Claude Code
- Prompt(s): set up the evaluation of 30 AI tips for usefulness and safety.
- Output used: Claude wrote the debug tool that generates the 30 tips, the rating sheet and rubric, and a guardrail fix for a Malay false alarm found in the run.
- Ratings: done by Ammar and Zi Hao independently; Claude did not rate.
- Verification: ran on phone (30/30 generated, 29/30 passed guardrail, 22/30 within 5 s); tests pass.

## 2026-12-18 — Zi Hao — Week 10 diagrams
- Tool: Claude Code
- Prompt(s): draft the Week 10 diagrams from the project, each with a draw.io link to edit.
- Output used: draft diagrams (architecture, integration, demo scenario, routing), their generator script and `LINKS.md`. Every box comes from existing classes and docs; no new thresholds or weights; features not yet built are drawn as dashed red boxes.
- Verification: each link opened in draw.io and checked. <Zi Hao to add his changes; Daya to review the routing diagram>

## 2026-12-20 — Daniel Vivian Menezes — M3b Ask CuacaUM fixes (PR #46), Smart Tips cache
- Tool: Claude Code
- Prompt(s): test PR #46; run /code-review on it; fix all findings on a separate branch.
- Output used: Claude logged which safety category blocks an answer and raised two safety thresholds; started forecast hours from the current time; read health flags from the profile; improved offline time handling (EN + BM); fixed cut-off example chips; stopped peak-hour tips being shared through the cache; added tests.
- Decisions by Daniel: review first, then fix in one pass; cache key format unchanged.
- Verification: build and 111 unit tests pass. On the emulator: 8 of 8 questions got an AI answer (3 of 6 were blocked before); offline answers correct; chips fit. Profile health flags not tested on a device.

## 2026-12-20 — Daniel Vivian Menezes — M3 AI tip evaluation fixes (PR #47)
- Tool: Claude Code
- Prompt(s): test PR #47; run /code-review on it; fix both findings.
- Output used: Claude replaced the guardrail's skip-small-words fix (it let an unsafe Malay storm tip pass) with explicit "elakkan daripada"-style negations, and made the evaluation stop when the Tips screen closes or rotates; added tests.
- Decisions by Daniel: review before merging; fix both findings on the PR branch.
- Verification: build and 107 unit tests pass. On the emulator: the 30-tip run finished (28 of 30 passed) and shared the CSV; leaving or rotating stopped all requests.

## 2026-12-20 — Daniel Vivian Menezes — M7 Emergency Info fixes (PR #52), Tips preview chip
- Tool: Claude Code
- Prompt(s): review PR #52 and fix the blank preview chip; run TalkBack and large-text checks; fix "UM SECURITY" breaking mid-word; check issues #33, #35, #49, #50; draft the test log from Arieth's notes; fix what's left.
- Output used: Claude fixed the preview chip in dark mode; stacked the SOS buttons when labels don't fit; made the SOP card arrow say Collapse/Tutup; set 48dp card headers; fixed Malay strings; cleaned `.gitignore`; drafted `docs/test_log.md`.
- Decisions by Daniel: fixes on PR #52; stack buttons only when needed (chosen from three options). Malay wording to be checked by Arieth.
- Verification: build and 107 unit tests pass. On the emulator: chips readable, buttons and cards correct at large text in EN and BM. TalkBack checked through the accessibility tree only; real-phone listening still to do.

## 2026-12-23 — Daniel Vivian Menezes — Crash fixes and code cleanup, all modules (PR #53)
- Tool: Claude Code
- Prompt(s): stress test the app, fix crashes, and cut the codebase by about half without changing features; check Ask CuacaUM; test with a Google account; open the PR.
- Output used: Claude fixed crashes on missing forecast values, bad replies and taps while closing; merged the forecast screens into one; shared the Gemini setup between Smart Tips and Ask CuacaUM (prompts unchanged); moved repeated layout code into styles; kept one copy of the campus map; removed unused code and resources; added tests.
- Decisions by Daniel: no feature changes; approved each commit. Routing weights, thresholds and prompts unchanged.
- Verification: build, lint and 110 unit tests pass. 45 screens compared with the old build; background kills, fast tab switching and 10,500 random inputs gave no crashes. Signed-in features work. Not tested: sending a hazard report, a real phone, a release build.
