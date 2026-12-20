# Provider & Playback Test Report — DhunPlay

## Summary of Changes Verified
- **Provider-aware unified playback routing:** `ProviderPlaybackRouter` + `UnifiedPlaybackState` cleanly separate `MEDIA3_LOCAL`, `YOUTUBE_IFRAME`, `SPOTIFY_APP`, and `EXTERNAL_HANDOFF`.
- **In-app YouTube IFrame Player:** `YouTubeEmbeddedPlayerSheet` embeds the official `https://www.youtube.com/iframe_api` WebView with JS-bridged Play/Pause/Seek/Progress/Error (`100`, `101`, `150`) and explicit `Open in YouTube` fallback — zero silent redirects.
- **YouTube Data API v3 pagination & caching:** `nextPageToken` pagination, `regionCode` selector (`IN`, `US`, `GB`, `CA`, `AU`), separate `Music Videos` vs `Popular on YouTube` sections, `status.embeddable` check, 5-min TTL `InMemoryCache`, and 403/429 quota handling.
- **Spotify Web API pagination & caching:** `v1/browse/new-releases`, `offset` pagination on search/playlists, 5-min TTL `InMemoryCache`, and honest `SpotifyPlaybackController` checks (`isSpotifyInstalled`, OAuth session, `product == "premium"`).
- **No developer API-key prompts for end-users.**

## Automated JVM Unit Tests
| Suite | Coverage |
|---|---|
| `ProviderPlaybackRouterTest` | Routes local → Media3, YouTube video/playlist → embedded IFrame, Spotify installed → `Play through Spotify`, Spotify missing → browser fallback, SoundCloud → external |
| `YouTubeProviderTest` | ISO-8601 duration parsing, `nextPageToken`, TTL cache hit verification, `status.embeddable = false` → `ExternalOnly`, HTTP 403 quota error mapping |
| `InMemoryCacheTest` | TTL expiration, `invalidate()`, `clear()` |
| `UrlValidatorTest` | YouTube, Shorts, Spotify web/URI, SoundCloud, local `content://`, unknown/malformed rejection |
| `MediaTypeDetectorTest` | Track, video, short, album, playlist, artist, podcast/episode, localized Spotify URLs |
| `UniversalLinkResolverTest` | Invalid URL, unknown provider, routing, IOException retryable failure |
| `OEmbedProvidersTest` | oEmbed JSON parsing, 404/429 handling |
| `PlaybackQueueTest` | Native filtering, repeat `OFF`/`ALL`/`ONE`, shuffle, remove/move |
| `LocalLibraryOrganizerTest` | Sort orders & Artist/Album/Folder grouping |
| `FormattersTest` | Duration formatting & URL extraction |

## Scenarios Requiring Live Credentials or Physical Device
These are **not** marked complete because this build environment has no developer credentials in `local.properties`, no bundled `spotify-app-remote-release-*.aar`, and no Android phone attached to `adb`:
- [ ] **YouTube Data API v3 live charts & search** — requires setting `YOUTUBE_API_KEY` in `local.properties` (restricted to `com.dhunplay.app` + SHA-1).
- [ ] **YouTube embedded WebView video playback on device** — verify embeddable videos play inline, owner-blocked music videos (`101`/`150`) show the `Open in YouTube` fallback.
- [ ] **Spotify OAuth PKCE login + New Releases / Playlists** — requires `SPOTIFY_CLIENT_ID` in `local.properties` with `dhunplay://spotify-callback` registered on Spotify Dashboard.
- [ ] **Spotify App Remote direct IPC controls** — requires downloading `spotify-app-remote-release-*.aar` from Spotify's GitHub releases into `app/libs/` and registering app SHA-1. Without the `.aar`, DhunPlay uses official `spotify:` URI playback handoff honestly.
- [ ] **Local Media3 speaker output, notifications, lock screen, headphone unplug, AudioFX** — verify on physical Android device.
