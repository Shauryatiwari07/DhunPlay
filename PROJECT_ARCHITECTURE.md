# Project Architecture — DhunPlay

DhunPlay uses **MVVM + Clean Architecture** organized into clear, decoupled packages inside the `:app` module (designed for straightforward extraction into separate Gradle modules if the project grows beyond MVP).

## Package Structure

```text
app/src/main/java/com/dhunplay/app/
├── DhunPlayApplication.kt          # @HiltAndroidApp entry point
├── MainActivity.kt                 # Edge-to-edge host, SplashScreen, share/deep-link & OAuth callback handler
├── navigation/
│   └── DhunPlayApp.kt              # 5-tab NavigationBar, NavHost, MiniPlayer, NowPlaying overlay, PlaylistPicker
├── di/
│   └── AppModules.kt               # Hilt modules (Room, OkHttp/Retrofit, Provider Set bindings)
├── core/
│   ├── common/
│   │   ├── Formatters.kt           # Duration formatting, URL extraction, text sanitization
│   │   └── ExternalAppLauncher.kt  # Safe official-app handoff & share sheet launcher
│   ├── database/
│   │   ├── DhunPlayDatabase.kt     # Room database (version 1)
│   │   ├── EntityMappers.kt        # Entity <-> Domain mappers
│   │   ├── entity/DatabaseEntities.kt
│   │   └── dao/DhunPlayDaos.kt
│   ├── designsystem/
│   │   ├── DhunColors.kt           # AMOLED & provider accent color tokens
│   │   ├── DhunTheme.kt            # Material 3 dark theme, typography, spacing tokens
│   │   └── DhunComponents.kt       # Reusable cards, badges, artwork loader, dialogs, bottom sheets
│   └── security/
│       └── SecureStorage.kt        # Android Keystore AES-256-GCM encrypted preferences
├── domain/
│   └── model/
│       ├── MediaModels.kt          # ProviderType, MediaType, PlaybackCapabilities, MediaItem, MediaResult, ResolutionError
│       └── LibraryAndSettingsModels.kt
├── data/
│   ├── local/PreferencesManager.kt # DataStore user preferences
│   ├── remote/
│   │   ├── RemoteApis.kt           # OEmbed, YouTube Data API v3, Spotify Auth & Web API interfaces
│   │   └── dto/RemoteDtos.kt
│   └── repository/
│       ├── LibraryRepository.kt    # Room CRUD for playlists, favourites, history, links, searches
│       └── UnifiedSearchRepository.kt
├── providers/
│   ├── MediaProvider.kt            # Common provider interface
│   ├── ProviderCredentials.kt      # Resolves Keystore override -> BuildConfig
│   ├── UrlValidator.kt             # Scheme/host allowlist validator & Spotify URI normalizer
│   ├── MediaTypeDetector.kt        # Content type & ID extraction (pure Kotlin)
│   ├── ProviderRegistry.kt         # Hilt multibound provider registry
│   ├── UniversalLinkResolver.kt    # Orchestrator with timeout & error mapping
│   ├── youtube/YouTubeProvider.kt
│   ├── spotify/
│   │   ├── SpotifyAuthManager.kt   # OAuth 2.0 + PKCE + refresh token handling
│   │   └── SpotifyProvider.kt
│   ├── soundcloud/SoundCloudProvider.kt
│   └── local/LocalMediaProvider.kt # MediaStore scanner & SAF URI resolver
├── playback/
│   ├── PlaybackQueue.kt            # Pure Kotlin queue logic (shuffle, repeat, reorder)
│   ├── MediaSessionManager.kt      # Domain <-> Media3 MediaItem conversion
│   ├── PlaybackService.kt          # Foreground MediaSessionService + ExoPlayer + audio focus
│   └── UnifiedPlayerManager.kt     # UI MediaController bridge + progress ticker + history logger
└── feature/
    ├── onboarding/OnboardingScreen.kt
    ├── home/{HomeScreen,HomeViewModel}.kt
    ├── search/{SearchScreen,SearchViewModel}.kt
    ├── universal/{UniversalLinkScreen,UniversalLinkViewModel}.kt
    ├── preview/LinkPreviewScreen.kt
    ├── player/{MiniPlayer,NowPlayingScreen}.kt
    ├── youtube/YouTubeHubScreen.kt
    ├── spotify/SpotifyHubScreen.kt
    ├── library/{LibraryScreen,LibraryViewModel}.kt
    └── settings/{SettingsScreen,SettingsViewModel}.kt
```

## Universal Resolver Workflow

```text
User Input / Share Intent / Deep Link
            │
            ▼
       UrlValidator           (scheme check + host allowlist + normalization)
            │
            ▼
     MediaTypeDetector        (track / video / album / playlist / artist / podcast + ID)
            │
            ▼
     ProviderRegistry         (routes to YouTube / Spotify / SoundCloud / Local adapter)
            │
            ▼
  MediaProvider.resolve()     (oEmbed or authenticated API metadata fetch + 12s timeout)
            │
            ▼
  PlaybackCapabilities Check  (distinguishes NativeLocal vs ExternalOnly vs AuthRequired)
            │
            ▼
    Sealed MediaResult        (Playable | ExternalOnly | AuthenticationRequired | Unsupported | Unavailable | Failed)
```
