# Architecture

## Data
Room database `qadaa.db` (version 2):
- `qada(day, prayer, done, doneDay, doneAt, note)`, the ledger. One row means a prayer of that day is owed; no row means nothing is owed. `day` is an epoch day.
- `status(id, nameAr, nameEn, kind, color, sortOrder)`, the statuses of the daily log. `kind` is performed, missed or made up and decides what choosing the status does.
- `day_log(day, prayer, statusId, at, note)`, the status chosen for a prayer of a day. The days only keep the id, so renaming or recolouring a status changes it everywhere; deleting a status moves its days to another status of the same kind.

The ledger stays the single source of what is owed. `Cells.opFor` says how the ledger changes when a status is chosen (a missed status adds a pending row, a performed one removes it, a made-up one marks it made up), and `Cells.resolveStatusId` says which status a prayer shows when the log and the ledger disagree (for example a day logged as missed that was later made up from the home screen).

## Balance without dates
Each undated prayer is an ordinary pending row whose `day` is a placeholder far before any real date (`Undated.BASE` upwards, anything below `Undated.LIMIT` counts as undated). Counts, streaks, the estimate, the widget, the reminders and the backup therefore work unchanged; the screens that list real days leave these rows out and show them as "Undated". Because they are the oldest rows, "Oldest first" makes them up first. `Repo.setUndated` sets how many are pending without touching those already made up.

## Completion plan
`Plan` (plain Kotlin) turns what is owed, the finish date, the rest weekdays and an optional daily limit into the number of usable days, the quota per prayer (rounded up), whether the date is possible and the earliest finish when it is not. `Plan.schedule` spreads each prayer over the days so the quotas add up exactly (earlier days get the extra one), `Plan.burnDown` rebuilds what was left on past days from the days prayers were made up, and `Plan.paceFinish` projects the finish from the last 14 days.

## Reminders
Five alarms (one per prayer, in the settings) and one alarm for the daily "close the day" reminder, all inexact (`setAndAllowWhileIdle`), set again each time they fire and after a reboot.

## Releases
See [`incoming/README.md`](../incoming/README.md).
