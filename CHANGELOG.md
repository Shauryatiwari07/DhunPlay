# Changelog

## [1.0.0] — 2026-12-19

### Added
- Native Android project scaffold (`com.dhunplay.app`) with Kotlin 2.0.21, Jetpack Compose, Material 3, Hilt, Room, DataStore, Media3, Retrofit, OkHttp, and Coil.
- AMOLED-first dark design system with violet accents, provider color badges, glass cards, and custom adaptive vector app icon for **DhunPlay**.
- 5-tab navigation shell: **Home**, **Search**, **Universal**, **Library**, **Settings**, plus **Onboarding**, **Link Preview**, **YouTube Hub**, **Spotify Hub**, **Playlist Detail**, **Mini-Player**, and full-screen **Now Playing** overlay.
- **Universal Link Resolver** with strict URL/host allowlist validation, content type & ID extraction, 12s timeout handling, and structured `MediaResult` / `ResolutionError` states.
- **Zero-credential oEmbed previews** for YouTube, Spotify (including `spotify:` URIs), and SoundCloud.
- Optional **YouTube Data API v3** discovery & search integration (`YOUTUBE_API_KEY`).
- Optional **Spotify OAuth 2.0 + PKCE** authentication with Android Keystore AES-256-GCM encrypted token storage (`SPOTIFY_CLIENT_ID`).
- **Native Local Audio Playback** via AndroidX Media3 `MediaSessionService` with background audio, notification controls, lock-screen controls, audio focus, becoming-noisy handling, queue management, shuffle, repeat modes, and playback speed.
- **Room Database** persistence for `MediaEntity`, `PlaylistEntity`, `PlaylistItemEntity`, `FavouriteEntity`, `PlaybackHistoryEntity`, `RecentLinkEntity`, and `RecentSearchEntity`.
- Incoming Android `ACTION_SEND` share intent & `ACTION_VIEW` deep link support.
- JUnit unit tests (`UrlValidatorTest`, `MediaTypeDetectorTest`, `UniversalLinkResolverTest`, `PlaybackQueueTest`, `FormattersTest`, `OEmbedProvidersTest`) and Compose UI navigation test.
- Full documentation suite (`README.md`, `PROJECT_ARCHITECTURE.md`, `SETUP_GUIDE.md`, `API_INTEGRATION.md`, `CONTRIBUTING.md`, `CHANGELOG.md`).
