# Storm Changelog

## v0.6.0

```diff
+ Added Hi-Res Authenticity checker in Audio Pipeline (live FFT spectrum, active bit depth, frequency cutoff, lossy detection, and expandable Advanced breakdown)
+ Added Cast and Audio Pipeline actions to the Poster player's 3-dot and top menus
+ Added BitChord migration in Setup and Settings -> Backup & Restore (auto-formats BitChord exports into Storm)
+ Added Discord Rich Presence sign-in step to Setup
+ Added Legacy Liquid Glass (default) and optimized Glasmio Advanced Liquid Glass engine selector
+ Added iOS Liquid Glass sliders and Glasmio-style iOS Color Picker (including Classic Pod shell color)
+ Added Storm Font customization (Letter Spacing, Text Size, Font Weight)
+ Added gaury and nxfu to About -> Credits
+ Added animated close button on Settings Discord banner (reappears after 2 days)
+ Added hard download & bypass blacklist for gaury.dev and locked Source Threads to 1 while Serein is enabled

= Fixed DASH lossless playback and transport-aware quality auditions (PR #1 by @nxfu)
= Fixed Automix ONNX model download URL so models download cleanly
= Fixed background battery & thermal draw (zero-DSP fast PCM pass-through, smart WakeLock, event-driven lyrics ticker, paused background UI frame loops)
= Fixed Legacy Liquid Glass MiniPlayer big-to-small transition glitch
= Fixed Default Player Theme 1:1 live preview in Settings -> Appearance
= Fixed bottom navbar depth animation sliding down smoothly as the player lifts up
= Fixed 3-dot menu icon greying, Downloading progress wrapping, and pink/rainbow tint
= Fixed wide Storm Font layout overlap in Settings rows
= Redesigned Setup screen into a clean, gradient-free Apple-style flow
= Moved Storm for Wear OS under Developer Options and Reduce Animation / Blur / Blend under Liquid Glass
= Updated FPS counter to plain borderless numbers at top-left above all layers
= Enabled Legacy Liquid Glass, Rust/Symphonia audio decoders, and animated cover over cellular by default
= Moved Storm Discord and GitHub Repository into a dedicated Community card in About

- Removed Convx Liquid Glass engine and heavy Advanced Liquid Glass preview
- Removed top GitHub card from Settings (kept Discord banner only)
- Removed swipe album-cover overlay and top drag-handle line in the player
- Removed Listen Together UI while work-in-progress
- Removed Version, Changelogs, Contributors rows, and ighqs from About
```

## v0.06 Beta

### ✨ New Features
- **Unified Convx Single-Layer Liquid Glass Engine:** Replaced multi-pass chrome glass with Convx's pooled single-layer AGSL engine (`0.35×` shared backdrop pass) unified simultaneously across the **Mini Player**, **Bottom Navigation Bar**, and **Search Circle** with matching presets (**Liquid**, **Blur**, **Transparent**, **Crystal**).
- **Liquid Glass Customization Overhaul (Settings → Appearance → Liquid Glass):**
  - Glasmio Liquid Glass sliders across all controls with clean SF-style monochrome iOS icons.
  - **iOS 3-Tab Color Picker** (`Grid | Spectrum | Sliders`) for surface tint, highlight, puck, and text colors.
  - Scroll-isolated **Refraction Test** preview with normal album covers and matching Mini Player + Bottom Nav Bar icons that never collapses the real bottom bar.
  - **Progressive Blur** moved into Liquid Glass settings (enabled by default using lightweight Haze blur) with a customizable **Progressive Blur Bleed** depth slider.
