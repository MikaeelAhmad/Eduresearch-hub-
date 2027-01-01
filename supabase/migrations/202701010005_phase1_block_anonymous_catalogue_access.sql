-- Block anonymous Supabase Auth sessions from reading institution catalogues.
-- Authenticated, non-anonymous accounts retain the existing read policies.
create policy "deny_anonymous_sessions"
on public.universities
as restrictive
for all
to authenticated
using ((select auth.jwt() ->> 'is_anonymous') is distinct from 'true')
with check ((select auth.jwt() ->> 'is_anonymous') is distinct from 'true');

create policy "deny_anonymous_sessions"
on public.departments
as restrictive
for all
to authenticated
using ((select auth.jwt() ->> 'is_anonymous') is distinct from 'true')
with check ((select auth.jwt() ->> 'is_anonymous') is distinct from 'true');
