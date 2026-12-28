# Storm Changelog

## v0.9.0 Beta

```diff
+ Upgraded InnerTubeX YouTube stream extractor from v0.7.0 to v0.14.0 to fix broken YouTube audio & video streaming playback
+ Added Zenith iOS 27 Liquid Glass engine (`ZENITH` mode) with AGSL rim shader, clarity presets, and full navigation bar & indicator tuning
+ Added full-screen Lock Screen Player with compact/large clock styles, animated Canvas & motion artwork, tall 3:4 cover crop, flashlight & Open Storm quick actions, show-while-paused, and keep-screen-awake options (from BitChord v1.12)
+ Added 1:1 Melzo Spotify redesign pages (Home with sticky avatar/filter pills & 2-column shortcuts, Explore "Browse all" vibrant tilted-cover grid, and Your Library with list/grid toggle) plus the 1:1 Melzo app theme and Music Player theme
+ Added Settings -> Fun Mode with Apple Music-style per-glyph Lyrics Shader, ultra-detailed AGSL Lyrics Shader Background (domain-warped fluid silk/aurora gradient with OLED dithering), Rockly Flow (Beta) swirling fluid backdrop, and Beat-Reactive Player Particles with sensitivity, intensity, amount, size, speed, and glow controls
+ Added LastWave Lyrics (open-source line & word-synced catalog) and Spicy Lyrics (syllable & line-synced lyrics with optional Bearer API key) sources
+ Added encrypted DNS-over-HTTPS (DoH) resolver and in-app DNS provider selector
+ Replaced the Player Editor top drag coordinates banner with thin low-opacity alignment guide lines directly on the player preview (center axes, element crosshairs, and edge snap guides)
+ Gated Mochy-Music player theme modules compatibility and the Styles "+" importer cleanly under Settings -> Fun Mode
+ Bundled MonaSans Expanded Bold font and added LastWave, Melzo, and Zenith credits avatars
+ Renamed Performance Mode to Low End Mode across Setup and Settings

= Fixed app crashes and optimized performance across Glasmio, Zenith Liquid Glass blur options, and dynamic blur effects (safe empty backdrop fallbacks, capped resolution/blur radii, zero/released GraphicsLayer guards, re-entrant capture protection, API-guarded RenderEffect blur, and AGSL shader fallbacks)
= Fixed AutoMix & Crossfade handoff stalls and incoming track error recovery during loop arming and blending
= Fixed addon rate-limit cooldown stalls (fails fast to fallback sources on long Retry-After headers) and skipped byte-range preloading on manifest streams
= Fixed LAN Connect server port bind conflicts by verifying port availability before binding
```

## v0.8.0 Beta

