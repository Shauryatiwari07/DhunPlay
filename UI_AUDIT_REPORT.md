# UI Audit & Redesign Report — DhunPlay

## Design Direction
Redesigned from an over-bordered card-heavy layout into a clean, natural dark AMOLED interface inspired by **Spotify** (flat `#000000` canvas, dense borderless song rows, pill primary CTAs, white circular play button, square artwork carousels) and **NewPipe** (crisp 16:9 video thumbnails with duration badge overlays, streamlined browsing).

## Before vs After
| Area | Before | After |
|---|---|---|
| **Bottom Navigation** | 5 tabs (`Home`, `Search`, `Universal`, `Library`, `Settings`) | Exactly **4 tabs**: `Home`, `Explore`, `Link Player`, `Library` |
| **Settings Entry** | Duplicated (bottom tab #5 + top-bar gear icon) | **Single entry**: top app bar icon on `Home` |
| **Search Entry** | Tripled (tab #2 + top-bar icon + search bar card) | **Single consistent flow**: search bar routes directly into `Explore` |
| **Provider Tabs** | Separate `YouTubeHub` & `SpotifyHub` screens | Integrated cleanly inside `Explore` |
| **Link Behavior** | Some Home/discovery taps opened external apps immediately | Every external item opens **Preview** first with explicit `Open in <Provider>` button |
| **Visual Style** | Heavy glowing borders, glass cards, verbose helper text | Flat AMOLED surfaces, subtle hairlines, minimal provider dot indicators, dynamic user accent palette (`Violet`, `Indigo`, `Emerald`, `Rose`, `Amber`) & density (`Comfortable` / `Compact`) |
| **Local Music UI** | Flat list only | `Songs` / `Artists` / `Albums` / `Folders`, sort menu, filter box, `Play All`, `Shuffle`, long-press multi-select, SAF `Pick File` & `Pick Folder` |
| **Settings UI** | Limited + exposed developer API-key inputs + dead toggles | Complete 7-category functional Settings with zero API-key inputs and zero dead switches |
| **Dead Code** | Unused duplicate hub/search files | Removed `feature/search`, `feature/youtube`, `feature/spotify` |
