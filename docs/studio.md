# OFF TASK Studio — local media editing preview

This branch extends the existing Android planner. It uses the existing app theme, episode list and navigation, and does not replace the app's planning or growth functions.

## What you can do
1. Open **Studio**, optionally choose an existing episode, and import an audio or video recording through Android's file picker.
2. Preview the recording. Enter start/end seconds for a single clip or add non-overlapping **Keep sections** to remove gaps and assemble a sequence. Ranges are sorted in recording order.
3. Choose MP4 (H.264/AAC) or M4A (AAC), render, review the rendered file, and save to a destination you choose. Temporary exports are discarded when leaving Studio; save before exiting. Keep the screen open while rendering.
4. After crew review, upload manually through Spotify for Creators or YouTube Studio.

All editing is on device. No paid API, account or editing subscription is needed for the Studio. Importing from a cloud document provider or uploading to Spotify/YouTube can require internet. Original media is never overwritten by the renderer. The app does not upload, publish, or change any podcast account.

## Build
Use Android Studio or Java 21 and Android SDK 36. From the repository root:
```sh
./gradlew :app:assembleDebug
```
The debug APK should be under app/build/outputs/apk/debug/. If the project's previous signing keystore is absent, Gradle uses its default debug signer. A differently signed APK cannot update an existing install in place; preserve planner data and use the existing signing key if you need to update that install. Do not commit private keys, API keys, or unpublished media.

## Acceptance checklist (not yet run on Android)
- Build succeeds with SDK 36 and Java 21, and all existing tabs still open.
- Import a local 30-second MP4 with sound; play, seek, and trim 5–15 s; export and check duration and A/V sync.
- Keep 0–5 s and 15–20 s; verify removed middle, order, total duration near 10 s, and no abrupt sync drift.
- Reject negative, overlapping, reversed, nonnumeric, and out-of-range timestamps.
- Import audio-only media and verify M4A output; reject video export when no video exists.
- Render a full-length episode with airplane mode on; check audio sync, storage, battery and temperature.
- Cancel export, reject unsupported files, handle denied storage or destination permission, and verify original bytes remain unchanged.
- Verify rendered preview, Save, and opening saved outputs in another player; test a canceled save picker.
- Switch tabs and back to confirm source/trim draft restoration; confirm active exports block tab navigation.
- Check light/dark mode, narrow screens, and existing planner data.
- No public upload until all three hosts approve the episode.

## Scope / remaining work
This is a first local-editing implementation, not a finished Riverside replacement. It supports one source at a time, non-destructive single-source trimming and multi-section joins. It does not yet record, synchronize separate microphones/cameras, perform noise removal/loudness normalization, generate transcripts or captions, auto-select clips, add graphics, or publish directly. Device codecs, performance, available storage, and media format can limit exports. Editing selections are saved in UI state across tabs, not a durable multi-episode media project database.

Status: needs Android build and device QA, and crew review before release. No published feed or current production assets were changed.
