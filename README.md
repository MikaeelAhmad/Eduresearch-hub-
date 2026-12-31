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
- Live scholarly metadata search in Research Assistant using the public Crossref registry. DOI checks run with bounded concurrency. Each returned DOI is checked against its Crossref record; this confirms metadata registration, not the truth of a paper's findings.
- Branded navy-and-gold Android launcher icon.
- GitHub Actions runs Android lint, unit tests and debug APK packaging.

## AI backend (requires setup; not live until deployed)

A secure Supabase Edge Function is provided at `supabase/functions/ai-generate/index.ts`. It keeps the Gemini API key on the server, requires a Supabase-verified signed-in session, validates tool/prompt inputs, applies tool-specific instructions for Hausa translation, research and Islamic content, limits output tokens, and returns provider errors without fabricating results.

To activate it:
1. Create or select a Supabase project on the Free plan.
2. Enable the Anonymous Sign-ins provider if the app is to retain guest-first use; the app still needs a Supabase session integration before it can call this function.
3. Set the server secrets `GEMINI_API_KEY` and `GEMINI_MODEL` in Supabase. Obtain the key from Google AI Studio. Never put it in Android source, Gradle constants, or the APK.
4. Deploy with the Supabase CLI: `supabase functions deploy ai-generate`.
5. Configure the Android app with the Supabase project URL and public anon key, then implement anonymous session creation and the function call. The anon key is public by design; the Gemini key is not.
6. Confirm the Gemini project is actually eligible for Free Tier and inspect its quotas before enabling requests. No billing should be linked or enabled for this project without explicit approval.

The Edge Function source and Android client are now connected in code. In a fresh app install, open any text workspace and tap Generate with AI; enter the Supabase project URL and public anon/publishable key when prompted. The app creates a guest Supabase Auth session and invokes the protected function. This is not live until the owner deploys the function, enables anonymous sign-ins, configures GEMINI_API_KEY and GEMINI_MODEL as server secrets, and enters the public project settings. No Gemini key belongs in the APK. The app keeps the guest access token in private app preferences for the current installation; clearing app data signs the guest out.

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
- Authentication, cloud sync and multi-device backup are not implemented.
- PDF typography, long-document edge cases and Hausa glyph rendering still need real-device testing.
- The current APK is a debug build, not a signed production release.

## Build and download

The Android project uses Gradle Kotlin DSL and JDK 17. GitHub Actions uploads an artifact named `eduresearch-hub-debug-apk`.

Open the [GitHub Actions runs](https://github.com/MikaeelAhmad/Eduresearch-hub-/actions) to inspect CI builds and download APK artifacts.
