-- Phase 1 hardening: assign least-privilege default role and avoid RLS policy recursion.
create or replace function public.is_project_owner(_project_id uuid, _user_id uuid)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.research_projects
    where id = _project_id and owner_id = _user_id
  );
$$;

drop policy if exists "project_members_select_related" on public.project_members;
create policy "project_members_select_related" on public.project_members for select to authenticated
using (user_id = (select auth.uid()) or public.is_project_owner(project_id, (select auth.uid())));

drop policy if exists "project_members_insert_owner" on public.project_members;
create policy "project_members_insert_owner" on public.project_members for insert to authenticated
with check (public.is_project_owner(project_id, (select auth.uid())));

drop policy if exists "project_members_update_owner" on public.project_members;
create policy "project_members_update_owner" on public.project_members for update to authenticated
using (public.is_project_owner(project_id, (select auth.uid())))
with check (public.is_project_owner(project_id, (select auth.uid())));

drop policy if exists "project_members_delete_owner" on public.project_members;
create policy "project_members_delete_owner" on public.project_members for delete to authenticated
using (public.is_project_owner(project_id, (select auth.uid())));

create or replace function public.handle_new_user()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles (id, full_name)
  values (new.id, nullif(new.raw_user_meta_data ->> 'full_name',''))
  on conflict (id) do nothing;

  insert into public.user_roles (user_id, role)
  values (new.id, 'student')
  on conflict (user_id, role) do nothing;

  return new;
end;
$$;

-- Backfill only missing least-privilege student roles for existing accounts.
insert into public.user_roles (user_id, role)
select u.id, 'student'
from auth.users u
where not exists (select 1 from public.user_roles r where r.user_id = u.id)
on conflict (user_id, role) do nothing;
