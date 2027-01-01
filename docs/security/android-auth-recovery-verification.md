# Android account recovery and authentication verification

## Password-reset redirect configuration

The Android client requests password recovery with this redirect URI:

`eduresearchhub://auth/reset`

In the Supabase project dashboard, open **Authentication → URL Configuration → Redirect URLs** and add that exact URI. Save the change before requesting a new reset email. Do not add a wildcard redirect for this app.

The Android manifest registers the same scheme, host, and path. The app accepts a recovery access token only when the Supabase callback fragment contains `type=recovery`. The token is passed directly to the authenticated Supabase user-update endpoint and is not written to ordinary preferences.

## Manual end-to-end test still required

1. Confirm the exact redirect URI above is allowlisted in the correct Supabase project.
2. Install the latest successful debug APK from the GitHub Actions artifact.
3. Use a test account whose email inbox you can access. Request a password-reset email from the app.
4. Open the newest email and follow its link on the Android device. Confirm Android offers/opens EduResearch Hub.
5. Set a new password and confirm the success message.
6. Sign in with the new password; confirm the old password no longer works.
7. Request a second reset and test an expired or already-used link; it must not change the password.
8. Repeat with the app process already running and with the app fully closed.

Do not use a real user's password for test automation. Do not paste recovery links, access tokens, refresh tokens, or provider secrets into issue reports or chat.

## Security configuration still required

- Enable Supabase **Leaked Password Protection** in Authentication security settings, if available on the project's current plan.
- Keep email confirmation and password policy aligned with the project's intended account onboarding.
- Keep service-role keys and Gemini provider credentials server-side only.
- Keep RLS enabled and test account isolation with two distinct non-anonymous accounts before enabling cloud project sync.

## Current implementation boundary

The Android code includes email/password sign-up and sign-in, encrypted local session storage, session refresh, sign-out, reset-email request, recovery-token password update, and academic-profile fetch/update. These code paths are not considered production-verified until Android CI succeeds and the manual email round-trip above passes. Google sign-in, cloud project sync, and production release signing remain separate tasks.
