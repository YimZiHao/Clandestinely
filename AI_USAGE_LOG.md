# AI Usage Log

UM AI policy Level 2 (limited use). One entry per AI-assisted session that produced code or design used in the project (see README §10).

## 2026-11-08 — Daniel — M6 Onboarding
- Tool: Claude Code
- Prompt(s) (summarised): build the Week 5 task "M6: onboarding screens (3 slides + permissions)"; follow Intan's design style with a few adjustments (for example a plainer font); keep it simple; use icons from a public icon repo, not AI-generated ones.
- Output used:
  - `ui/onboarding/OnboardingActivity.java`, `ui/onboarding/OnboardingAdapter.java`
  - `layout/activity_onboarding.xml`, `layout/item_onboarding_slide.xml`
  - `values/strings_onboarding.xml`, `values/styles_onboarding.xml`
  - `drawable/ic_onb_*.xml` (Iconoir icons, MIT licence, converted from the public repo's SVGs), `drawable/bg_onb_circle.xml`, `drawable/onb_dot.xml`
  - `AndroidManifest.xml` (onboarding is now the launcher; location + notification permissions)
  - ViewPager2 dependency in `gradle/libs.versions.toml` and `app/build.gradle.kts`
- Design input: Intan's Figma Welcome page (colours, pill buttons) and flow board ("location denied → choose location manually"). Font changed to Android's built-in sans-serif on these screens only.
- Verification: built with `./gradlew assembleDebug`; unit tests pass. Tested on the emulator (API 37):
  - fresh install shows the slides; swipe, Next, dots and Skip work;
  - both Allow buttons show the system dialog and change to "Allowed ✓";
  - Get started opens sign-in, also with both permissions denied;
  - Back on the permissions page returns to the slides;
  - relaunching skips onboarding.

## 2026-11-08 — Zi Hao — M1 Weather (WeatherRepository, Home Screen)
- Tool: Claude Code
- Prompt(s): "What am I missing out in sprint week 5?"; "what exception should I catch for response.body"; "What's wrong with usaqi?"; "is my backend done now?"; "where should I add permissions in manifest?"; "help me do 1 to 3" (fix the missing `return` after the forecast error check, show weather when the AQI call fails, clean up the `usAqi` array / redundant returns / `cahce` typo).
- Output used: Review comments and explanations (Retrofit `onResponse` vs `onFailure`, async `enqueue` ordering bug, separate air-quality host). Zi Hao wrote the AQI call, the `temperature` field, `AQI_FIELDS` and the INTERNET permission without AI-written code, based on those explanations. Claude edited `data/repository/WeatherRepository.java`: `return` after the forecast error check, new `publish(...)` and `fallbackAqi()` helpers, `AQI_UNAVAILABLE = -1` constant, removed the `int[]` workaround and redundant returns, fixed the `cahce` typo.
- Verification: `./gradlew :app:compileDebugJavaWithJavac` passes. Later built and run in Android Studio by Zi Hao: live weather data did not work (the Home screen didn't update).

## 2026-11-12 — Zi Hao — M1 Weather (Forecast screens, FR1.2)
- Tool: Claude Code
- Prompt(s) (summarised): build `forecast_fragment.xml` from mockup 4.1; add five forecast columns with time, temperature, feels-like and an emoji from the existing strings; "why didn't the values change in home fragment"; "help me code this loop" and make the current hour bold; start the app on Home after login; Back returns to Home; AQI and rain cards (with humidity and thunderstorm check, using `WeatherClassifier`); horizontal RecyclerView for 24 hours; date under the time; a new daily forecast fragment (7 days) switched with the Hourly/Daily buttons; daily average temperature and feels-like; tappable hour/day columns that update the cards; hourly and daily AQI; 😊 for good air; AQI summary line. Also asked for explanations: `SimpleDateFormat`, Logcat, why feels-like is higher than the temperature, how the RecyclerView and click listeners work, what the daily numbers mean.
- Output used:
  - Claude wrote: `ui/forecast/ForecastFragment.java`, `ui/forecast/DailyForecastFragment.java`, `ui/forecast/ForecastHourAdapter.java`, `ui/forecast/ForecastDayAdapter.java`, `data/model/HourlyWeather.java`, `data/model/DailyWeather.java`
  - Claude wrote: `layout/forecast_fragment.xml` (first version), `layout/item_forecast_column.xml`, `layout/daily_forecast_fragment.xml`
  - Claude edited: `data/repository/WeatherRepository.java` (hourly, daily and hourly-AQI requests; `publishHourly`, `publishDaily`, `toAqiMap`, `aqiAt`, `worstAqiOfDay`), `data/model/ForecastResponse.java`, `data/model/AirQualityResponse.java`, `data/remote/OpenMeteoApi.java`, `data/remote/OpenMeteoAirQualityApi.java`, `ui/home/WeatherViewModel.java` (`getHourly`, `getDaily`)
  - Claude edited: `MainActivity.java` (Back handler that returns to Home)
  - Bug fix found by Claude: the space in `CURRENT_FIELDS` (`" weather_code"`) made Open-Meteo return HTTP 400, so Home never updated
  - Strings added by Claude: `forecast_*`, `emoji_*`, `emoji_air_good`
  - Bottom nav with no tab highlighted on Home: explanation only, no code written by Claude. Claude explained why the icon disappeared with `setGroupCheckable(0, false, true)` (Forecast stayed checked, so its navy "selected" icon colour showed on the navy bar without the yellow pill) and suggested unchecking every tab instead. Zi Hao wrote the change in `MainActivity.java`.
- Design decisions by Zi Hao: screen layout (mockup 4.1); Hourly/Daily buttons; current hour first and 24 hours ahead; daily average temperature and average feels-like instead of max/min; daily AQI = worst hour of the day; rain/AQI cards follow the tapped column; 😊 for good air; AQI summary wording. All thresholds come from the existing `WeatherClassifier` (no new ones).
- Changed by member: Zi Hao edited `forecast_fragment.xml` (Hourly/Daily buttons, title, colours), `MainActivity.java` (opens `HomeFragment` after login and Forecast on reselect), and wrote the `aqicard_*` strings. <add any further changes you make after reviewing>
- Verification: Open-Meteo responses checked with `curl` (hourly window, daily means, hourly AQI). Built and run in Android Studio by Zi Hao; the hourly and daily forecast screens work, the Hourly/Daily buttons switch between them, and tapping each column works. Bottom nav: on Home no tab is highlighted, and tapping a tab highlights it again (tested by Zi Hao).

## 2026-12-04 — Daniel — M6 Sign-in, M6 Settings, M3 AI timeout
- Tool: Claude Code
- Prompt(s) (summarised): fix Google sign-in so it works on every teammate's build, not just one; set the AI tip timeout to 5 s to match the AI response time NFR the team chose; "this pops up when i click the sign in with google button, fix it and make it so the ui is fixed too (ie. the classic sign in with google button)"; "backing out while signing in makes it load permanently below the sign in button"; "fix the dropdown too"; then ran /code-review ("just fix the important ones") and /simplify.
- Output used:
  - `app/debug.keystore` (new shared debug key) and the debug `signingConfigs` block in `app/build.gradle.kts`, so every debug build has the same SHA-1. Daniel registered its SHA-1/SHA-256 in the Firebase console and replaced `app/google-services.json` himself.
  - `auth/AuthRepository.java`: switched to `GetSignInWithGoogleOption` (Google's button flow), which works even with no Google account on the phone; accepts both Google ID token credential types.
  - `ui/signin/SignInViewModel.java` (new) and `ui/signin/SignInActivity.java`: sign-in runs in the ViewModel, so the result still arrives after backing out of Google's screen or rotating the phone (fixes the stuck spinner).
  - `layout/activity_sign_in.xml`, `drawable/ic_google_logo.xml` (new): standard "Sign in with Google" button (white, grey border, G logo, uses the existing `Onb.Button` style); guest button is outlined so it shows in light and dark mode.
  - `layout/fragment_settings.xml`, `color/dropdown_selected_item.xml` (new): readable highlight for the selected rain warning time in the alerts dropdown.
  - `tips/ai/AiTipRepository.java` and `docs/ai_tip_prompt_design.md`: timeout 10 s → 5 s.
- Design decisions by Daniel/team: 5 s timeout (team NFR); shared debug key approach; classic Google button look; kept the dropdown fix on that one screen instead of changing theme colours used by other screens.
- Verification: built with `./gradlew assembleDebug`; checked the APK is signed with the shared key. Tested on the emulator (API 37): Google sign-in opens Home; Back on Google's screen shows "Sign-in was cancelled." with no stuck spinner; rotating during sign-in still opens Home; sign out and sign back in; alert settings and health sensitivities save while signed in and survive a restart; dropdown selection readable.

## 2026-12-05 to 12-09 — Ammar Kapadia — M3b Ask CuacaUM, M3a fixes
- Tool: Claude Code
- Prompt(s): build Ask CuacaUM to meet FR3.4–3.6 and NFR1; feed daily campus info to the AI; fix AI timeouts and a refused on-topic question.
- Output used: Claude wrote the Ask CuacaUM code (ask/, ui/ask/), the campus notes script and tests; edits to the AI tip prompt, model and guardrail.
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

## 2026-12-20 — Daniel — M3b Ask CuacaUM fixes (PR #46), M3 Smart Tips cache
- Tool: Claude Code
- Prompt(s) (summarised): which PR or issue to work on first; test PR #46; ran /code-review on PR #46; fix all the findings on a separate branch.
- Output used:
  - `ask/AskRepository.java`: logs which safety category blocks an answer; harassment and hate speech thresholds raised to MEDIUM_AND_ABOVE; also reads health flags from the Firestore profile.
  - `ask/AskContext.java`: forecast hours start from the current time, not the time of the last fetch.
  - `ask/AskFallback.java`, `ui/ask/AskFormatter.java`, `strings_ask.xml` (EN + BM): offline answers handle times without am/pm, "pukul 12 malam" as midnight, and times past the end of the forecast.
  - `ui/ask/AskFragment.java`, `values-ms/strings_ask.xml`: example chips no longer cut off.
  - `tips/ai/AiTipRepository.java`: peak-hour traffic tips aren't shared through the tips cache.
  - New tests in `ask/AskTest.java` and `tips/ai/PeakHourTipTest.java`.
- Design decisions by Daniel: review first, then fix in one pass; fixes on a separate branch; kept the tips cache key format unchanged.
- Verification: build and 111 unit tests pass. On the emulator: 8 of 8 questions got an AI answer (3 of 6 were blocked before); offline time answers correct; chips fit in EN and BM. Profile health flags not tested on a device.

## 2026-12-20 — Daniel — M3 AI tip evaluation fixes (PR #47)
- Tool: Claude Code
- Prompt(s) (summarised): test PR #47; ran /code-review on PR #47; fix both findings and push to the PR.
- Output used:
  - `tips/ai/TipGuardrail.java`: undid the change that skipped small words ("di", "daripada") after a negation, because it let an unsafe Malay thunderstorm tip pass; added "elakkan daripada", "elakkan dari", "elak daripada" and "elak dari" as negations instead.
  - `ui/tips/TipEvaluationRunner.java`, `ui/tips/TipsActivity.java`: the evaluation run is cancelled when the Tips screen closes or rotates.
  - New guardrail test cases in `tips/ai/TipGuardrailTest.java`.
- Design decisions by Daniel: review before merging; fix both findings in one commit on the PR branch.
- Verification: build and 107 unit tests pass. On the emulator: the 30-tip evaluation ran to the end (28 of 30 passed the guardrail) and shared the CSV; after the fix, rotating or leaving the screen stopped all requests.

## 2026-12-20 — Daniel — M7 Emergency Info fixes (PR #52), M3 Tips preview chip
- Tool: Claude Code
- Prompt(s) (summarised): review PR #52 and add a fix for the blank preview chip on the Tips screen; run the TalkBack and large text checks; fix "UM SECURITY" breaking mid-word at large text; check whether #33, #35, #49 and #50 were done; draft the test log from Arieth's notes; "fix whats left after all our discussion so this can be closed".
- Output used:
  - `ui/tips/TipsActivity.java`, `layout/item_preview_chip.xml` (new): preview chips use the Material filter chip style, so a ticked chip shows its text in dark mode.
  - `ui/home/EmergencyInfo.java`: the SOS buttons go one above the other when a word in the label doesn't fit (large text or the BM labels); the SOP card arrow turns and says Collapse/Tutup when a card is open.
  - `layout/home_fragment.xml`: SOP card headers at least 48dp tall; removed the TalkBack-only copy of the heat text.
  - `values/strings.xml`, `values-ms/strings.xml`: "TANDA KETIKAN HABA" → "TANDA PENYAKIT HABA"; added `emergency_sop_collapse`; removed `emergency_sop_heat_body_desc` and stray spaces.
  - `.gitignore`: took `.idea/.name` and `.idea/deviceManager.xml` out of the repo and ignored them.
  - `docs/test_log.md` (new): test log for #50, from Arieth's notes plus Daniel's emulator run.
- Design decisions by Daniel: put the fixes on PR #52; stack the SOS buttons only when the text doesn't fit (picked from three options); fix everything found in testing before closing #50. Malay wording ("PENYAKIT HABA", "Tutup") to be checked by Arieth.
- Verification: on main + PR #52, build and 107 unit tests pass. On the emulator: ticked preview chip readable; SOS buttons side by side at normal sizes and stacked with one-line labels at large text, in EN and BM (phone font 1.0–2.0, app text Normal/Large); heat and haze cards readable at the largest text in EN and BM; card headers 48dp; arrow label changes when a card opens and closes. TalkBack checked through the accessibility tree only; listening on a real phone (T5–T7) still to do.

## 2026-12-23 — Daniel — Crash fixes and code cleanup, all modules (PR #53)
- Tool: Claude Code
- Prompt(s) (summarised): run the app on the emulator for a presentation; stress test it, fix any crashes, and cut the codebase by about 50% while keeping everything the same and working; check that Ask CuacaUM works; test with a signed-in Google account; commit, push and open the PR.
- Output used:
  - `data/repository/WeatherRepository.java`: forecast hours and days with missing values are skipped instead of crashing; also passes the forecast to Smart Tips and Ask CuacaUM itself, so Ask works if the user leaves Home early (`ui/home/HomeFragment.java`).
  - `alerts/AlertCheckWorker.java`, `HazardReport.java`: unreadable weather replies and hazard reports are handled.
  - `MainActivity.java` and the forecast, profile and settings screens: taps while the app is closing are ignored.
  - `ui/forecast/ForecastAdapter.java` (new), `ForecastFragment.java`: one screen and adapter for hourly and daily.
  - `tips/ai/GeminiModel.java` (new): Gemini setup shared by Smart Tips and Ask CuacaUM; prompts and safety settings unchanged.
  - `values/styles.xml` (new): repeated layout code from 12 layouts.
  - `data/campus_graph.json`: now the only copy of the campus map, same data; `app/build.gradle.kts` and `tools/osm_to_graph.py` updated to match.
  - Firestore models use public fields. Removed the photo upload code, Firebase Storage library, placeholder screen, example tests and unused resources.
  - New tests in `data/repository/WeatherRepositoryTest.java`; three docs updated with the new class names.
- Design decisions by Daniel: asked for the cleanup with no change to features; approved each commit and the PR. Routing weights, weather thresholds and AI prompts were not changed.
- Verification: tests run by Claude Code on the emulator; Daniel signed in with Google for the account tests. Build, lint and 110 unit tests pass. 45 screens compared with the old build (English and Malay). Background kills, fast tab switching and 10,500 random inputs offline gave no crashes (run before the Ask CuacaUM fix). With Google: profile, Smart Tips, Ask CuacaUM, saving settings and sign-out work. The repo went from about 60,400 to 19,800 lines, mostly the campus map; app Java is about 7% smaller. Not tested: sending a hazard report, a real phone, a release build.