```diff
+ Rebuilt the Flagship Player Editor bottom dock as a Glasmio Liquid Glass sheet (`GlasmioSheetSurface`) with smooth morph animations across Overview, elements, and sub-tabs, pixel-accurate measured element outlines, and isolated touch layers so controls never bleed through to the preview
+ Restricted Player Style editing to the Flagship theme (hidden for Poster) and moved Hide Player Handle from Settings -> Miscellaneous into Flagship Editor -> Overview
+ Upgraded the Flagship Background Blur slider to full 0%–100% control (0% completely removes background blur over pure black, 60% matches the Flagship default, and 61%–100% adds extra GPU blur & bloom)
+ Moved the drag-to-move X/Y coordinates banner exclusively to the top of the Player Editor with smooth fade-in, fade-out, and blur-fade animations on both pill and text
+ Redesigned both the Audio Output menu and the Karaoke mixer as thick Glasmio Liquid Glass sheets with GlasmioVolumeSlider, GlasmioSwitch, GlasmioSegmentedControl, and GlasmioSlider controls
+ Added hold-to-slide continuous menu selection on the top-right Home account button and the Player 3-dot menu
+ Added app-wide multi-second Hold-to-Delete and Hold-to-Reset confirmation animations across Storage, Cached Lyrics, model deletions, Settings resets, alerts, and the Player Editor
+ Added live Liquid Glass download progress bars for Automix, Karaoke SCNet, and BS-RoFormer ONNX models (with TeamBitChord/BitChord release fallback URLs)
+ Upgraded Cached Lyrics viewer to a Liquid Glass sheet with smooth spring navigation transitions and per-item / clear-all Hold-to-Delete
+ Added Karaoke 4-stem vocal separation (SCNet & BS-RoFormer ONNX engines) with real-time Vocals, Drums, Bass, and Other sliders in the lyrics view (from BitChord v1.11)
+ Redesigned the Up Next Queue header and playback controls with smooth header state transitions, AutoMix toggle, AutoPlay repeat notes, circular active indicators, and animated shuffle/repeat badges on the queue button (from BitChord v1.11)
+ Added playback-synced lyrics strip marquee for both word-synced and line-synced lyrics, plus smooth lyric slot open/collapse animations (from BitChord v1.11)
+ Added YouTube Speed Dial shelf ("Listen again" grid with loading skeleton), YouTube Music category chips, customizable Home section order & visibility, and shuffled Find Your Mood on refresh (from BitChord v1.11)
+ Added Resonance scrobbling (configurable server, credentials, threshold, now-playing, and durable offline listen queue) (from BitChord v1.11)
+ Added Auto-play on Bluetooth connection, Keep Screen On in Now Playing, in-app Haptic Feedback toggle with manual playback haptics, and Disable artist's looping video toggle (from BitChord v1.11)
+ Added configurable HTTP/SOCKS proxy support for addons, plain-HTTP local-network addon support in prod, base64 addon share blobs, and Replace Videos with Tracks fast addon resolution (from BitChord v1.11)
+ Added credited artist picker dialog, AC-4 Dolby Atmos platform decoding & tagging, LDAC Bluetooth codec suggestion, playlist song suggestions, and full Swedish & Persian translations (from BitChord v1.11)
+ Overhauled Android Auto with four root tabs, sharp inline cover grids, Listen Together in the car, resumable playback, offline fixes, and stable queue scrolling (from BitChord v1.11)
+ Added YouTube stream refusal recovery: PlayabilityLog diagnostics, per-network IPv4 dual-stack fallback with automatic connect guard, signed-in WEB_REMIX priority with 30-minute backoff, 1.5s hedged audio asks, visionOS audio & video fallbacks, and NewPipe video-only fallback (from BitChord v1.11.1)

= Fixed app crashes when opening and closing the lyrics view (non-bouncy collapse spring & safe geometry clamping)
= Fixed Karaoke sheet crashes and non-working vocal separation (hoisted sheet above lyrics idle-fade timer, removed layout-pass state mutation & recursive slider backdrop loops, fixed PlaybackService timeline/slider syncing, Downloads/sibling cache lookup, linear resampler fallback, and cold-start benchmark false TooSlow deletion)
= Fixed overlapping element outlines, mis-sized hitboxes, skeleton clutter, and touch-through glitches in the Flagship Player Editor
= Fixed `[bg:]` background vocal rows and double-stamped syllable splitting in Enhanced LRC & LRCLIB lyrics, plus HTML entity decoding, duet `v1:`/`v2:` tag stripping, and RTL Arabic/Hebrew alignment (from BitChord v1.11 & v1.11.1)
= Fixed shared OkHttp dispatcher shutdown crash when closing Ktor clients and moved source/proxy connection eviction off the main thread (from BitChord v1.11.1)
= Fixed unclickable Edit button in the Player Styles editing menu and blank album artwork / background after returning from background
= Fixed BS-RoFormer ONNX vocal separation model (official full-opset ONNX Runtime 1.28.0, verified 931 MB SHA-256 manifest, low-memory session options, and live mode switching) and dual-download progress bar glitch
= Fixed Spotify in-app sign-in email step & 50-song import batch drops, Last.fm browser sign-in, Cast adjustable background volume, Discord button label preview & `{song_name}` crash, History "Remove from history" option, artist-video toggle leaving album animated covers intact, playlist "Download all", Automix RAM usage, and lyrics share card jitter (from BitChord v1.11)
= Replaced remaining plain Material sliders and Karaoke settings pills with Glasmio Liquid Glass sliders and segmented controls
= Reordered Settings -> Storage cache actions to Clear song cache, Clear image cache, Clear lyrics cache, Cached lyrics
- Removed Hide Player Handle from Settings -> Miscellaneous (now lives inside Flagship Editor -> Overview)
```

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
