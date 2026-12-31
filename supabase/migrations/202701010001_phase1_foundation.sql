-- EduResearch Hub Phase 1 foundation
-- Additive only: no existing tables or user data are dropped or rewritten.
create extension if not exists pgcrypto;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text,
  academic_level text,
  institution_id uuid,
  department_id uuid,
  programme text,
  research_interests text[] not null default '{}',
  country text not null default 'Nigeria',
  onboarding_completed boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.universities (
  id uuid primary key default gen_random_uuid(),
  name text not null,
  country text not null default 'Nigeria',
  website text,
  created_at timestamptz not null default now(),
  unique (name, country)
);

create table if not exists public.departments (
  id uuid primary key default gen_random_uuid(),
  institution_id uuid not null references public.universities(id) on delete cascade,
  name text not null,
  created_at timestamptz not null default now(),
  unique (institution_id, name)
);

alter table public.profiles
  add constraint profiles_institution_fk foreign key (institution_id)
  references public.universities(id) on delete set null;
alter table public.profiles
  add constraint profiles_department_fk foreign key (department_id)
  references public.departments(id) on delete set null;

create table if not exists public.user_roles (
  user_id uuid not null references auth.users(id) on delete cascade,
  role text not null check (role in ('student','researcher','academic_professional','support_staff','administrator','super_administrator')),
  assigned_at timestamptz not null default now(),
  assigned_by uuid references auth.users(id) on delete set null,
  primary key (user_id, role)
);

