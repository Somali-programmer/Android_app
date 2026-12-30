# TaskFlow — Native Android Task Manager

TaskFlow is a native Android personal task management application built with Kotlin, Jetpack Compose, Material 3, Room, and DataStore — with an optional configurable Supabase REST sync layer.

## Implemented Features

- **Local Authentication & Session Handling**: Create an account, sign in, sign out, and persist the active session across restarts with salted `PBKDF2WithHmacSHA256` password hashing.
- **Task List, Swipe Actions & Undo**: View personal tasks with a completion summary card, search (titles, notes, and subtasks), sort (recently updated, due date/time, priority), status filter chips (`All`, `Pending`, `In Progress`, `Completed`), swipe-right to complete/reopen, swipe-left to delete, and Undo snackbars for both status changes and deletions.
- **Subtasks & Checklists**: Add, check off, and remove subtasks inside each task detail view with live progress bars and compact checklist counters on task cards.
- **Due Times & Local Reminder Notifications**: Attach optional due dates and times (`TimePicker`), toggle local reminders (`AlarmManager` inexact alarms + `NotificationChannel`), and handle Android 13+ notification permissions gracefully.
- **JSON Backup & Restore**: Export and import tasks, nested subtasks, and reminder settings via Android's zero-permission Storage Access Framework (`CreateDocument` / `OpenDocument`).
- **Configurable Supabase REST Backend**: Configure your own Supabase Project URL and Anon/Publishable Key inside **Profile → Supabase REST backend**, test connectivity, sign in via Supabase Auth, and push/pull tasks and subtasks over PostgREST. Includes `/supabase/schema.sql` with PostgreSQL tables and Row Level Security (RLS) policies.
- **User Profile & Adaptive Layout**: View task breakdown ring chart, edit display name and bio, switch theme mode (`System`, `Light`, `Dark`), and adapt cleanly between phone (`NavigationBar`) and tablet (`NavigationRail` + list-detail split pane).

## Architecture

- **UI**: Jetpack Compose + Material 3 with local bundled Google Fonts (`Outfit`, `Plus Jakarta Sans`, `JetBrains Mono`) and edge-to-edge inset handling.
- **State & Navigation**: MVVM (`ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`) and type-safe Navigation Compose routes (`@Serializable`).
- **Persistence**: Room v2 (`users`, `tasks`, and `subtasks` with explicit `MIGRATION_1_2` and per-user foreign-key isolation) + DataStore Preferences (session, theme, and Supabase configuration).
- **Remote Sync**: Zero-hardcoded-secrets `SupabaseRestClient` (`HttpURLConnection` + `kotlinx.serialization`) communicating with `/auth/v1/*` and `/rest/v1/*`.
