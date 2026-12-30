# TaskFlow Database and Security Plan

## 1. Scope

This document describes the intended Version 1 data model and security requirements. It is a design plan only. No Supabase project has been modified and no SQL migration has been executed by this documentation change.

## 2. Authentication and profile model

Supabase Auth owns credentials and authentication identities. The application must not store passwords in its own profile table.

### profiles
| Column | Type | Rules |
|---|---|---|
| id | uuid | Primary key; references auth.users(id), on delete cascade |
| full_name | text | Optional or non-empty according to final UX decision |
| created_at | timestamptz | Not null; default now() |
| updated_at | timestamptz | Not null; default now() |

Profile rows should be created through a carefully reviewed database trigger or an authenticated profile-creation flow. If a trigger is used, it must be minimal, robust against malformed metadata, and tested because trigger failures can affect sign-up.

### tasks
| Column | Type | Rules |
|---|---|---|
| id | uuid | Primary key; generated UUID |
| user_id | uuid | Not null; references auth.users(id), on delete cascade |
| title | text | Not null; trimmed and non-empty |
| description | text | Nullable |
| status | text | Not null; pending, in_progress, or completed |
| due_date | timestamptz | Nullable |
| created_at | timestamptz | Not null; default now() |
| updated_at | timestamptz | Not null; default now() |

Recommended indexes:
- tasks(user_id)
- tasks(user_id, status)
- tasks(user_id, created_at desc), if supported query patterns require it

Final constraints and indexes should be confirmed against actual query requirements before migration.

## 3. Row Level Security

RLS must be enabled on every exposed user-data table.

Expected task policies for the authenticated role:
- SELECT: row user_id must equal auth.uid().
- INSERT: new row user_id must equal auth.uid().
- UPDATE: existing row must belong to auth.uid(), and the resulting row must still belong to auth.uid().
- DELETE: row user_id must equal auth.uid().

An UPDATE policy needs both USING and WITH CHECK. Authenticated role membership alone is not sufficient; ownership must be checked.

Profiles should be readable and updateable only by the matching authenticated user unless a documented product requirement justifies broader access.

## 4. Client key handling

- Use only the current Supabase publishable key (or legacy anon key where required by the verified SDK) in the Android client.
- Never embed service_role keys, secret keys, database passwords, or privileged tokens in the APK, repository, prompts, screenshots, or logs.
- Client-side keys are not secrets; RLS is mandatory.
- Keep local development values out of committed source where possible and document safe configuration.

## 5. Security and correctness tests

Test with at least two separate authenticated accounts:
1. User A creates a task.
2. User B cannot select User A's task.
3. User B cannot update or delete User A's task.
4. User B cannot insert a task claiming User A as owner.
5. User A can perform permitted CRUD operations on their own task.
6. Unauthenticated requests cannot access private task rows.

Also test invalid status values, empty titles, expired sessions, and network errors.

## 6. Deferred security decisions

- Whether profiles need public display or remain private.
- Password reset and email verification UX.
- Session persistence behavior supported by the chosen Android SDK.
- Rate limiting and abuse controls beyond baseline Supabase Auth settings.
- Whether any server-side Edge Function is actually needed. Do not add one without a clear requirement.

## 7. Implementation gate

Before applying a migration:
- Verify current Supabase documentation and SDK guidance.
- Review SQL with the user.
- Confirm the target Supabase project.
- Test policies with separate accounts.
- Keep migration files in version control.
- Do not execute schema changes without explicit authorization.
