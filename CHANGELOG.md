# Changelog

All notable changes are listed here. The newest version is on top.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Release notes on GitHub are taken from the section matching the version.

## [Unreleased]

## [1.1.1]

### Fixed
- The app closed as soon as it was opened: `lifecycle` 2.8.2 does not work with Compose 1.6 in a minified build, so it is now 2.7.0.
- Two compile errors that stopped the release build (the Room `Migration` import and a message after saving the plan as CSV).

## [1.1]

### Added
- **Balance without dates.** Type how many prayers of each type are owed when the days are not known. They are kept as pending prayers older than any date, so they are made up first with "Oldest first", and they take part in the statistics, the widget, the reminders and the backup. The remaining rak'ahs are shown on the home screen and in the statistics.
- **Today.** A daily log of the five prayers with a status for each. The statuses (alone, in congregation, in the main mosque, missed, made up) can be renamed, recoloured, reordered, extended and deleted; the change applies to every day that uses the status. A missed status adds the prayer to the qada ledger by itself, *Close the day* turns every unrecorded prayer into a missed one, and earlier days that were never closed are flagged. An optional daily reminder asks you to record the day.
- **Completion plan.** Choose a finish date, rest days and an optional daily limit. It shows what each day needs (per prayer), today's quota and progress, the recent pace against the plan, a chart of the remaining prayers and the full schedule as CSV. The home screen has a card with today's quota.
- Backups now also hold the statuses and the daily log; backups made by earlier versions still restore.
- Repository setup: CI with a hygiene check, a Release workflow that publishes the minified release APK when a new `VERSION` reaches `main`, Dependabot with the rules for Kotlin, Android Gradle Plugin, Compose BOM, KSP and Room, README in English and Arabic, security policy, code of conduct, contributing guide, issue forms and an MIT license.

### Changed
- The version now comes from the `VERSION` file and `versionCode` follows it (`1.1` gives `10100`).
- The release build is minified and signed with the debug key unless a private key is given as repository secrets. Android refuses to update an installed app when the key differs: export a backup first and restore it after reinstalling.
- The database is now at version 2 (two new tables); existing records are kept.

## [1.0]

- First version: ledger by day and prayer, setup by range, duration or count, records table and log, statistics and achievements, reminders, widget, app lock, CSV and PDF export and backups.
