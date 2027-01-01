-- Remove direct table privileges from unauthenticated PostgREST role.
-- Signed-in users (including Supabase anonymous-auth sessions) use the authenticated role;
-- restrictive RLS policies continue to block anonymous-auth sessions.
revoke all privileges on table
  public.profiles,
  public.user_roles,
  public.research_projects,
  public.project_members,
  public.notifications,
  public.ai_usage,
  public.audit_logs,
  public.universities,
  public.departments
from anon;