- **Mochy Styles Hold-to-Switch Carousel:** Long-press anywhere on the player background (110ms quadratic haptic ramp) to smoothly enter the Styles carousel for **Default**, **Classic Pod**, and **Poster**, with accidental-tap guards until animations finish and zero-overhead GPU snapshot mirroring.
- **Shared-Element Album Cover Transitions:** Tapping album, playlist, or artist covers across Home, Search, Library, Radio, and Detail smoothly morphs the artwork from small card to large hero cover and back.
- **Liquid Glass Search Filter Slider:** Search filters (`All | Songs | Videos | Albums | Artists | Playlists`) and sources now use the Glasmio Liquid Glass segmented slider.
- **New Audio Decoder Settings (Settings → Playback):**
  - Master **New Audio Decoder** toggle (OFF by default) that smoothly morph-expands per-format decoder priority cards (**FLAC**, **AAC**, **Opus**, **MP3**, **Vorbis**), including Rust/Symphonia in-process codecs and automatic Samsung float-output protection.
  - Liquid Glass toggle switches and spring-animated drag-to-reorder rows with haptic ticks.
- **Source Threads & Featured Source (Settings → Sources):**
  - Added **Source Threads** (`1 | 2 | 3` concurrent downloads and source streams) plus spring-animated drag-to-reorder priority rows.
  - Added **Serein Music** as a Featured Source (`https://serein.gaury.dev/` + Discord community).
- **Listen Together — Direct IP-to-IP Mode:** Added direct peer-to-peer IP-to-IP hosting & joining (no relay server or account sign-in required) alongside a bottom red security warning that direct IP-to-IP has no relay or encryption protection and exposes your IP address.
- **Developer Options (Settings → Developer Options):**
  - **FPS Counter:** Real-time `Choreographer` FPS & frame-time HUD overlay.
  - **Bypass Sources Output Restriction:** Allows using sources without a connected lossless-capable output device.
  - **Bypass Streaming-Only Restriction:** Force-enables downloading from sources marked as streaming-only.
- **Settings Community, Credits & In-App Changelogs:**
  - Unclosable **Join Storm Discord** (`https://discord.gg/6PyEWuxvX`) and **GitHub Repository** (`https://github.com/nimalanrao/StormMusic`) cards at the top of Settings and in About.
  - Updated Software Updates icon to Download and organized Credits (**nimalanrao**, **Mochy Music**, **BitChord**, **Glasmio**).

### 🚀 Improvements & Polish
- **Zero-Crop Player Theme Preview:** Settings → Appearance mirrors real GPU snapshots at exact aspect ratio (`ContentScale.Fit`) without double-rendering or clipping.
- **Smooth Bottom Tab Switching:** Eliminated full-screen RenderEffect blur during tab switches and bounded Coil 3 concurrent image fetches/decodes with a larger RAM cache so switching Explore, Radio, Library, and Search stays smooth.
- **Storm Fonts Overhaul:**
  - All 14 marketplace fonts are hosted directly in the Storm repository (`fonts/`) — fixing all 404 download errors.
  - Clicking **Get** automatically downloads, applies, and adds the font directly to **Your Fonts**.
  - Custom font picker & importer strictly accept `.ttf` and `.otf` files only.
  - Switching fonts smoothly crossfades text instead of snapping instantly.
  - Removed the redundant legacy `Font` row in Settings → Theme, keeping **Storm Font**.
- **Cleaned Up Player Themes:** Removed the Turntable theme to focus on **Default**, **Classic Pod**, and **Poster**.

### 🐛 Bug Fixes
- **Home & 3-Dot Menu Scroll Lag:** Fixed double-tree backdrop recording, memoized Home shelves, and bypassed per-frame portal warp shaders when the 3-dot menu is settled at rest.
- **Video Canvas + 3-Dot Menu FPS Drop:** Automatically pauses Video Canvas playback while the player's 3-dot menu is open and removed redundant backdrop captures.
- **Like Button Disappearing in Player 3-Dot Menu:** Fixed accent color resolution in both Light and Dark mode so the Like icon never turns black or disappears.
- **Edge-to-Edge Immersive Mode:** Fixed system bar handling to render true full-bleed transparent status & navigation bars across display cutouts instead of gaming-mode bar hiding.
