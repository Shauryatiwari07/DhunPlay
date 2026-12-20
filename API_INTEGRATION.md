# API Integration Guide — DhunPlay

DhunPlay uses public **oEmbed** endpoints for zero-credential link previews and supports optional official provider integrations for discovery, search, and account access. You can configure credentials either in `local.properties` (build-time `BuildConfig`) or in **Settings → Providers & Integrations** (stored encrypted in Android Keystore AES-256-GCM).

## 1. YouTube Integration

- **Without credentials**: Public oEmbed (`https://www.youtube.com/oembed`) provides title, channel name, and thumbnail previews for YouTube links.
- **With YouTube Data API v3 key** (`YOUTUBE_API_KEY`):
  - Enables YouTube search in the **Search** tab.
  - Enables trending music chart (`chart=mostPopular`, `videoCategoryId=10`) on **Home** and **YouTube Hub**.
  - Enriches video previews with ISO-8601 duration and descriptions.
- **Setup steps**:
  1. Create a project in Google Cloud Console and enable **YouTube Data API v3**.
  2. Generate an API key (optionally restrict by Android package `com.dhunplay.app` and SHA-1 fingerprint).
  3. Add `YOUTUBE_API_KEY=...` to `local.properties` or enter it in **Settings**.
- **Playback rules**: Playback opens in the official YouTube app or browser. DhunPlay intentionally does **not** remove ads or extract unauthorized background audio streams.

## 2. Spotify Integration

- **Without credentials**: Public oEmbed (`https://open.spotify.com/oembed`) provides title and artwork previews for tracks, albums, playlists, artists, shows, and episodes.
- **With Spotify Client ID** (`SPOTIFY_CLIENT_ID`):
  - Uses **OAuth 2.0 Authorization Code Flow with PKCE** (no client secret needed or stored!).
  - Redirect URI: `dhunplay://spotify-callback`
  - Scopes requested: `user-read-private user-read-email playlist-read-private playlist-read-collaborative`
  - Enables Spotify search, user profile, user playlists in **Spotify Hub**, and richer Web API metadata.
  - Access/refresh tokens are encrypted in Android Keystore AES-256-GCM (`SecureStorage`).
- **Setup steps**:
  1. Create an app in the Spotify Developer Dashboard.
  2. Add `dhunplay://spotify-callback` under **Redirect URIs**.
  3. Copy the **Client ID** (never a Client Secret!) into `local.properties` or **Settings**.
- **Playback rules**: Respects Spotify account eligibility and API restrictions; playback hands off cleanly to the official Spotify app or web player.

## 3. SoundCloud Integration

- **Without credentials**: Public oEmbed (`https://soundcloud.com/oembed`) resolves track, set/playlist, and artist previews.
- **Optional partner client ID**: Placeholder credential field (`SOUNDCLOUD_CLIENT_ID`) is wired securely in `ProviderCredentials` for future authorized SoundCloud partner API search.
- **Playback rules**: Opens directly in the official SoundCloud app or browser.