create table if not exists public.research_projects (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  discipline text,
  academic_level text,
  institution_id uuid references public.universities(id) on delete set null,
  status text not null default 'in_progress' check (status in ('draft','in_progress','review','completed','archived')),
  description text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.project_members (
  project_id uuid not null references public.research_projects(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  permission text not null default 'viewer' check (permission in ('viewer','editor')),
  invited_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  primary key (project_id, user_id)
);

create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  body text not null default '',
  kind text not null default 'info',
  read_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.ai_usage (
  id uuid primary key default gen_random_uuid(),
  user_id uuid references auth.users(id) on delete set null,
  feature text not null,
  provider text not null default 'gemini',
  model text,
  input_tokens integer,
  output_tokens integer,
  status text not null default 'success' check (status in ('success','error','blocked')),
  created_at timestamptz not null default now()
);

create table if not exists public.audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid references auth.users(id) on delete set null,
  action text not null,
  resource_type text,
  resource_id text,
  metadata jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create index if not exists research_projects_owner_updated_idx on public.research_projects(owner_id, updated_at desc);
create index if not exists project_members_user_idx on public.project_members(user_id);
create index if not exists notifications_user_created_idx on public.notifications(user_id, created_at desc);
create index if not exists ai_usage_user_created_idx on public.ai_usage(user_id, created_at desc);
create index if not exists audit_logs_actor_created_idx on public.audit_logs(actor_id, created_at desc);

create or replace function public.set_updated_at()
returns trigger language plpgsql set search_path = '' as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

drop trigger if exists profiles_set_updated_at on public.profiles;
create trigger profiles_set_updated_at before update on public.profiles
for each row execute function public.set_updated_at();
drop trigger if exists research_projects_set_updated_at on public.research_projects;
create trigger research_projects_set_updated_at before update on public.research_projects
for each row execute function public.set_updated_at();

create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles (id, full_name)
  values (new.id, nullif(new.raw_user_meta_data ->> 'full_name',''))
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created_profile on auth.users;
create trigger on_auth_user_created_profile after insert on auth.users
for each row execute function public.handle_new_user();

create or replace function public.has_role(_user_id uuid, _role text)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.user_roles
    where user_id = _user_id and role = _role
  );
$$;

alter table public.profiles enable row level security;
alter table public.universities enable row level security;
alter table public.departments enable row level security;
alter table public.user_roles enable row level security;
alter table public.research_projects enable row level security;
alter table public.project_members enable row level security;
alter table public.notifications enable row level security;
alter table public.ai_usage enable row level security;
alter table public.audit_logs enable row level security;

drop policy if exists "profiles_select_self_or_admin" on public.profiles;
create policy "profiles_select_self_or_admin" on public.profiles for select to authenticated
using (id = (select auth.uid()) or public.has_role((select auth.uid()), 'administrator') or public.has_role((select auth.uid()), 'super_administrator'));
drop policy if exists "profiles_insert_self" on public.profiles;
create policy "profiles_insert_self" on public.profiles for insert to authenticated
with check (id = (select auth.uid()));
drop policy if exists "profiles_update_self" on public.profiles;
create policy "profiles_update_self" on public.profiles for update to authenticated
using (id = (select auth.uid())) with check (id = (select auth.uid()));

drop policy if exists "universities_read_authenticated" on public.universities;
create policy "universities_read_authenticated" on public.universities for select to authenticated using (true);
drop policy if exists "departments_read_authenticated" on public.departments;
create policy "departments_read_authenticated" on public.departments for select to authenticated using (true);

drop policy if exists "user_roles_read_self_or_admin" on public.user_roles;
create policy "user_roles_read_self_or_admin" on public.user_roles for select to authenticated
using (user_id = (select auth.uid()) or public.has_role((select auth.uid()), 'administrator') or public.has_role((select auth.uid()), 'super_administrator'));

drop policy if exists "projects_select_owner_or_member" on public.research_projects;
create policy "projects_select_owner_or_member" on public.research_projects for select to authenticated
using (owner_id = (select auth.uid()) or exists (
  select 1 from public.project_members pm where pm.project_id = id and pm.user_id = (select auth.uid())
));
drop policy if exists "projects_insert_owner" on public.research_projects;
create policy "projects_insert_owner" on public.research_projects for insert to authenticated
with check (owner_id = (select auth.uid()));
drop policy if exists "projects_update_owner_or_editor" on public.research_projects;
create policy "projects_update_owner_or_editor" on public.research_projects for update to authenticated
using (owner_id = (select auth.uid()) or exists (
  select 1 from public.project_members pm where pm.project_id = id and pm.user_id = (select auth.uid()) and pm.permission = 'editor'
))
with check (owner_id = (select auth.uid()) or exists (
  select 1 from public.project_members pm where pm.project_id = id and pm.user_id = (select auth.uid()) and pm.permission = 'editor'
));
drop policy if exists "projects_delete_owner" on public.research_projects;
create policy "projects_delete_owner" on public.research_projects for delete to authenticated
using (owner_id = (select auth.uid()));

drop policy if exists "project_members_select_related" on public.project_members;
create policy "project_members_select_related" on public.project_members for select to authenticated
using (user_id = (select auth.uid()) or exists (
  select 1 from public.research_projects rp where rp.id = project_id and rp.owner_id = (select auth.uid())
));
drop policy if exists "project_members_insert_owner" on public.project_members;
create policy "project_members_insert_owner" on public.project_members for insert to authenticated
with check (exists (
  select 1 from public.research_projects rp where rp.id = project_id and rp.owner_id = (select auth.uid())
));
drop policy if exists "project_members_update_owner" on public.project_members;
create policy "project_members_update_owner" on public.project_members for update to authenticated
using (exists (select 1 from public.research_projects rp where rp.id = project_id and rp.owner_id = (select auth.uid())))
with check (exists (select 1 from public.research_projects rp where rp.id = project_id and rp.owner_id = (select auth.uid())));
drop policy if exists "project_members_delete_owner" on public.project_members;
create policy "project_members_delete_owner" on public.project_members for delete to authenticated
using (exists (select 1 from public.research_projects rp where rp.id = project_id and rp.owner_id = (select auth.uid())));

drop policy if exists "notifications_select_self" on public.notifications;
create policy "notifications_select_self" on public.notifications for select to authenticated using (user_id = (select auth.uid()));
drop policy if exists "notifications_update_self" on public.notifications;
create policy "notifications_update_self" on public.notifications for update to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()));

drop policy if exists "ai_usage_select_self_or_admin" on public.ai_usage;
create policy "ai_usage_select_self_or_admin" on public.ai_usage for select to authenticated
using (user_id = (select auth.uid()) or public.has_role((select auth.uid()), 'administrator') or public.has_role((select auth.uid()), 'super_administrator'));

drop policy if exists "audit_logs_select_admin" on public.audit_logs;
create policy "audit_logs_select_admin" on public.audit_logs for select to authenticated
using (public.has_role((select auth.uid()), 'administrator') or public.has_role((select auth.uid()), 'super_administrator'));

grant usage on schema public to authenticated;
grant select, insert, update on public.profiles to authenticated;
grant select on public.universities, public.departments, public.user_roles to authenticated;
grant select, insert, update, delete on public.research_projects to authenticated;
grant select, insert, update, delete on public.project_members to authenticated;
grant select, update on public.notifications to authenticated;
grant select on public.ai_usage, public.audit_logs to authenticated;
