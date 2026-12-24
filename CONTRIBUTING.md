# Contributing

Thanks for helping improve Qadaa! A few simple rules keep the project tidy.

## Getting started
1. Install Android Studio (Ladybug or newer) and JDK 17.
2. Fork and clone the repository, then open it in Android Studio.
3. Run the unit tests and build: `gradle testDebugUnitTest assembleRelease` (JDK 17, Android SDK 34, Gradle 8.9 or newer).
   The Gradle wrapper script is not committed: run `gradle wrapper --gradle-version 8.9` once if you want `./gradlew`.

## Guidelines
1. **Open an issue first** for anything bigger than a small fix, so we can agree on the approach.
2. **Keep the logic in plain Kotlin files** (`Plan.kt`, `Cells.kt`, `Undated.kt`) with a unit test, free of Android classes.
3. **Texts:** every user-visible text is written in Arabic and English with `tr("...", "...")`.
4. **Data safety:** the database holds people's own records. A change to the schema needs a Room migration, and a backup made by an older version must still restore.
5. **No network access.** The app deliberately declares no `INTERNET` permission; pull requests adding one will not be accepted.
6. **Religious content:** the app does not issue rulings. Anything that depends on a school of thought is an option the user chooses.
7. **Dependencies:** only AndroidX, Compose, Room, WorkManager, Biometric and Glance. Please do not add libraries without discussing it.
8. **Changelog:** add a line under `## [Unreleased]` in `CHANGELOG.md`.
9. **Commits:** short imperative subject, details in the body.

## What CI checks
Every push to `main` and every pull request runs:
- unit tests, the minified release build and an Android lint report (the lint step reports but does not fail the run yet);
- a repository hygiene check: required files exist (including `VERSION`), `VERSION` is valid and has a section in `CHANGELOG.md`, Gradle reads the version from it, the manifest has no `INTERNET` permission, no placeholder owner such as `OWNER` is left in the docs, no signing or secret files are tracked, and relative links in Markdown files point to existing files.

## Releases
Releases are built by the **Release** workflow, see [`incoming/README.md`](incoming/README.md). Maintainers change `VERSION` and add the matching section to `CHANGELOG.md`.
