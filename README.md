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
- Local draft persistence on the Android device, including saved favourite status across app restarts. Save operations now check collection and conservative worst-case JSON escaping size before serializing, then enforce the final JSON size and confirm the synchronous preference write. UI state changes are committed only after storage succeeds, so failed writes do not make unsaved changes appear saved.
- Recovery safeguard: if the local drafts JSON cannot be read, its raw contents are preserved in a separate private preference before the app accepts later saves. Local loading also rejects payloads over 5,000,000 characters or 10,000 records and preserves the original payload for export rather than parsing an oversized collection.
- My Projects: open, rename (with a 300-character title limit and live character count), duplicate, favourite/unfavourite, filter by tool or favourites, search, sort, share as text, and delete with confirmation.
- Scrollable project list and compact overflow menu for project actions.
- Local JSON backup and restore through Android document pickers; restore reads at most 5,000,000 bytes, merges projects without deleting existing local work, validates each record and the combined 10,000-project cap.
- Automated unit tests for collision-safe project IDs, project-title validation, and backup-import/local-storage validation, executed by GitHub Actions before APK packaging.
- Native Android PDF export through the system document picker, with word-aware line wrapping (falling back to splitting very long unbroken words), wrapped titles, page-boundary checks for blank lines and body text, page footers, and guaranteed document cleanup after export attempts.
- Unit tests for PDF text line-break handling, including whitespace boundaries, long words, and empty or short inputs.
- Clear-all action when project search and filters return no matches.
- Branded navy-and-gold Android launcher icon, including adaptive and round icon resources for modern Android launchers.
- GitHub Actions builds the debug APK on source changes. APK releases are published only for version tags (`v*`) or when manually started, avoiding duplicate release builds on every commit.

## Development and safety principles

- No fabricated AI outputs, research sources, Qur'an verses, or Hadith references.
- No fake or non-functional AI controls.
- Provider credentials must never be embedded in the APK.
- User data should remain private and local unless a secure cloud feature is deliberately added.
- Free-first: no paid service or subscription without explicit approval.
- Test on real Android devices, including low-memory and offline scenarios.

## Current limitations

- The ten tool workspaces are currently editable local workspaces, not connected AI services.
- AI text generation, live research and source verification, image generation, and video generation are not implemented.
- Authentication, cloud sync, and multi-device backup are not implemented.
- Saved projects now use a Room SQLite database. On first launch after upgrade, the app imports valid legacy preference records in a database transaction, checks stored row count and all fields, and only then marks migration complete. The original preference JSON is retained as a recovery source; malformed records are preserved by the recovery-copy safeguard. If migration verification fails, the app does not mark migration complete or discard the legacy copy. The About screen warns users that uninstalling may erase local drafts and recommends exporting backups. JSON backup/restore is implemented, but should still be tested with real user backups on multiple devices.
- PDF export is implemented for the current workspace. Final document layout, long-document edge cases, and Hausa typography still need device testing.
- The current APK is a debug build for testing, not a signed production release.

## Build and download

The Android project uses Gradle Kotlin DSL and JDK 17. GitHub Actions runs `gradle :app:assembleDebug` and uploads an artifact named `eduresearch-hub-debug-apk`.

Open the [GitHub Actions runs](https://github.com/MikaeelAhmad/Eduresearch-hub-/actions) to inspect CI builds and download APK artifacts. To publish a test release, run the Publish Android APK workflow manually or push a version tag such as `v0.2.3`.
