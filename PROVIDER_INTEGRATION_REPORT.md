# Provider Integration Report — DhunPlay

## Summary of Provider Configuration & Honesty
Normal end-users are **never** asked to enter YouTube, Spotify, or SoundCloud developer API keys in the app UI. All user-facing API-key dialogs have been removed from `SettingsScreen.kt`.

Developer-owned configuration is injected cleanly via `local.properties` / build environment (`BuildConfig`), never hardcoded in source control and never exposing confidential secrets inside the APK.

| Provider | Link Preview (No Keys Needed) | Search & Discovery | Playback Method | Developer Config |
|---|---|---|---|---|
| **Local Device** | `MediaStore` + SAF `OpenDocument` / `OpenDocumentTree` | Full offline search, sort, Artists, Albums, Folders | **Native Media3 / ExoPlayer** (background, notifications, lock screen, AudioFX) | None required |
| **YouTube / YouTube Music** | Public oEmbed (`youtube.com/oembed`) | YouTube Data API v3 search & `chart=mostPopular` music (`videoCategoryId=10`) when configured | **Official YouTube app / browser handoff** (no ad blocking, no audio extraction) | `YOUTUBE_API_KEY` (restricted public API key) |
| **Spotify** | Public oEmbed (`open.spotify.com/oembed`) + `spotify:` URI support | Spotify Web API search & user playlists after OAuth sign-in | **Official Spotify app / web handoff** (respects Premium & licensing) | `SPOTIFY_CLIENT_ID` (public OAuth 2.0 PKCE client, redirect `dhunplay://spotify-callback`) |
| **SoundCloud** | Public oEmbed (`soundcloud.com/oembed`) | Requires authorized SoundCloud partner access | **Official SoundCloud app / browser handoff** | Partner API approval |

## Note on NewPipe Reference
- **NewPipe** (`https://github.com/teamnewpipe/newpipe`) was used strictly as a **UI/UX design reference** (clean 16:9 thumbnail cards, duration badges, straightforward navigation).
- **No NewPipe extraction source code** is bundled or linked in DhunPlay. NewPipe is licensed under **GPL-3.0**; reusing its extraction code would carry GPL-3.0 copyleft obligations and separate platform ToS considerations.
