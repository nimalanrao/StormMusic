# Storm Changelog

## v1.0 (Official Release — versionCode 12)

### Liquid Glass & Visual Engine
- **4 Unified Mutually-Exclusive Modes**: Choose cleanly between **Low End**, **Legacy**, **Glasmio**, and **1:1 Auren Liquid Glass** (`GlassMaterial` IPR + `PrismGlass` spectral dispersion + `BackdropAtlas` + `GlassFlex` + `LiquidPool`). Turning on Low End Mode automatically disables Liquid Glass & dynamic blurs with zero overlap.
- **Global Blur Control**: Adjusting the blur intensity slider in Liquid Glass Settings dynamically updates **all** glass and blur surfaces together — buttons, backgrounds, Home top-right pill, dropdown menus, 3-dot menus, top-edge progressive blur, and bottom sheets.
- **Ultra-Optimized Native Progressive Blur**: Enabled by default using Auden's 2-pass native `TopFadeBlur`.
- **Zero-Lag Green Switches**: Rebuilt `IosSwitch` & `GlasmioSwitch` on pure lightweight Compose Canvas (zero AGSL shader/backdrop overhead) with classic iOS green active tint and smooth directional fade turn-on/turn-off animation.

### 1:1 Auren Player, Lyrics & YouTube Comments
- **1:1 Auren (Auden) Player**: Ported Auden's player geometry (`70dp` thumbnail, `76dp` header, `2dp` scrubber lift), `HeroFade` 64-stop smootherstep full-bleed cover dissolve, `ThinSlider` 2.4x active height & rubber-band overscroll, `PlayerChrome`, `ExpandedPlayPauseMotion`, `PlayerPlayPauseMotion`, `PlayerSkipMotion`, `PlayerSidePanels`, `ArtistCredits`, `QueueSwipeRow`, `LyricsControlsGesture`, `LyricClock`, `SyncedLyricsPanel`, and `MusicVideoLayout` — while preserving Storm's Glasmio Liquid Glass sheets (`AudioPipelineDialog`, `CastDialog`, `GlasmioAudioOutputSheet`, `GlasmioLyricsProviderSheet`, `GlasmioLyricsToolsMenu`, `GlasmioYouTubeCommentsSheet`), Storm's icons, and Storm's Glasmio 3-dot liquid glass menu.
- **Landscape Full-Bleed Mode**: Ported full-bleed artwork & horizontal `EdgeFade` for landscape player layout.
- **Unified Lyrics Tools & Source Sheet**: Consolidated Lyrics, Karaoke, Translation, and Romanization under a fixed-icon right-side glass circle opening a Glasmio Liquid Glass menu with switches, plus a 1:1 Glasmio bottom sheet for Lyrics Sources.
- **YouTube Comments**: Added **Comments** in the player 3-dot menu powered by NewPipeExtractor inside an animated Glasmio Liquid Glass bottom sheet with infinite pagination.

### 1:1 AutoMix, Lock Screen & Navigation
- **1:1 Auden AutoMix**: Ported Auden's `TransitionPlanner`, `TransitionPolicy`, `LoopMix`, `LoopMixSession`, `CrossfadeController`, `MixChoice`, `PairMix`, and native Signalsmith Stretch `loop_mix_renderer`.
- **Customizable Lock Screen Player**: Added Artwork Layout (`Full Bleed`, `Framed`, `Compact`), Clock Size scale (`75%–135%`), Backdrop Dim (`0%–75%`), and Synced Lyrics toggle.
- **Navigation Depth & Collapsing Headers**: Added left/right predictive swipe-back depth effect with pre-curved `44dp` corners, push/pop depth parallax, smooth slide-down dismiss on Audio Pipeline Done & Back buttons (with no background depth shrink on Home/3-dot menus), and Auden's smooth collapsing top-center headers on Settings, Playlist/Album (`...` ellipsis), and Artist (circular avatar + name).
- **Home Branding**: Replaced the Home top pill text with `"STORM"`.

### Settings Reorganization, Downloads, Integrations & Optimization
- **Settings Cleanup**: Moved **Fun** to the utmost bottom with a lightning icon, updated **Beat Particles** & **Lossless Larp** icons, removed **Lyrics Shader Background**, moved **Karaoke** under **Fun** (and completely removed ONNX BS-RoFormer), moved **Network** & **Language** into **Miscellaneous**, and removed Auren from Player Editor.
- **Organized Downloads**: Songs now save cleanly into `Downloads/Storm/<Artist>/<Album>/` (or `Downloads/Storm/<Artist>/` / `Downloads/Storm/Singles/`).
- **Discord RPC, Resonance & Last.fm**: Fixed Discord RPC (Android Chrome web identity, WebView teardown, presence mutex), wired complete Resonance scrobbling lifecycle into `PlaybackService`, and fixed Last.fm sign-in/scrobbling + inline API credentials entry.
- **Anonymous Session Telemetry**: Added privacy-safe Base64 Discord webhook active-user ping (`StormTelemetry`).
- **Size & Performance Trim**: Removed 37 dead duplicate `convxglass`/Zenith glass engine files, `RoformerSeparator`, `VocalCut`, heavy per-frame lyrics fluid shaders, and moved glass shader warmup off blocking cold start.
