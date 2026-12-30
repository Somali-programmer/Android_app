# TaskFlow Architecture Plan

## 1. Architecture goals

The architecture should be understandable to a developing engineer, testable, and suitable for a small production-style Android application. Avoid adding abstractions only for appearance. Begin with clear UI and data boundaries; introduce domain use cases and dependency injection when complexity justifies them.

## 2. Target stack

| Concern | Planned technology |
|---|---|
| Android language | Kotlin |
| UI toolkit | Jetpack Compose |
| UI state | ViewModel + StateFlow |
| Async work | Kotlin Coroutines |
| Navigation | AndroidX Navigation Compose, subject to current compatibility verification |
| Backend | Supabase |
| Database | Supabase PostgreSQL |
| Authentication | Supabase Auth |
| Tests | Kotlin test/JUnit and Compose UI testing, versions to be verified |

Dependency versions must be selected from current official documentation and compatibility guidance at implementation time. Do not copy stale version numbers from this plan.

## 3. Logical layers

### Presentation
- Compose screens and reusable UI components
- Navigation graph
- ViewModels
- Immutable UI state and user events

Presentation code renders state and forwards user actions. It should not contain raw SQL or direct privileged backend operations.

### Domain (introduced where useful)
- Business rules and validation
- Domain models
- Use cases for operations that have meaningful orchestration or reusable rules

Do not create a use-case class for every trivial one-line repository call unless it improves clarity.

### Data
- Repository interfaces and implementations
- Supabase data source/client integration
- DTO-to-domain mapping where needed
- Error translation into app-level results

### Backend
- Supabase Auth
- PostgreSQL tables
- RLS policies
- Database constraints and indexes

## 4. Suggested package structure

This is a target structure, not a requirement to create every directory immediately.

```text
app/
  src/
    main/
      java/<package>/
        MainActivity.kt
        TaskFlowApp.kt
        navigation/
        core/
          ui/
          model/
          result/
        feature/
          auth/
            ui/
            data/
          tasks/
            ui/
            domain/
            data/
          profile/
            ui/
            data/
        di/
      res/
    test/
    androidTest/
docs/
supabase/
  migrations/
```

The actual package name and Gradle layout will be confirmed after the Android project is generated.

## 5. Task creation data flow

1. User enters task information in a Compose screen.
2. Screen sends an event to the Tasks ViewModel.
3. ViewModel validates presentation-level input and updates UI state.
4. Repository performs the asynchronous data operation.
5. Supabase Auth supplies the authenticated session.
6. PostgreSQL RLS checks that the row belongs to the authenticated user.
7. Repository maps the result or error.
8. ViewModel emits the updated state.
9. Compose recomposes from the new state.

## 6. State and error handling

Represent screen state explicitly, for example:
- Loading
- Content
- Empty
- Submitting
- Error

Do not silently swallow exceptions. Avoid exposing raw server messages directly to users; log safe diagnostic details and show understandable messages. Never log access tokens, passwords, secret keys, or sensitive user data.

## 7. Architecture boundaries

- Compose UI must not call Supabase directly.
- ViewModels coordinate UI actions and repositories.
- Repositories own remote data access and mapping.
- PostgreSQL constraints and RLS enforce backend integrity and authorization.
- Client-side validation improves UX but is not a security boundary.
- A mobile client is untrusted: any value sent by it must be validated and authorized server-side.

## 8. Architecture decisions still pending

- Exact application package identifier.
- Exact Supabase Kotlin SDK and version.
- Navigation library/version.
- Dependency injection approach (manual construction initially vs. Hilt/Koin later).
- Whether a local database is necessary after the first online-only version.
