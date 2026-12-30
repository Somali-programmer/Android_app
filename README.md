# TaskFlow — Native Android Task Manager

TaskFlow is a native Android personal task management application built with Kotlin, Jetpack Compose, Material 3, Room, and DataStore.

## Implemented Features

- **Local Authentication & Session Handling**: Create an account, sign in, sign out, and persist the active session across restarts with salted `PBKDF2WithHmacSHA256` password hashing.
- **Task List & Progress Overview**: View personal tasks with a completion summary card, search bar, sort options (recently updated, due date, priority), and status filter chips (`All`, `Pending`, `In Progress`, `Completed`).
- **Task CRUD & Details**: Create, edit, delete (with confirmation dialog), quick-cycle task status, assign priority (`Low`, `Medium`, `High`), and attach due dates via a date picker.
- **User Profile**: View task breakdown chart (custom Canvas ring), edit display name and bio, switch theme mode (`System`, `Light`, `Dark`), and sign out.
- **Adaptive Layout**: Supports compact phones (`NavigationBar` + full-screen detail) as well as wider screens (`NavigationRail` + list-detail split pane).

## Architecture

- **UI**: Jetpack Compose + Material 3 with local bundled Google Fonts (`Outfit`, `Plus Jakarta Sans`, `JetBrains Mono`) and edge-to-edge inset handling.
- **State & Navigation**: MVVM (`ViewModel` + `StateFlow` / `collectAsStateWithLifecycle`) and type-safe Navigation Compose routes (`@Serializable`).
- **Persistence**: Room (`users` and `tasks` tables with per-user foreign key isolation) and DataStore Preferences (active session and theme preference).
- **Repository Boundary**: `AuthRepository` and `TaskRepository` interfaces isolate local storage so a remote backend (such as Supabase/PostgreSQL or Firebase) can be swapped in cleanly later.

## Limitations & Notes

- **Local-only storage**: Firebase setup was declined, so accounts and tasks are stored on-device only without cloud sync across devices.
- **Deferred items**: Remote backend sync, realtime updates, push notifications, file attachments, and analytics remain outside v1 scope.
