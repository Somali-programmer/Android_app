# TaskFlow Project Roadmap

## 1. Product objective

Build a small, secure, native Android task-management application while developing the skills required for full-stack software engineering. The project is also a guided learning environment: each feature is built first, then its code, architecture, and underlying concepts are studied and reviewed.

## 2. Product scope — Version 1

### User capabilities
- Create an account and sign in.
- Sign out and restore a valid session.
- View only their own tasks.
- Create, view, edit, and delete tasks.
- Change a task status.
- View and update basic profile information.

### Task fields
- Title (required)
- Description (optional)
- Status: pending, in_progress, completed
- Due date (optional)
- Created and updated timestamps

### Not included in Version 1
- Team workspaces or shared tasks
- Attachments and image uploads
- Push notifications
- Realtime subscriptions
- Offline-first conflict resolution
- Payments or subscriptions
- iOS application
- Administrative dashboard

## 3. Delivery phases and acceptance criteria

### P0 — Repository and project foundation
Tasks:
- Establish project documentation and decision log.
- Confirm repository branch strategy.
- Verify Google AI Studio Android project creation and GitHub workflow on the Android phone.
- Create a minimal Kotlin + Jetpack Compose project.
- Confirm the project can build and render a starter screen.

Acceptance:
- Android project files exist in the repository.
- The starter app opens in the supported preview/emulator or on the physical device.
- Build workflow and limitations are documented.
- No backend credentials are committed.

### P1 — UI prototype
Tasks:
- Define navigation destinations and app theme.
- Build sign-in and sign-up screens.
- Build task list and task detail screens.
- Build create/edit task form.
- Build profile screen.
- Use local sample data only.

Acceptance:
- Navigation works between all Version 1 screens.
- Forms validate required fields.
- Loading, empty, and error states have designed UI.
- No fake backend behavior is presented as real persistence.

### P2 — Kotlin and Compose foundations
Tasks:
- Review Kotlin types, nullability, data classes, and sealed types.
- Understand composables, recomposition, state hoisting, and UI state.
- Introduce ViewModels and lifecycle-aware state collection.
- Use coroutines for asynchronous work.
- Explain navigation and lifecycle behavior.

Acceptance:
- The developer can explain the purpose of each main source folder and key class.
- UI state is not scattered across unrelated composables.
- No network operation blocks the main thread.

### P3 — Supabase backend integration
Tasks:
- Confirm the Supabase project and its ownership.
- Verify the current supported Kotlin client and Android setup from official documentation.
- Define database schema and migration.
- Configure Supabase Auth.
- Implement task CRUD through a repository.
- Enable and test RLS policies.

Acceptance:
- A user can sign up, sign in, and sign out.
- Tasks persist in PostgreSQL.
- User A cannot read, update, or delete User B's tasks.
- Only publishable/anon client credentials are used in the app; service-role and secret keys are never shipped.

### P4 — Architecture refinement
Tasks:
- Separate UI, data, and domain responsibilities where useful.
- Add repository interfaces and implementations.
- Define explicit UI states and error mapping.
- Add dependency injection only when it improves clarity and testability.
- Document data flow for authentication and task operations.

Acceptance:
- UI does not directly own database access.
- Business rules can be tested independently of Compose screens.
- Dependencies and architectural decisions are documented.

### P5 — Advanced mobile capabilities (after V1)
Tasks:
- Evaluate local persistence and offline behavior.
- Add realtime updates only if the product needs them.
- Add notifications with permission handling.
- Add file uploads only with a clear storage and access policy.

Acceptance:
- Each capability has a documented user need, threat model, and test plan before implementation.

### P6 — Quality and security
Tasks:
- Unit-test business rules and ViewModels.
- Test important UI flows.
- Test RLS with multiple authenticated users.
- Test expired sessions, network failure, empty results, and invalid input.
- Review dependency versions and Android permissions.

Acceptance:
- Critical user flows have repeatable tests.
- Security tests demonstrate cross-user isolation.
- Known limitations are documented.

### P7 — Release preparation
Tasks:
- Configure app identity and release build.
- Produce and test an APK for direct device testing.
- Prepare AAB only if Google Play distribution is intended.
- Review signing-key handling and release checklist.
- Finalize technical documentation.

Acceptance:
- Release build installs and core flows work on a physical Android device.
- Signing secrets are not committed.
- Release notes and known issues are recorded.

## 4. Build-first learning loop

For each feature:
1. Define the user-visible behavior and acceptance criteria.
2. Ask AI to implement the smallest working slice.
3. Inspect the changed files and identify dependencies.
4. Run or preview the app and test the behavior.
5. Ask why the code works; study one concept at a time.
6. Refactor or rebuild one part without blindly copying AI output.
7. Commit the verified change and update progress.

## 5. Definition of done

A feature is done only when:
- Its behavior matches the acceptance criteria.
- Loading, empty, success, and failure states are handled where relevant.
- Security and privacy implications have been considered.
- The code has been reviewed and understood.
- Tests or documented manual checks pass.
- Documentation and progress status are updated.
