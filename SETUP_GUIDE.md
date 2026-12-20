# Setup Guide — DhunPlay

## Prerequisites

- **JDK 17** (Eclipse Temurin 17 recommended; AGP 8.7.x requires JDK 17+)
- **Android SDK** with:
  - `platform-tools`
  - `platforms;android-35`
  - `build-tools;35.0.0`
- **Gradle 8.11.1** (or use the included Gradle wrapper `./gradlew`)
- Android device or emulator running **Android 8.0 (API 26)** or higher.

## 1. Configure `local.properties`

Copy `local.properties.example` to `local.properties` at the repository root:

```properties
sdk.dir=/path/to/your/android-sdk
# Optional:
# YOUTUBE_API_KEY=your_key
# SPOTIFY_CLIENT_ID=your_client_id
# SOUNDCLOUD_CLIENT_ID=your_client_id
```

On Windows (double backslashes required):
```properties
sdk.dir=D\:\\AndroidDev\\android-sdk
```

> Never commit `local.properties` or real credentials to Git.

## 2. Build & Test Commands

Run unit tests:
```bash
./gradlew testDebugUnitTest
```

Build installable debug APK:
```bash
./gradlew assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

Build release APK (minified with R8):
```bash
./gradlew assembleRelease
```

Install directly on a connected device via ADB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## 3. Running Out-of-the-Box (Zero API Keys Required)

Even without configuring any API keys, DhunPlay supports:
- Full native local device audio playback (`MediaStore` + SAF file picker) with background audio, notification controls, lock-screen controls, queue, shuffle, repeat, and speed control.
- Real link validation, provider detection, content type extraction, and metadata/artwork previews for **YouTube**, **Spotify**, and **SoundCloud** via public oEmbed endpoints.
- Persistent Room database for favourites, custom playlists, listening history, recently opened links, and search history.
