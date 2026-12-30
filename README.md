# TaskFlow — Native Android Full-Stack Learning Project

TaskFlow is the first native Android project in a structured, build-first learning path toward full-stack software engineering.

The application will let users register, sign in, and manage personal tasks. It is intentionally scoped as a small but realistic product so that Android UI, application architecture, backend integration, database design, authentication, and security can be learned through implementation.

## Project direction

- **Platform:** Native Android
- **Language:** Kotlin
- **UI:** Jetpack Compose
- **Architecture target:** MVVM with a Repository boundary; introduce domain/use-case abstractions when justified
- **Backend:** Supabase
- **Database:** PostgreSQL
- **Version control:** GitHub
- **Primary development constraint:** Android phone only; no desktop computer assumed

## Start here

1. Read [Project Roadmap](docs/PROJECT_ROADMAP.md).
2. Read [Architecture Plan](docs/ARCHITECTURE.md).
3. Read [Database and Security Plan](docs/DATABASE_SECURITY.md).
4. Read [Mobile-Only Workflow](docs/MOBILE_WORKFLOW.md).
5. Track execution in [Project Progress](docs/PROJECT_PROGRESS.md).
6. Review decisions in [Architecture Decision Log](docs/DECISIONS.md).

## Scope

### Version 1

- Authentication: sign up, sign in, sign out, and session handling
- Task list and task details
- Create, edit, and delete tasks
- Task statuses: Pending, In Progress, and Completed
- Basic user profile

### Explicitly deferred

Offline-first synchronization, realtime subscriptions, push notifications, file uploads, advanced analytics, and iOS support are not part of the first release. They may be considered after the core application is tested and understood.

## Engineering principles

- Build a working vertical slice before expanding features.
- Treat AI-generated code as a draft that must be reviewed and understood.
- Keep secrets and privileged backend keys out of the mobile application.
- Enforce user data isolation with PostgreSQL Row Level Security (RLS).
- Verify current Android and Supabase documentation before selecting dependency versions or implementing integrations.
- Keep changes small, documented, and traceable through Git commits.

## Current status

The repository is being prepared with planning and governance documents. Android source code, Supabase schema, and release artifacts have not yet been implemented.

See [Project Progress](docs/PROJECT_PROGRESS.md) for the authoritative status.
