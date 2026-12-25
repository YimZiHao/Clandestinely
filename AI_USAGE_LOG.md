# AI Usage Log

UM AI policy Level 2 (limited use). One entry per AI-assisted session that produced code or design used in the project (see README §10).

## 2026-11-02 — Zi Hao — Project setup (Kotlin → Java switch)
- Tool: Claude Code
- Prompt(s): "I started this project in kotlin. Now I wanna switch to java. Help me move the changes into ClandestinelyJava"; "Push branch"; "Logged in, retry".
- Output used: Claude moved the repo history, `README.md` and `docs/` into the new Java + XML project (created by Zi Hao in Android Studio), renamed the package `clandestinelyjava` → `clandestinely` in the Gradle files, manifest, strings, themes and example tests, and committed it as one commit on branch `switch-to-java` ("chore: switch project from Kotlin/Compose to Java/Views"). Pushed after Zi Hao signed in to GitHub again.
- Design decisions by team: Java + XML instead of Kotlin + Compose (PROJECT_PLAN §11).
- Verification: `./gradlew assembleDebug testDebugUnitTest` passed. Not run on an emulator in that session. Merged into `main` in PR #5.

## 2026-11-08 — Daniel Vivian Menezes — M6 Onboarding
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

## 2026-11-09 — Zi Hao — M1 Weather (Home screen layout, weather summary)
- Tool: Claude Code
- Prompt(s) (summarised): "how do I design this as a fragment? Just the circled part?"; constraints for each element from the mockup; text size and centring; "What's a MaterialCardView?"; card sizes and "What should i do if I want the rectangle to change size when theres an alert"; "gimme the xml file"; "follow this colour scheme using the colour already in the project"; "What's the code for my textviews to call the api using weather repository"; "all home_ can't be resolved"; "Why is AQI unavailable also why is it updated at 11 oclock"; where to store the weather summaries; "can't resolve weather_code"; "can you add emojis to the summary message?"
- Output used:
  - Claude wrote: `layout/home_fragment.xml` (weather card + alert/tip card, uses existing theme colours), `drawable/bg_home_outer.xml`
  - Claude edited: `values/strings.xml` (`home_*` strings, emoji at the start of each `summary_*` string), `ui/home/HomeFragment.java` (matched Zi Hao's renamed `TV…` view ids)
  - Explanations only (Zi Hao wrote the code): Repository → ViewModel → Fragment data flow; AQI bug (`getHazeApi()` used the forecast base URL); keeping summaries in `strings.xml` (offline, translatable); creating the `data/weather` package and `WeatherClassifier`; passing `weather_code` through `ForecastResponse` → `CurrentWeather`.
- Design decisions by Zi Hao: Home layout from the mockup, summary wording, emoji choice. Weather thresholds come from the team's `docs/weather_rules.md`.
- Verification: resources compiled (`./gradlew` resource check) and `HomeFragment` compiled after the id fix. <Zi Hao: add how you tested it in Android Studio>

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

## 2026-11-13 — Zi Hao — M2 Alerts (WorkManager background alert check, FR2.1–2.3)
- Tool: Claude Code
- Prompt(s) (summarised): "What do I have to do for m2?"; "What do I need in WorkManager and where is it"; "what is left to do for work manager?"; "do all steps for me. Don't build"; a pasted Logcat output; "is there quite hours?"; (2026-11-15) "How do I test this alert?"; "where should I set the state?"; adb `jobscheduler` errors; "There's no notification the second time"; "shouldn't a card pop out when theres an alert?"; "write me a pr message which includes What? in bold and How to Test? also in bold".
- Output used:
  - Zi Hao added the WorkManager entries to `gradle/libs.versions.toml` himself, following Claude's explanation.
  - Claude wrote: `alerts/AlertCheckWorker.java` (every 15 min: loads `AlertPrefs`, fetches the hourly forecast and AQI, classifies with the existing `WeatherClassifier`, skips repeats, respects quiet hours, posts the notification)
  - Claude edited: `app/build.gradle.kts` (`implementation(libs.androidx.work)`), `CuacaApp.java` ("Weather alerts" notification channel), `values/strings.xml` (channel and notification strings), `data/repository/WeatherRepository.java` (public `LAT`, `LON`, `TIMEZONE` so the worker checks the same place), `MainActivity.java` (schedules the worker after sign-in)
  - Explanations: how quiet hours work, testing with `adb shell cmd jobscheduler run -f -n androidx.work.systemjobscheduler …`, why forced runs were skipped ("executed before schedule"), heads-up notifications need `IMPORTANCE_HIGH`. Claude drafted the PR description for `feature/m2`.
- Design decisions: no new thresholds (states come from `WeatherClassifier` / `docs/weather_rules.md`); 60-minute rain window from FR2.1; 15-minute interval is WorkManager's minimum.
- Verification: Claude checked the worker's two API requests against Open-Meteo (no build, as asked). Zi Hao ran it on the emulator: the worker was scheduled after sign-in, ran, and posted "Notified: rain" (Logcat, 2026-11-15), using a temporary test line Zi Hao added to force the state (removed before commit). <Zi Hao: add any further changes>

## 2026-11-18 — Zi Hao — M1 Weather (debugging empty Home card on Ammar's phone)
- Tool: Claude Code
- Prompt(s) (summarised): "This happened on Ammar's phone" (screenshot of the empty Home weather card); a pasted bug summary (Samsung SM-A566B, Android 17); "resolve the .gitignore conflict"; "wheres weatherviewmodel?"; "where is forecast onResponse"; "Log.d("WX", "AQI failed: " + t); What's t and where should I put this?"; two pasted Logcat outputs.
- Output used:
  - Claude resolved the `.gitignore` merge conflict (both sides added the same `appInsightsSettings.xml` rule; kept the `main` version). Zi Hao made the merge commit.
  - Explanations only: traced `WeatherViewModel` → `refresh()` → forecast/AQI callbacks → `publish()` → `showWeather()`; where to put the `Log.d("WX", …)` debug lines (Zi Hao added them); what Retrofit's `Throwable t` is; reading the logs (data reached Home; the TextView measured zero width).
- Verification: debug logs from Ammar's phone showed the weather data arriving and `setText` running. The root cause wasn't confirmed in this session. <Zi Hao: add the final fix and who made it>

## 2026-12-04 — Daniel Vivian Menezes — M6 Sign-in, M6 Settings, M3 AI timeout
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

## 2026-12-18 — Zi Hao — Week 10 diagrams (architecture, integration, demo scenario, routing)
- Tool: Claude Code
- Prompt(s): "Based on the project, can you draft the diagrams needed for my week 10 sprint? Connect to draw.io make sure every diagram has a draw.io link that I can use to edit"
- Output used: `docs/diagrams/build_diagrams.py` (generator), `docs/diagrams/1_architecture.drawio`, `2_integration.drawio`, `3_demo_sequence.drawio`, `4_routing.drawio`, `docs/diagrams/LINKS.md` (draw.io edit links). Drafts only. Every box was taken from existing classes, `docs/weather_rules.md` and `docs/firestore_schema.md`. No new thresholds or weights; routing weights are shown as symbols, with the in-code placeholder values marked as placeholders. Items not yet in the code (auto-recommend route mode, hazard edge penalty, "why this route" chip) are drawn as dashed red boxes.
- Verification: XML parsed, and each link opened in app.diagrams.net and checked for layout. <Zi Hao: add what you changed in draw.io; Daya to review diagram 4 before the report>
