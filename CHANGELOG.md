# Storm Changelog

## v0.06 Beta

### ✨ New Features
- **Convx Single-Layer Liquid Glass Engine:** Replaced multi-pass chrome glass with Convx's pooled single-layer AGSL engine (`0.35×` shared backdrop pass) for dramatically smoother scrolling across Home, Search, and menus.
- **Full Liquid Glass Customization (Settings → Appearance):** Added 1:1 Convx glass controls including Blur Strength, Vibrancy, Blur Radius, Menu Backdrop Resolution, Lens Height & Amount, Chromatic Aberration, Depth Effect, Glass Style (`Liquid`, `Blur`, `Transparent`), Surface/Puck/Highlight tint & opacity, Adaptive Contrast, Custom Text Color, Per-Component toggles, Side Panel overrides, Top Bar Blur Style, and an interactive pannable live preview.
- **Mochy Styles Hold-to-Switch Carousel:** Long-press anywhere on the player background (with 110ms quadratic haptic ramp) to smoothly shrink into the live Styles carousel with 2D drag/flick/sink gestures, live previews of all 3 themes (**Flagship**, **iPod**, **Poster**), pagination dots, and **Edit** / **Set** pills.
- **Liquid Glass Search Filter Slider:** Added an interactive Liquid Glass sliding lens pill on the Search filter bar (`All | Songs | Videos | Albums | Artists | Playlists`) with both tap and drag-to-slide support.
- **Album Cover Tap Transition:** Tapping the album cover in the player now expands smoothly directly from the cover's exact bounds and corner radius into a full-screen view and shrinks back on dismiss.
- **Per-Format Audio Decoders (Settings → Playback):** Integrated per-format decoder priority and enable/disable lists for **FLAC**, **AAC**, **Opus**, **MP3**, and **Vorbis** — including in-process Rust/Symphonia decoder support and automatic Samsung float-output protection.
- **Featured Source — Serein Music:** Added **Serein Music** as a featured source in **Sources** with direct links to `https://serein.gaury.dev/` and their Discord community.
- **Storm Discord Community:** Added a dismissible **Storm Discord** banner at the top of Settings and a permanent **Storm Discord** link under **Settings → About**.
- **Developer Options (Settings → Developer Options):**
  - **FPS Counter:** Real-time `Choreographer` FPS & frame-time HUD overlay.
  - **Bypass Sources Output Restriction:** Allows using sources without a connected lossless-capable output device.
  - **Bypass Streaming-Only Restriction:** Force-enables downloading from sources marked as streaming-only.

### 🚀 Improvements & Polish
- **Real Player Theme Preview:** Settings → Appearance now displays real GPU-captured screenshots of your active player instead of a static mockup.
- **Storm Fonts Overhaul:**
  - All 14 marketplace fonts are now hosted directly in the Storm repository (`fonts/`) — fixing all 404 download errors.
  - Clicking **Get** now automatically downloads, applies, and adds the font directly to **Your Fonts**.
  - Custom font picker & importer now strictly accept `.ttf` and `.otf` files only.
  - Switching fonts now smoothly fades text out and back in instead of snapping instantly.
  - Removed the redundant legacy `Font` row in Settings → Theme, keeping **Storm Font**.
- **Cleaned Up Player Themes:** Removed the Turntable theme to keep the 3 focused styles (**Flagship**, **iPod**, **Poster**).

### 🐛 Bug Fixes
- **Home & 3-Dot Menu Scroll Lag:** Fixed double-tree backdrop recording, memoized Home shelves, and bypassed per-frame portal warp shaders when the 3-dot menu is settled at rest.
- **Video Canvas + 3-Dot Menu FPS Drop:** Automatically pauses Video Canvas playback while the player's 3-dot menu is open and removed redundant backdrop captures.
- **Like Button Disappearing in Player 3-Dot Menu:** Fixed accent color resolution in both Light and Dark mode so the Like icon never turns black or disappears.
- **Edge-to-Edge Immersive Mode:** Fixed system bar handling to render true full-bleed transparent status & navigation bars across display cutouts instead of gaming-mode bar hiding.
