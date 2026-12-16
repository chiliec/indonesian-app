# Lancar — Indonesian Vocabulary Trainer (KMP)

Offline iOS + Android vocabulary trainer. Kotlin Multiplatform + Compose Multiplatform.
No backend. Content and audio are bundled resources. The only runtime network call is `platform/Analytics.kt` (fire-and-forget screen-view POST to self-hosted Umami; off by default, enabled only in `MainActivity`/`MainViewController`, never in tests). Any other network code must also update `docs/privacy.html`, the store copy and the Data safety / App Privacy answers.

## Architecture (enforced)
UI (Compose, immutable UiState, one ViewModel per screen, unidirectional data flow)
→ domain (pure Kotlin: QuestionFactory, MasteryCalculator)
→ data (ContentRepository = bundled JSON; ProgressRepository = SQLDelight)
→ platform (AudioPlayer, ReminderScheduler + SQLDelight DriverFactory via expect/actual, androidMain/iosMain only).

- `domain` imports nothing from ui/data/platform/Android/iOS/Compose.
- All randomness goes through an injected `kotlin.random.Random`.
- Mastery: card mastered when `correct > 0`. Module % = mastered/total.
- Audio is `.m4a` only. Regenerate content via `content-prep` (see docs/content-pipeline.md).

## Build & test
- Android: `./gradlew :composeApp:assembleDebug`
- iOS (framework only): `./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64`
- iOS (full app): `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'platform=iOS Simulator,id=<sim-id>' build`
- iOS (run on simulator): `xcrun simctl install <sim-id> <app-path> && xcrun simctl launch <sim-id> cx.viz.lancar`
- Tests: `./gradlew :composeApp:testDebugUnitTest`
- Tests on Kotlin/Native: `./gradlew :composeApp:iosSimulatorArm64Test` (same `commonTest`; get a database with `testDriver()`, never a JVM driver directly)

## Environment requirements
Java 21 is required. Set JAVA_HOME before every Gradle command:
```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
```
Do NOT use `$(/usr/libexec/java_home -v 21)` — it does not locate this Homebrew install.

Android SDK: `/opt/homebrew/share/android-commandlinetools` (Homebrew install; set in
`local.properties` as `sdk.dir`). ANDROID_HOME is auto-detected from `local.properties`
by the Android Gradle plugin; no explicit export needed.

Always run `./gradlew` from the repo root (`/Users/babin/Develop/Pet/indonesian-app/`).

## iOS-specific gotchas (learned during launch)

- **iOS host uses UIKit lifecycle** (`AppDelegate` + `SceneDelegate`), not SwiftUI `@main`.
  `SceneDelegate` sets `MainViewControllerKt.MainViewController()` as `window.rootViewController`.
  Do not revert to SwiftUI — CMP's PlistSanityCheck requires `UISceneDelegateClassName` in plist.
- **PlistSanityCheck is enabled** (default). The NSArray OOB crash in CMP's own check code on
  arm64 simulator was a **CMP 1.8.0** bug; **fixed by bumping to CMP 1.8.2**. `MainViewController`
  no longer passes `enforceStrictPlistSanityCheck = false`. Verified: app launches on the sim.
- **`Info.plist` must have** `CADisableMinimumFrameDurationOnPhone = true` (CMP requirement) and
  `UIWindowSceneSessionRoleApplication` with `UISceneDelegateClassName` (UIKit scene lifecycle).
- **JSON deserialization on K/N**: use `ListSerializer(Card.serializer())` explicitly — do NOT use
  `decodeFromString<List<Card>>()`. The generic-inferred path crashes in the naming-strategy
  annotation lookup on arm64 (null deref in `kotlin.Any#equals`). Also set `useAlternativeNames =
  false` in the `Json` config.
- **TextField tap crash (fixed in 1.0.3)**: on-device (arm64e) the app crashed with
  `EXC_BAD_ACCESS` the moment any `TextField` was focused — inside CMP's own
  `ComposeSceneMediator.startInputMethod` coroutine path, not app code. Sim never reproduced it.
  Fix: **CMP 1.8.2 → 1.9.3** (rewrote iOS text input). 1.9.3 pulls **kotlinx-datetime 0.7.1**,
  which moved `Clock` to the stable `kotlin.time.Clock` (`@OptIn(ExperimentalTime)`); datetime is
  now pinned to 0.7.1. Kotlin stays 2.2.20; resolved coroutines stays 1.9.0 (not the cause).
- **SQLite**: `libsqlite3.tbd` must be in the Xcode Frameworks build phase.
- **Simulator IDs are not stable** (wiped by disk cleanups/resets) — get the current one with
  `xcrun simctl list devices`.
- **Xcode 27 has no Simulator.app** — the device window is `open -a DeviceHub`. `idb` taps do nothing
  there; drive the UI with the XCUITest script runner in `tools/ui-drive/` instead
  (`run.sh` also captures the store screenshots). `simctl` install/launch/screenshot still work.

## Agent skills
Match this project's module name `composeApp` and package `cx.viz.lancar`.

## Shipped features
- **Onboarding** (2-step: welcome + optional name) — gates first cold start
- **App shell** (5-tab floating pill bar: Beranda, Kursus, Kartu, Progres, Profil)
- **Profile** — edit name, pick accent color (terracotta/green/blue), reset progress (card mastery + Kursus lessons), replay onboarding, about
- **Accent theming** — `Accent` enum + `LocalAccentColor` CompositionLocal; persisted via `SettingsRepository`
- **Study reminders** — local notifications only (no network): `platform/ReminderScheduler` (WorkManager on Android, `UNUserNotificationCenter` on iOS). `domain/planReminders` queues one per day for 7 days, skipping a day already studied; study call sites only stamp `last_studied_day` (`AppModule.markStudied`), the queue is rebuilt on app background (`ON_STOP` in `App.kt`) and on toggle/time change. Off by default; switch + time in Profil, optional onboarding step 3.
- **Kursus** — 15-lesson guided course (Bisa Bahasa), `course.json`, linear unlock, 4 exercise types; progress in `lesson_progress`

## Out of scope (still deferred) — clean seams exist for later
Scenarios / Claude role-play, accounts/sync, monetization, sentence audio.
(Speech in/out and Leitner review have shipped: `platform/SpeechRecognizer`,
`SpeechSynthesizer`, `domain/LeitnerScheduler`.)
