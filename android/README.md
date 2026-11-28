# ExamReady — Native Android (Kotlin + Jetpack Compose)

This directory contains the native Android Gradle project for **ExamReady**, built with Kotlin, Jetpack Compose (Material 3), Navigation Compose, MVVM + `StateFlow`, Room offline persistence, DataStore Preferences, WorkManager notifications, Firebase Auth & Cloud Firestore (`peerless-aggregator-sq7xb` / `ai-studio-3743cbe3-9a82-4b4c-aea6-5da65bb8aee0`), and Retrofit integration with the existing Express AI backend (`../server.ts`).

## Running Locally

1. **Start the Express AI Backend** from the repository root:
   ```bash
   npm run dev
   ```
   The server runs on port `3000`. The Android Emulator reaches it at `http://10.0.2.2:3000/` (preconfigured in `app/build.gradle.kts` via `BuildConfig.AI_BASE_URL`). For a physical device or production deployment, set `AI_BASE_URL` to your HTTPS Cloud Run URL.
2. **Open `/android` in Android Studio** (Ladybug or newer, JDK 17, Android SDK 35).
3. **Sync Gradle & Run** on an Android emulator or physical device (Android 8.0+ / API 26+).
4. *(Optional for Release / Google Sign-In)*: Add your Android package (`com.examready.app`) and debug/release SHA-1 & SHA-256 fingerprints in Firebase Console under project `peerless-aggregator-sq7xb`. Email/Password authentication and Cloud Firestore work immediately using the configured `FirebaseOptions`.
