-- Keep guest/anonymous AI sessions separate from account-owned data.
-- Supabase anonymous users use the PostgreSQL "authenticated" role, so TO authenticated
-- alone is not sufficient for user-owned records. This restrictive policy preserves
-- existing owner/member policies while requiring a non-anonymous Auth session.
do $$
declare
  t text;
begin
  foreach t in array array[
    'profiles',
    'user_roles',
    'research_projects',
    'project_members',
    'notifications',
    'ai_usage',
    'audit_logs'
  ] loop
    execute format('drop policy if exists %I on public.%I', 'deny_anonymous_sessions', t);
    execute format(
      'create policy %I on public.%I as restrictive for all to authenticated using ((select auth.jwt() ->> ''is_anonymous'') is distinct from ''true'') with check ((select auth.jwt() ->> ''is_anonymous'') is distinct from ''true'')',
      'deny_anonymous_sessions', t
    );
  end loop;
end $$;
