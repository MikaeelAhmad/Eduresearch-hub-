-- Phase 1 security hardening: keep privileged helper functions outside exposed API schema.
-- Also restrict helper probes to the caller's own identity and cover foreign-key indexes.

begin;

create schema if not exists private;
revoke all on schema private from public, anon;
grant usage on schema private to authenticated;

alter function public.handle_new_user() security definer;
revoke all on function public.handle_new_user() from public, anon, authenticated;

create or replace function public.has_role(_user_id uuid, _role text)
returns boolean
language sql stable security definer
set search_path = ''
as $$
  select _user_id = (select auth.uid())
     and exists (
       select 1 from public.user_roles
       where user_id = _user_id and role = _role
     );
$$;

create or replace function public.is_project_owner(_project_id uuid, _user_id uuid)
returns boolean
language sql stable security definer
set search_path = ''
as $$
  select _user_id = (select auth.uid())
     and exists (
       select 1 from public.research_projects
       where id = _project_id and owner_id = _user_id
     );
$$;

revoke all on function public.has_role(uuid, text) from public, anon;
revoke all on function public.is_project_owner(uuid, uuid) from public, anon;
alter function public.has_role(uuid, text) set schema private;
alter function public.is_project_owner(uuid, uuid) set schema private;
revoke all on function private.has_role(uuid, text) from public, anon;
revoke all on function private.is_project_owner(uuid, uuid) from public, anon;
grant execute on function private.has_role(uuid, text) to authenticated;
grant execute on function private.is_project_owner(uuid, uuid) to authenticated;

create index if not exists profiles_institution_id_idx on public.profiles(institution_id);
create index if not exists profiles_department_id_idx on public.profiles(department_id);
create index if not exists project_members_invited_by_idx on public.project_members(invited_by);
create index if not exists research_projects_institution_id_idx on public.research_projects(institution_id);
create index if not exists user_roles_assigned_by_idx on public.user_roles(assigned_by);

commit;
