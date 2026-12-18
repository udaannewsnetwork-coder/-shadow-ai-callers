# SHADOW AI CALLERS

Android-first, zero-budget AI calling assistant project.

## Version 1.0 starter
- Kotlin + Jetpack Compose dark UI
- Android call-screening role request
- Safe screening service baseline: all calls are allowed
- No call recording, cloud upload, or automatic blocking

## Build a debug APK
The GitHub Actions workflow builds the APK automatically on pushes to `main`.

1. Open **Actions** in this repository.
2. Select **Build Android APK**.
3. Run the workflow if it has not started automatically.
4. Open the successful run and download the `shadow-ai-callers-debug-apk` artifact.

## Important
The AI assistant, live transcription, caller reputation database, and automated call answering are not implemented yet. Android call screening APIs do not provide unrestricted access to call audio. Future features must respect Android permissions, user consent, applicable law, and device/OEM limitations.
