# Veerchi Shala — Veer's Happy Learning World

A colorful Marathi + English early-learning Android app for Veer.

## What is included

This upgrade keeps the existing app features and personal content:
- Veer profile cards and family section (including local photo support)
- Marathi and English learning cards: animals, everyday objects, letters and numbers
- Color quiz and drawing pad
- Marathi/English stories and poems
- Text-to-speech, saved voice recordings and audio picker
- Family photo and home-address editing (stored locally on the device)

## Professional UI upgrade

- Colorful purple–pink–orange welcome banner
- Warm, soft background and rounded section navigation
- Refined language selector and learning cards
- Persistent learning-tap counter with milestone encouragement
- Existing tab structure and app functionality retained

## Build an APK using GitHub Actions (phone-friendly)

1. Upload/push the contents of this project to the `main` branch of your GitHub repository.
2. Open the repository on GitHub.
3. Tap **Actions** → **Build Veer Magic App**.
4. If prompted, tap **Run workflow**.
5. Wait for the workflow to finish successfully.
6. Open the completed workflow run → **Artifacts** → download `Veer-School-APK`.
7. Extract the ZIP and install `app-debug.apk` on your Android phone. You may need to allow installation from your browser/file manager.

## Build configuration

- Application ID: `com.veer.kids`
- Kotlin / Android Gradle Plugin: Kotlin 2.0.21 / AGP 8.7.3
- Java: 17
- Compile / Target SDK: 35
- Minimum SDK: 26 (Android 8.0)

## Important notes

- This is a debug APK, not a Play Store release-signed APK.
- User photos, address, and voice recordings are stored locally in app-private storage / preferences and are not uploaded by this app.
- The included `twinkle_twinkle.mp3` asset in the original source archive was only 2 bytes, so it is not a usable audio recording. The poem's text/TTS and voice-recording features remain in the source; replace that asset with a valid licensed recording if bundled playback is desired.
- The app has not been built on this workspace because an Android/Gradle build environment is not installed here. Use the included GitHub Actions workflow to produce and verify the APK.
