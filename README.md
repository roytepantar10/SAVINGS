# UVault
Open this folder in Android Studio (Ladybug or newer, JDK 17), let Gradle sync, then Run.
The Gradle wrapper is not included; use Gradle 8.9 or newer.

## Architecture
Kotlin, Jetpack Compose and MVVM. Rules live in `SavingsEngine`; plans, daily records, pauses and
the reminder row are in Room (database v2, with a v1 migration); settings are in DataStore.
No account or backend.

## Features
Fixed and progressive plans, dashboard, all-days list, calendar, insights (from your saved records),
plan history, daily reminder, themes, and unencrypted JSON backup and restore.

## Savings rules
- One open plan (active or paused). Starting another cancels it after confirmation.
- Missed days keep their date, day number and amount.
- Pausing moves unreached days forward on resume. A day already saved never moves.
- Streak: consecutive saved scheduled days; an unsaved today and paused days don't break it,
  late saving repairs it.
- Completion rate: saved days / all days in the plan.

## Backup and restore
A backup is validated in full before anything changes. The previous database and settings are written
to a recovery file first; a failed restore rolls back at once, an interrupted one at the next start.

## Design system
`designsystem/` holds everything visual: `Theme.kt` (light and dark colors, type, shapes), `Components.kt`,
`Visuals.kt` (mark, progress dial, charts) and `VaultIcons.kt`. The device serif is used for headings
and amounts; no fonts are bundled. The package ID, database name and backup format keep their original
`savings` identifiers so existing installs and backup files still work.
