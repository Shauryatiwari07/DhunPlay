# DhunPlay — YouTube & Spotify Integration Audit

**Audit Date:** 2026-12-20  
**Scope:** End-to-end inspection of YouTube, Spotify, SoundCloud, Explore, Universal Link Player, Media3 playback, `AndroidManifest.xml`, `app/build.gradle.kts`, and `local.properties`.

---

## 1. Verified Root Causes of Every Reported Failure

| # | Reported Problem | Verified Cause (Code Evidence) |
|---|---|---|
| 1 | **YouTube videos do not play in DhunPlay** | `YouTubeProvider.kt:76-85` hardcodes `PlaybackCapabilities.externalOnly(...)` and `playbackUri = null`. No YouTube IFrame Player WebView existed anywhere in the project. |
| 2 | **Spotify content does not play** | `SpotifyProvider.kt:76-85` hardcodes `externalOnly(...)`. No Spotify App Remote SDK `.aar` is bundled in the repo (`0` `*spotify*.aar` files found), and no installed-app / Premium-eligibility playback controller existed. |
| 3 | **YouTube popular/trending content is not displayed** | (a) `YOUTUBE_API_KEY` is **not set** in `local.properties` or environment (`BuildConfig.YOUTUBE_API_KEY == ""`). (b) `YouTubeApiService` (`RemoteApis.kt:28-47`) lacked `pageToken` pagination and separate feeds for Popular Videos vs Music Videos vs Trending. (c) `YouTubeProvider` had zero caching and did not default `regionCode` to the device locale. |
| 4 | **Spotify discovery content is not displayed** | (a) `SPOTIFY_CLIENT_ID` is **not set** in `local.properties`. (b) `SpotifyWebApiService` (`RemoteApis.kt:70-107`) lacked `v1/browse/new-releases`, `offset` pagination, and caching. |
| 5 | **Explore is incomplete** | `ExploreScreen.kt` only loaded a single unpaginated music-category call and Spotify user playlists. It lacked: region selector, separate Popular/Music/Trending YouTube sections, Spotify New Releases, Load More pagination, and network/offline awareness. |
| 6 | **Pasting YouTube/Spotify links does not play in-app** | `UniversalLinkScreen` / `LinkPreviewScreen` routed every non-local link to `ExternalOnly` (`Open in <Provider>`). There was no `ProviderPlaybackRouter` or `UnifiedPlaybackState` to launch the embedded YouTube IFrame player or check Spotify App Remote eligibility. |
| 7 | **Playback state is not provider-aware** | `UnifiedPlayerManager.kt` only tracked `Media3` local audio and had no unified state representing `YOUTUBE_IFRAME` or `SPOTIFY_APP` sessions. |

---

## 2. What Currently Works (Verified)
- **URL Validation & Detection:** `UrlValidator.kt`, `MediaTypeDetector.kt`, `UniversalLinkResolver.kt` (passing 25/25 unit tests).
- **Zero-credential link previews:** Public oEmbed metadata fetching for YouTube, Spotify (incl. `spotify:` URIs), and SoundCloud.
- **Native local playback:** `PlaybackService` (Media3 `MediaSessionService`), `UnifiedPlayerManager`, `AudioEffectsManager`, queue/shuffle/repeat/speed, background playback, notifications & lock screen.
- **Spotify OAuth 2.0 PKCE token flow:** `SpotifyAuthManager.kt` + Keystore AES-256-GCM `SecureStorage.kt` (`dhunplay://spotify-callback`).
- **Navigation structure:** 4 bottom tabs (`Home`, `Explore`, `Link Player`, `Library`) + 1 top-bar `Settings` entry.

---

