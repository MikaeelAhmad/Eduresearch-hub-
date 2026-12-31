# EduResearch Hub — Phase 1 Foundation

## Product direction
EduResearch Hub remains an existing native Android application while a responsive web/PWA client is introduced. Both clients will use the same Supabase Auth identity and PostgreSQL data model. The Android Room database remains the local/offline store during migration; no local data is deleted by the foundation migration.

## Current verified stack
- Android: Kotlin, Jetpack Compose, Material 3, Room, JDK 17.
- Backend: Supabase PostgreSQL 17, Auth, Edge Functions.
- AI: Gemini called from the server-side ai-generate Edge Function.
- Scholarly metadata: Crossref integration.
- CI: GitHub Actions.

## Phase 1 database foundation
Migrations:
- 202701010001_phase1_foundation.sql
- 202701010002_phase1_rls_hardening.sql

Tables:
- profiles: one profile per Supabase Auth user.
- universities, departments: academic directory.
- user_roles: server-controlled role assignments.
- research_projects: private project records.
- project_members: explicit viewer/editor sharing.
- notifications: per-user notifications.
- ai_usage: usage telemetry.
- audit_logs: privileged audit events.

Security:
- RLS enabled on all nine public tables.
- Users receive only the least-privilege student role automatically.
- No client insert/update/delete policy exists for user_roles; ordinary users cannot self-promote.
- Project access is owner-only unless explicit project membership exists.
- Role checks use a SECURITY DEFINER helper with an empty search_path.
- No service-role key is shipped to clients.

## Important limitations / not yet implemented
- Email/password and Google sign-in UI are not yet implemented in either client.
- The current Android app does not yet sync Room projects to cloud projects.
- The web/PWA client does not yet exist.
- Storage buckets and private document upload policies are not yet configured.
- Admin role assignment must be implemented through a trusted administrative workflow; do not grant roles from client metadata.
- AI usage rows are not yet written by the Edge Function.
- Audit event writing is not yet wired into application workflows.
- The leaked-password protection setting remains a dashboard configuration task.

## Phase 1 next implementation sequence
1. Implement Auth UI and session lifecycle.
2. Implement profile onboarding and profile update.
3. Implement project CRUD against Supabase, preserving Room records.
4. Add a one-way-safe local-to-cloud migration with conflict handling.
5. Add private Storage bucket and object ownership policies before document uploads.
6. Add admin bootstrap procedure that never exposes service credentials.
7. Introduce responsive web/PWA client sharing the same backend.
8. Add RLS integration tests using separate authenticated test users.

## Acceptance tests
- Anonymous clients cannot read private profile/project data.
- Authenticated user A cannot read or mutate user B's projects.
- Project members can access only projects explicitly shared with them and only within their permission.
- Ordinary users cannot grant themselves privileged roles.
- Signup creates a profile and a least-privilege student role.
- Existing Room data remains intact through app upgrades.
- No private API secrets appear in client bundles or APK resources.

## Android CI note
Run #129: lint, unit tests, debug APK build and APK upload passed. Room instrumentation testing failed because the GitHub-hosted emulator did not become available (adb device emulator-5554 not found; timeout waiting for emulator to boot). This was an emulator startup failure, not a Kotlin compile failure.
