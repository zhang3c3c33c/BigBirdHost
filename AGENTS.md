# Repository Guidelines

## Project Structure & Module Organization

This is a single-module Android application. Root Gradle files (`settings.gradle.kts`, `build.gradle.kts`, and `gradle/libs.versions.toml`) define plugins and shared dependency versions. Application code, packaging, and dependencies live under `app/`.

- `app/src/main/java/com/example/hrhostclone/`: Kotlin source organized under `core/`, `data/`, `device/`, `runtime/`, and `ui/`; `MainActivity.kt` is entry-only.
- `app/src/main/res/`: themes, strings, launcher assets, and Android XML resources.
- `app/src/test/`: JVM unit tests.
- `app/src/androidTest/`: device/emulator instrumentation tests.
- `API_HANDOFF.md`: current runtime behavior, known gaps, and sensitive implementation anchors. Read it before changing input handling.

Keep generated output (`build/`, `.gradle/`, `.cxx/`), `local.properties`, imported models, and private runtime data out of version control.

## Build, Test, and Development Commands

Run commands from the repository root on Windows:

```powershell
.\gradlew.bat :app:compileDebugKotlin  # Fast Kotlin compile check
.\gradlew.bat :app:assembleDebug       # Build the debug APK
.\gradlew.bat :app:testDebugUnitTest   # Run host-side JUnit tests
.\gradlew.bat :app:connectedDebugAndroidTest # Run tests on a device/emulator
.\gradlew.bat :app:lintDebug           # Run Android lint
```

Use JDK 17 or newer and an Android SDK supporting compile SDK 36. Application source/target compatibility remains Java 11, and the APK targets `arm64-v8a` devices.

## Coding Style & Naming Conventions

Follow Kotlin conventions: four-space indentation, trailing commas in multiline declarations, `PascalCase` for types and composables, `camelCase` for functions/properties, and `UPPER_SNAKE_CASE` for constants. Keep UI in its feature package and route persistent state through ViewModels and repositories. There is no repository-specific formatter; use Android Studio formatting and treat lint warnings as actionable.

When editing MAKCU button parsing, keep the serial and USB-session implementations behaviorally synchronized. Preserve zero-mask release handling and existing timeout semantics described in `API_HANDOFF.md`.

## Testing Guidelines

Name tests `*Test.kt` and test methods after observable behavior, such as `zeroMask_releasesHeldButton`. Add JVM tests for parsers, JSON configuration, and pure tracking logic; reserve `androidTest` for USB, Android framework, Compose, or device behavior. No coverage threshold is configured, but new logic should include focused regression tests. Hardware claims require explicit device evidence and must not be inferred from a successful build.

## Commit & Pull Request Guidelines

This checkout has no `.git` history, so no project-specific commit convention can be verified. Use concise imperative subjects with an optional scope, for example `fix(usb): accept zero-mask release frames`. Keep commits narrowly functional. Pull requests should describe behavior changes, list commands run, link relevant issues, and include screenshots for UI changes. Call out required hardware, model files, or optional `app/libs/neuropilot.aar` when validation depends on them.
