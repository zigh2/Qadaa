<div align="center">

# Qadaa · قضاء

**Track the prayers you owe, make them up with a plan, and keep a daily log of the ones you pray.**

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF)
![No internet](https://img.shields.io/badge/internet-not%20used-success)
![License](https://img.shields.io/badge/license-MIT-blue)
[![CI](https://github.com/zigh2/Qadaa/actions/workflows/ci.yml/badge.svg)](https://github.com/zigh2/Qadaa/actions/workflows/ci.yml)
[![Latest release](https://img.shields.io/github/v/release/zigh2/Qadaa)](https://github.com/zigh2/Qadaa/releases/latest)

**English** · [العربية](README.ar.md)

</div>

> Qadaa is a tracking tool. It does not give religious rulings. Where scholars differ (the order of making up prayers,
> which extra types need qada) the app lets you choose, and you should ask a scholar you trust.

## Features

| | |
|---|---|
| **Ledger** | One row for each prayer of each day: pending or made up, with the day it was made up and an optional note. Add a prayer with one tap, undo it, or make up a whole day. |
| **Setting up what you owe** | By a date range, by a duration (years, months), or by a count. Missed periods can be added, removed and recalculated later. |
| **Balance without dates** | When you know how many prayers are owed but not when, type the number of each prayer. They count as older than any date, stay in the statistics and the backup, and the remaining rak'ahs are shown. |
| **Today** | The five prayers of a day, each with a status you choose: alone, in congregation, in the main mosque, missed, made up... The statuses are yours to rename, recolour, reorder and extend, and a change applies to every day that uses it. A missed prayer goes to the ledger by itself; *Close the day* turns every unrecorded prayer into a missed one, and earlier days that were never closed are flagged. |
| **Completion plan** | Pick the date you want to finish by, the rest days and an optional daily limit. You get what each day needs (per prayer), today's quota and progress, your recent pace against the plan, a chart of the remaining prayers and the full schedule as CSV. |
| **Records** | A table by day and prayer, and a log of what was made up, with filters, notes and CSV import. |
| **Statistics** | Totals, daily average, streaks, expected finish date, charts by day, week and month, progress by year of the missed prayers, remaining rak'ahs, and achievements. |
| **Extra types** | Witr, fasting and the rawatib can be tracked in the same way. |
| **Reminders** | After each prayer, a reminder to record your prayers at a time you choose, quiet hours and a daily limit. |
| **Widget** | Quick add from the home screen. |
| **Private** | No internet permission, no ads, no analytics. Optional app lock with fingerprint or device PIN. |
| **Backup** | JSON backup and restore (ledger, statuses and daily log), automatic daily backups, CSV and PDF export. |

## Install

Download the APK from the **[latest release](https://github.com/zigh2/Qadaa/releases/latest)** and install it on Android 8.0 or newer.
Each release has a single file named `Qadaa-v<version>.apk` (the current version is on the *Latest release* badge above), and its SHA-256 is in the release notes.

> **Before updating:** export a backup (*Settings → Data*). Android only installs an update over an installed app when both were signed with the same key,
> and releases are signed with a temporary key until a private one is set up (see [`incoming/README.md`](incoming/README.md#signing)).
> If the update is refused, uninstall, install the new APK and restore the backup.

## Build locally

```bash
gradle testDebugUnitTest        # unit tests
gradle assembleRelease          # Gradle 8.9+, JDK 17, Android SDK 34
```

The Gradle wrapper script is not committed: use an installed Gradle 8.9 or newer, or run `gradle wrapper --gradle-version 8.9` once.

## Releases

Releases are built by GitHub Actions; the details are in [`incoming/README.md`](incoming/README.md). In short: when a new version in
the [`VERSION`](VERSION) file reaches `main` (a normal push or a sync), the workflow runs the unit tests, builds the minified release
APK and publishes a Release with `Qadaa-v<version>.apk`, the notes from [`CHANGELOG.md`](CHANGELOG.md) and the SHA-256.
A release can also be started by hand from the *Actions* tab, or by dropping a project zip into `incoming/`.
If the version already has a release, nothing happens. `scripts/pack.sh` makes a project zip (`dist/Qadaa-v<VERSION>.zip`).

## Project layout

```
app/src/main/java/com/qadaa/app/
 ├─ Model.kt, Repo.kt      Room database (ledger, statuses, day log) and the operations on it
 ├─ Logic.kt, Undated.kt   dates and counts, the undated balance and rak'ahs
 ├─ Plan.kt, Cells.kt      completion plan and the rules that tie statuses to the ledger (plain Kotlin, unit tested)
 ├─ Home, Today, Records, Stats, Plan, Status and Undated screens, Settings, Periods
 └─ Backup.kt, Reminders.kt, Widget.kt
```

## Contributing and security

Issues and pull requests are welcome, see [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md).
To report a vulnerability, see [SECURITY.md](SECURITY.md).

## License

MIT, see [LICENSE](LICENSE).
