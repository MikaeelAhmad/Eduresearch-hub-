# Phase 1 — Authentication and Cloud Sync Implementation Plan

## Objective

Add account-based access and cloud project synchronization without removing, overwriting, or silently migrating existing local Room drafts.

## Current verified baseline

- Android app uses Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.9, minSdk 24 and Jetpack Compose.
- Local drafts and recovery copies are stored on-device. The current AI client uses a guest Supabase Auth session.
- Supabase project is active and has the Phase 1 foundation tables with RLS enabled.
- Default signup role is `student`; client-side role self-assignment is not permitted.
- Private RLS helper functions are outside the exposed API schema. Anonymous execution is denied.
- The security hardening migration is recorded in Supabase migration history.

## SDK and compatibility decision

Use the stable Supabase Kotlin SDK line rather than the v4 alpha for production integration. Before adding dependencies, verify the exact 3.9.x Kotlin compiler, Ktor, Android minimum-SDK and desugaring requirements against the pinned release. The repository currently targets Android API 24, while the SDK documentation notes API 26 as its baseline unless core-library desugaring is enabled. Do not introduce an unverified dependency upgrade or a pre-release SDK merely to accelerate implementation.

The v4 Kotlin SDK is currently documented as alpha and changes Maven coordinates and package names. It is not the production default for this app.

## Authentication scope

1. Email/password sign-up and sign-in.
2. Email confirmation state and resend-confirmation support.
3. Password reset request and secure deep-link return handling.
4. Sign-out and session restoration/refresh.
5. Profile onboarding fields: full name, academic level, institution, department, programme, research interests and country.
6. Display the assigned server-side role; never allow a profile form to set or edit privileged roles.
7. Google sign-in only after OAuth redirect/deep-link configuration and provider credentials have been verified.

## Session security

- Persist session material using Android Keystore-backed encryption; do not store refresh tokens as plain text in ordinary preferences.
- Never log passwords, access tokens, refresh tokens, authorization headers or reset links.
- Use the publishable Supabase key only in the client. Never ship service-role or Gemini secrets.
- Treat user metadata as profile input only, never as an authorization source.
- On logout, clear the SDK session and any app-owned session cache.

## Cloud project sync model

- Keep Room as the fast offline source of truth during the first sync release.
- Add an explicit cloud-sync state to each local draft: local-only, pending upload, synced, or sync error.
- Use stable UUIDs for cloud project IDs and retain local IDs for Room compatibility.
- First sync must offer a safe copy/merge path; never overwrite cloud content with an older local draft without a conflict decision.
- Use owner/member RLS policies for every cloud read and write.
- Retry transient network errors with bounded backoff; do not retry authorization failures indefinitely.
- Preserve the existing backup/export and recovery-copy features.

## Acceptance tests

- New account receives only the default student role.
- Unconfirmed email cannot enter authenticated project workflows when confirmation is required.
- A user can read/update only their own profile and own/member projects.
- A second user cannot read or mutate the first user's private projects.
- Role changes from client profile metadata are ignored.
- Session survives app restart and refreshes safely.
- Logout clears credentials.
- Existing Room drafts remain intact when a user signs in for the first time.
- Sync retry does not create duplicate cloud projects.
- Conflicting local/cloud edits are surfaced rather than silently discarded.
- AI Edge Function continues to receive the current user's valid access token.

## Known configuration follow-up

Supabase security advisors currently report leaked-password protection disabled. Enable it in the Supabase Auth password security settings before public launch. The anonymous-access advisor also reports the nine RLS-protected tables because anonymous sign-ins are enabled for the current guest-first AI flow. Reassess that warning when account authentication replaces the guest-only onboarding path; do not remove anonymous sign-in prematurely because it may break the existing AI flow.
