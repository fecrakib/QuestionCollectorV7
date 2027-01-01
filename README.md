# Question Collector (Phase 3)

Collect only content you own or are licensed or permitted to extract.

## Build
- Android Studio: open this folder (set Gradle 8.11.1 if asked; no wrapper is included) and Run.
- GitHub: push to a repository, then download the APK from the "Build APK" workflow run.

## Status
Done: dashboard, accessibility service, permission flow, source allowlist, start/pause/resume/stop, notification, in-memory preview.
Also done: extraction (4 or 5 options), duplicate removal, JSON file storage, JSON and CSV export.
Not done: Room, review queue, other counts, Google OAuth (Apps Script URL and token are used instead).
Sheets auto upload: paste apps-script/Code.gs into the Sheet (Extensions > Apps Script), set TOKEN, deploy as Web app (execute as you, access: anyone), and enter the /exec URL and token in the app.
Not verified: this code has not been compiled or run.

## Device checks
1. Start stays disabled until the service is on and an app is chosen.
2. Text from a chosen app appears in the preview; text from other apps does not.
3. Pause freezes the preview; Stop (app or notification) ends the session.
4. A screen with a password field is not captured.
