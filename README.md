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

## Development principles

- No fabricated AI outputs, research sources, Qur'an verses, or Hadith references.
- No fake or non-functional controls.
- Protect API keys and user data.
- Test on real Android devices, including low-memory and offline scenarios.

## Build

The Android Gradle project and GitHub Actions workflow are now in place.

## Current foundation features

- Material 3-inspired navy and gold dashboard.
- Search across the ten studio tools.
- Light and dark appearance switch.
- Tool workspaces with editable titles and content.
- Local draft storage on the Android device using private app preferences.
- My Projects screen with open, edit, and delete actions.
- GitHub Actions debug APK build workflow.

## Current limitations

- AI generation is not connected yet. No tool displays simulated AI results.
- Research browsing, citations, image generation, and provider calls are not active yet.
- Local drafts are stored only on the device; cloud sync and export are future phases.
- A successful CI build of the initial Android foundation has been recorded. Later changes are being built and must pass CI before release.

## Build

GitHub Actions runs `:app:assembleDebug` on pushes to `main`. Open the Actions tab to inspect the latest run and download its debug APK artifact when available.