## 3. Configuration & SDK Requirements
| Integration | Current Local Status | Developer Requirement |
|---|---|---|
| **YouTube IFrame Player (WebView)** | Missing → **Will implement now** (works for embeddable videos/shorts/playlists with **zero API keys!**) | Internet permission (already declared). Respects owner embedding blocks (errors 101/150 → explicit `Open in YouTube` fallback). |
| **YouTube Data API v3** | `YOUTUBE_API_KEY` not set in `local.properties` | Developer must supply restricted public `YOUTUBE_API_KEY` in `local.properties` (or CI secret) for live Search, Popular, Music & Trending feeds. |
| **Spotify Web API + OAuth PKCE** | `SPOTIFY_CLIENT_ID` not set in `local.properties` | Developer must supply `SPOTIFY_CLIENT_ID` in `local.properties` and register `dhunplay://spotify-callback` + SHA-1 fingerprint on Spotify Developer Dashboard. **No client secret in APK.** |
| **Spotify App Remote SDK (`.aar`)** | Not present on Maven Central or in repo | Official `spotify-app-remote-release-*.aar` must be downloaded from Spotify's GitHub releases into `app/libs/` to enable direct IPC transport commands. Until bundled, DhunPlay implements `SpotifyPlaybackController` with honest app-installed/OAuth/Premium checks and explicit `Play through Spotify` / `Open in Spotify` handoff. |
| **SoundCloud** | oEmbed previews work | Partner API approval required for search/direct streaming. |

---

## 4. NewPipe / NewPipeExtractor Research & Legal Assessment
- **Architecture:** NewPipe parses YouTube HTML/InnerTube JSON endpoints directly without Data API keys via `NewPipeExtractor`.
- **Licensing:** `NewPipe` and `NewPipeExtractor` are **GPL-3.0**. Bundling or linking them would place DhunPlay under GPL-3.0 copyleft obligations.
- **Compliance & Risk:** Direct scraping/extraction breaks frequently when YouTube changes signatures and carries Terms-of-Service concerns around bypassing official player controls/ads.
- **Decision:** Keep the **official YouTube IFrame Player (WebView)** as the primary, compliant, zero-key in-app video playback engine, paired with **YouTube Data API v3** for discovery/search and an explicit **Open in YouTube** fallback when embedding is disabled. No NewPipe branding, assets, or GPL-3.0 extraction code is bundled.

---

## 5. Exact Files to Create / Update
- **New:**
  - `app/src/main/java/com/dhunplay/app/core/network/InMemoryCache.kt` (TTL cache for API responses)
  - `app/src/main/java/com/dhunplay/app/domain/model/UnifiedPlaybackModels.kt` (`PlaybackEngineType`, `UnifiedPlaybackState`, `PlaybackRouteDecision`)
  - `app/src/main/java/com/dhunplay/app/playback/ProviderPlaybackRouter.kt`
  - `app/src/main/java/com/dhunplay/app/playback/YouTubePlayerController.kt`
  - `app/src/main/java/com/dhunplay/app/playback/SpotifyPlaybackController.kt`
  - `app/src/main/java/com/dhunplay/app/feature/player/YouTubeEmbeddedPlayerSheet.kt` (WebView IFrame Player UI + controls + error 101/150 fallback)
  - `app/src/test/java/com/dhunplay/app/playback/ProviderPlaybackRouterTest.kt`
  - `app/src/test/java/com/dhunplay/app/providers/youtube/YouTubeProviderTest.kt`
  - `PROVIDER_TEST_REPORT.md`
- **Updated:**
  - `domain/model/MediaModels.kt` (add `PlaybackEngine`, `embeddable` flag, honest capability factories)
  - `data/remote/dto/RemoteDtos.kt` & `data/remote/RemoteApis.kt` (`pageToken`, `nextPageToken`, `regionCode`, `status.embeddable`, `v1/browse/new-releases`, `offset` pagination, channel details)
  - `providers/youtube/YouTubeProvider.kt` (embed-capable `Playable` results, TTL cache, pagination, region-specific Popular / Music / Trending feeds, quota/403/429 handling)
  - `providers/spotify/SpotifyProvider.kt` (new releases, pagination, caching, Spotify playback capability checks)
  - `feature/explore/ExploreScreen.kt` (region selector, Popular / Music / Trending / New Releases / Playlists sections, Load More pagination, offline state, provider-aware routing)
  - `feature/universal/UniversalLinkScreen.kt`, `feature/preview/LinkPreviewScreen.kt`, `navigation/DhunPlayApp.kt` (provider-aware `Play in DhunPlay` / `Play through Spotify` / `Open in YouTube` / `Open in SoundCloud`, embedded YouTube player overlay!)
