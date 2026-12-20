# DhunPlay — Codebase & Product Audit Report

**Audit Date:** 2026-12-20  
**Scope:** Full inspection of `app/src/main/`, `app/build.gradle.kts`, `AndroidManifest.xml`, `navigation/`, `playback/`, `providers/`, `data/`, `core/`, `feature/`, and `app/src/test/`.

---

## 1. Confirmed Problems & Code-Verified Root Causes

### A. Playback Engine & Service Gaps (High Priority)
| # | Finding | Evidence | Impact |
|---|---|---|---|
| P1 | Missing explicit `DefaultMediaNotificationProvider` & monochrome notification icon | `PlaybackService.kt:28-54` | Relies on implicit Media3 default channel/icon rather than `CHANNEL_ID` (`dhunplay_playback_channel`) and an app-branded small icon. |
| P2 | No `pauseAtEndOfMediaItems` / autoplay control | `UnifiedPlayerManager.kt` & `PlaybackService.kt` | `UserPreferences.autoPlayNext` is persisted in DataStore but never wired to ExoPlayer. |
| P3 | `clearQueue()` does not reset `lastRecordedMediaId` | `UnifiedPlayerManager.kt:163-168` | Replaying the same track after clearing the queue skips logging listening history. |
| P4 | Default playback speed & resume playback not wired | `UnifiedPlayerManager.kt` | Saved `defaultPlaybackSpeed` is ignored on launch; last played track/position are not persisted for Continue Listening / Resume. |
| P5 | Missing real Android audio effects (`Equalizer`, `BassBoost`, `Virtualizer`) & skip silence | `PlaybackService.kt:37-41` | No audio effect attachment to ExoPlayer's `audioSessionId`, and no `skipSilenceEnabled` support. |
| P6 | `clearQueueOnExit` preference is unused | `SettingsViewModel.kt`, `PlaybackService.kt` | Toggle saves to DataStore without clearing the queue on task removal. |
| P7 | `onPlayerError` keeps failed item stuck without recovery helper | `UnifiedPlayerManager.kt:74-82` | Shows toast but offers no retry/skip-to-next recovery action in Now Playing. |
| P8 | `handleAudioBecomingNoisy` hardcoded `true` | `PlaybackService.kt:39` | Cannot respect user preference for headphone disconnect behavior. |

