# EdureSearch Hub — Digital AI Studio

An Android-first educational AI and research studio.

## Project direction

- Native Android application built with Kotlin and Jetpack Compose.
- Material 3 interface with a navy, gold, and neutral visual identity.
- Local-first project storage and offline access to saved work.
- Provider-independent AI integration; no provider credentials embedded in the APK.
- Free-first development and deployment. Paid services must never be enabled without explicit approval.

## Core tools

1. AI Article Writer
2. Research Assistant
3. Book Creator
4. Hausa Translator
5. Lesson Creator
6. Quiz Generator
7. Islamic Knowledge
8. Social Media Content
9. AI Image Creator
10. Video Script Creator

## Implemented foundation features

- Dashboard with search across all ten tools.
- About screen explaining the current app version, implemented capabilities, planned AI/cloud features, local data handling, and the need to keep backups.
- Light and dark appearance modes, with the selected theme saved locally.
- Dedicated editable workspace for each tool, with three structured starter templates per tool.
- Export current workspace as PDF or plain text (TXT).
- Saved projects use Room SQLite. On first launch after upgrade, the app imports valid legacy preference records transactionally, verifies every saved field, and only then marks migration complete. The original preference JSON remains intact as a recovery source.
- My Projects: open, rename, duplicate, favourite/unfavourite, filter by tool or favourites, search, sort, share as text, and delete with confirmation.
- Local JSON backup and restore through Android document pickers; restore validates imported records and merges without deleting existing work.
- Automated unit tests for project validation and PDF line wrapping, run by GitHub Actions.
- Native Android PDF export with word-aware wrapping, pagination, footers and cleanup.
- Citation Manager workspace with structured APA 7, MLA 9 and Chicago reference-entry templates plus a source-verification checklist. This is a guided reference builder, not yet an automatic style parser; verify final entries against the official style guide and publisher record.
- Live scholarly metadata search in Research Assistant using the public Crossref registry. DOI checks run with bounded concurrency. Each returned DOI is checked against its Crossref record; this confirms metadata registration, not the truth of a paper's findings.
- Branded navy-and-gold Android launcher icon.
- GitHub Actions runs Android lint, unit tests, debug APK packaging and Room instrumentation tests (emulator availability is still being stabilised).

## AI backend (code integrated; owner setup still required)

The Android app and `supabase/functions/ai-generate/index.ts` are connected. The protected Edge Function has been deployed to the configured Supabase project, with Gemini provider secrets configured server-side. The app supports guest AI sessions and prefers a signed-in account session when available. A successful end-to-end generation from the latest deployed version still needs a fresh in-app runtime check.

1. Create or select a Supabase project and check its current Free-plan limits. Do not enable billing or paid add-ons without explicit approval.
2. In Supabase Dashboard → Authentication → Sign In / Providers, enable **Anonymous Sign-Ins**.
3. In Supabase Dashboard → Edge Functions → Secrets, add:
   - `GEMINI_API_KEY`: the secret generated in Google AI Studio. Keep it in Supabase only; never paste it into ChatGPT, Android source, Gradle files, GitHub, or the APK.
   - `GEMINI_MODEL`: a model identifier currently available to your Google AI Studio project. Check the model's current Free Tier eligibility and quota first; model availability and free limits can change.
4. Deploy the function from a trusted computer or cloud development environment with the Supabase CLI installed and authenticated: `supabase functions deploy ai-generate --project-ref YOUR_PROJECT_REF`. Do not put secrets in the deploy command or commit them to Git.
5. In the installed app, open a text workspace, tap **Generate with AI** (or **Translate with AI**), and enter the Supabase Project URL and public anon/publishable key. These are public client settings, not the Gemini secret.
6. Test one short English generation and one Hausa translation after installing the current APK. If the app reports a configuration, permission, or quota error, check the Supabase function logs and provider quota. Never treat a failed request as a generated answer.

Security notes: the function expects Supabase gateway JWT verification to remain enabled; it validates tool and prompt sizes and keeps provider credentials server-side. The current in-memory request limiter is best-effort and resets when an Edge Function instance restarts, so it is not a durable production abuse-control system. The app stores its guest access token in private app preferences; clearing app data signs the guest out.

## Development and safety principles

- No fabricated AI outputs, research sources, Qur'an verses, or Hadith references.
- Provider credentials must never be embedded in the APK.
- User data stays private and local unless a secure cloud feature is deliberately configured.
- Free-first: no paid service or subscription without explicit approval.
- Test on real Android devices, including low-memory and offline scenarios.

## Current limitations

- AI generation requires the Supabase Edge Function to be deployed, anonymous sign-in enabled, Gemini server secrets configured and public project settings entered in the app. The AI client code is present, but the service is not yet activated for this project.
- Crossref search covers scholarly publication metadata, not all websites or full-text papers.
- Crossref DOI verification confirms that the DOI/title record exists; it does not validate the paper's methods, conclusions or quality.
- Email/password sign-up and sign-in, encrypted local session storage, session refresh, sign-out, password-reset email request, and academic profile fetch/update are implemented in the Android client. Password-reset deep-link completion, Google sign-in, cloud project sync and multi-device backup remain incomplete and require end-to-end tests.
- PDF typography, long-document edge cases and Hausa glyph rendering still need real-device testing.
- The current APK is a debug build, not a signed production release.

## Build and download

The Android project uses Gradle Kotlin DSL and JDK 17. GitHub Actions uploads an artifact named `eduresearch-hub-debug-apk`.

Open the [GitHub Actions runs](https://github.com/MikaeelAhmad/Eduresearch-hub-/actions) to inspect CI builds and download APK artifacts.
