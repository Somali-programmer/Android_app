-- TaskFlow Supabase PostgreSQL Schema with Row Level Security (RLS)
-- Paste into your Supabase project SQL Editor before using Push / Pull Sync.

create table if not exists public.tasks (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    local_id bigint not null,
    title text not null,
    description text not null default '',
    status text not null default 'PENDING' check (status in ('PENDING', 'IN_PROGRESS', 'COMPLETED')),
    priority text not null default 'MEDIUM' check (priority in ('LOW', 'MEDIUM', 'HIGH')),
    due_date_millis bigint,
    due_time_minutes integer,
    reminder_enabled boolean not null default false,
    created_at_millis bigint not null,
    updated_at_millis bigint not null,
    unique (user_id, local_id)
);

create table if not exists public.subtasks (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    local_id bigint not null,
    task_local_id bigint not null,
    title text not null,
    is_completed boolean not null default false,
    sort_order integer not null default 0,
    created_at_millis bigint not null,
    unique (user_id, local_id)
);

alter table public.tasks enable row level security;
alter table public.subtasks enable row level security;

create policy "Users can manage own tasks"
    on public.tasks for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

create policy "Users can manage own subtasks"
    on public.subtasks for all
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);