### B. Navigation Duplication & UX Clutter
| # | Finding | Evidence | Impact |
|---|---|---|---|
| U1 | **Duplicate Settings entry** | `DhunPlayApp.kt:119` (tab #5) & `HomeScreen.kt:117` (top bar gear) | Two visible buttons navigate to Settings from Home. |
| U2 | **Triple Search entry** | `DhunPlayApp.kt:116` (tab #2), `HomeScreen.kt:114` (top bar icon), `HomeScreen.kt:195` (fake search bar card) | Confusing duplicated search navigation. |
| U3 | **5-tab nav mixes core & utility destinations** | `DhunPlayApp.kt:114-120` | Required architecture is **4 tabs**: `Home`, `Explore`, `Link Player`, `Library`, with Settings once in the top bar. |
| U4 | **Immediate external redirect on taps** | `HomeScreen.kt:267-272`, `HomeScreen.kt:318-323` | Tapping external items sometimes opens external apps directly without showing the preview & explicit user choice first. |
| U5 | **Over-decorated / AI-template visual style** | `DhunComponents.kt`, `HomeScreen.kt`, `UniversalLinkScreen.kt` | Heavy borders on every card, glowing hero banners, stacked badges, and verbose explanatory text instead of clean Spotify/NewPipe density. |

### C. Settings Screen & Dead Switches
| # | Finding | Evidence | Impact |
|---|---|---|---|
| S1 | **Developer API-key dialogs exposed to regular users** | `SettingsScreen.kt:112-135`, `387-426` | Violates product requirement: normal users must never enter YouTube/Spotify/SoundCloud API keys. |
| S2 | **Dead toggles** | `SettingsScreen.kt:162-186` | `autoPlayNext`, `mediaNotificationsEnabled`, `clearQueueOnExit`, `dynamicAccents`, and `reducedAnimations` save to DataStore but are never wired to runtime behavior. |
| S3 | **Missing functional categories** | `SettingsScreen.kt` | Missing Accent Color picker, Interface Density, Dynamic Artwork Colors, Skip Silence, Resume Playback, Equalizer/Bass Boost/Virtualizer, Home Section customization, Cache size + Clear cache, Storage stats, Clear All Data, Open-Source Licences, and GitHub link. |

### D. Local Music Discovery Limitations
| # | Finding | Evidence | Impact |
|---|---|---|---|
| L1 | Flat list only | `LocalMediaProvider.kt:94-152` | No `Artists`, `Albums`, `Folders`, or `Recently Added` views. |
| L2 | Missing sorting, search, multi-select, SAF folder picker | `LibraryScreen.kt` | Users cannot sort by Name/Artist/Date/Duration, multi-select to queue/playlist, or browse a folder via `OpenDocumentTree`. |

### E. Provider Integration Reality & Honesty
| Provider | Current State | Required Behavior |
|---|---|---|
| **Local Device** | Real `MediaStore` + SAF `OpenDocument` | Upgrade with folders, albums, artists, sorting, multi-select, and reliable Media3 playback. |
| **YouTube** | Public oEmbed previews (no key) + Data API v3 search/charts when `BuildConfig.YOUTUBE_API_KEY` is configured | Remove user-facing API key dialog; keep developer-owned `BuildConfig` config; show clean availability notice when unconfigured; preview before opening official YouTube app. |
| **Spotify** | Public oEmbed previews + OAuth 2.0 PKCE (`BuildConfig.SPOTIFY_CLIENT_ID`, `dhunplay://spotify-callback`) + AES-256-GCM Keystore tokens | Remove user-facing Client ID dialog; expose clean Connect/Connected/Disconnect UI only; keep client secrets out of APK; honest handoff for protected audio. |
| **SoundCloud** | Public oEmbed previews | Remove user-facing Client ID dialog; clean availability note + preview before official handoff. |

### F. Compiler Deprecation Warnings (17)
- `Icons.Outlined.QueueMusic`, `Icons.Rounded.QueueMusic`, `Icons.Outlined.OpenInNew`, `Icons.Outlined.PlaylistAdd`, and `Icons.Outlined.Logout` should migrate to `Icons.AutoMirrored.*`.

---

## 2. Preserved Working Components
- Pure Kotlin URL validation & detection (`UrlValidator.kt`, `MediaTypeDetector.kt`, `UniversalLinkResolver.kt`) — 23/23 passing unit tests.
- Room database schema v1 (`DhunPlayDatabase.kt`, DAOs, mappers) — preserved without destructive schema changes.
- Keystore AES-256-GCM `SecureStorage.kt` and Spotify OAuth 2.0 PKCE token flow (`SpotifyAuthManager.kt`).
- `ACTION_SEND` / `ACTION_VIEW` deep-link manifest filters and `dhunplay://spotify-callback`.

---

## 3. Repair & Redesign Implementation Order
1. **Playback Engine & Audio Effects Repair** (`AudioEffectsManager`, `PlaybackService`, `UnifiedPlayerManager`, `PreferencesManager`, real preference wiring + resume playback + skip silence + dynamic notification provider).
2. **Local Discovery Upgrade** (`LocalMediaProvider` with folder/album/artist/date metadata, sorting helpers, SAF folder picker).
3. **Design System & 4-Tab Navigation Redesign** (Spotify + NewPipe inspired clean dark AMOLED tokens, dynamic accent colors, density support, 4 tabs: `Home`, `Explore`, `Link Player`, `Library`, single top-bar Settings entry, single Search entry point).
4. **Screens Rebuild** (`HomeScreen`, `ExploreScreen`, `UniversalLinkScreen` / `LinkPreviewScreen` with no instant redirects, `LibraryScreen` with full `On This Device` browser + multi-select + Artists/Albums/Folders, `NowPlayingScreen` + `MiniPlayer`, and complete functional `SettingsScreen` without developer API-key prompts).
5. **Testing, Reports & APK Verification** (`PLAYBACK_TEST_REPORT.md`, `UI_AUDIT_REPORT.md`, `PROVIDER_INTEGRATION_REPORT.md`, expanded unit tests, zero icon deprecation warnings, clean `testDebugUnitTest assembleDebug`).
