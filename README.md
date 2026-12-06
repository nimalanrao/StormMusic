<div align="center">

<img src="Storm.png" alt="Storm App" width="100%" />

<br />

Music client for Android, Android TV, Wear OS, Desktop, and Web.

[![Release](https://img.shields.io/github/v/release/storm/Storm?style=flat-square&labelColor=0d1117)](https://github.com/storm/Storm/releases)
[![Downloads](https://img.shields.io/github/downloads/storm/Storm/total?style=flat-square&labelColor=0d1117)](https://github.com/storm/Storm/releases)
[![Stars](https://img.shields.io/github/stars/storm/Storm?style=flat-square&labelColor=0d1117)](https://github.com/storm/Storm/stargazers)
[![Issues](https://img.shields.io/github/issues/storm/Storm?style=flat-square&labelColor=0d1117)](https://github.com/storm/Storm/issues)
[![License](https://img.shields.io/github/license/storm/Storm?style=flat-square&labelColor=0d1117)](https://github.com/storm/Storm/blob/main/LICENSE)
[![Listening now](https://api.storm.app/api/stats/live/badge.svg)](https://api.storm.app/api/stats/live)

[Download](#download) · [What's New](#whats-new) · [Features](#features) · [Contributing](#contributing) · [Disclaimer](#disclaimer)

</div>

## What's New

- Multi-platform targets: Android TV (`tv`), Wear OS (`wearos`), Desktop (JVM via `sharedUi`), and Web (`web`)
- Listen Together (Party mode) with synced playback and queue server ([backend/README.md](backend/README.md))
- On-demand lyrics translation with timing projection ([docs/LYRICS_TRANSLATION.md](docs/LYRICS_TRANSLATION.md))
- Liquid Glass UI with floating tab bar, smooth blur-fade miniplayer controls, top-bar logo + Replay alignment, and cold-boot logo animation
- Full-player horizontal album cover swipe with preloaded high-res neighbor artwork and dynamic blur
- Depth-layered Audio Pipeline dialog and translucent Account Profile selector
- ClassicPod player mode
- Native DSD audio decoding, bit-perfect USB DAC output, and unrestricted lossless playback on all audio outputs (including speakers)

## Features

**Playback**
- Search, browse, and stream from YouTube Music
- Lossless FLAC/ALAC playback via pluggable module sources, with YouTube Music fallback
- Gapless playback, adjustable crossfade (0-12s), and Automix beta
- Offline downloads with embedded metadata and local library support
- Bit-perfect USB DAC exclusive output (reference: [Mornye](https://github.com/mornyeapp/Mornye))
- Per-network audio quality, playback speed (0.5x-2.0x), skip silence, sleep timer, system equalizer, and codec stats

**Lyrics & UI**
- Word-synced lyrics and animated album canvas (animation credit: [binimum](https://github.com/binimum/am-lyrics))
- Lyrics sources: [lrc.red](https://lrc.red), [BiniLyrics](https://github.com/binimum), [BetterLyrics](https://github.com/better-lyrics/better-lyrics), [LyricsPlus](https://github.com/ibratabian17/YouLyPlus), [SimpMusic](https://github.com/maxrave-dev/SimpMusic), [Unison](https://unison.boidu.dev), [Megalobiz](https://www.megalobiz.com), [KuGou](https://www.kugou.com), [LRCLIB](https://lrclib.net), [Genius](https://genius.com)
- Dynamic artwork theming and Liquid Glass translucent bars

**Accounts & Integrations**
- Google sign-in for personalized library and recommendations
- Spotify playlist and Liked Songs integration
- Discord Rich Presence
- Last.fm and ListenBrainz scrobbling

## Download

Get the latest signed APK from [Releases](https://github.com/storm/Storm/releases). Enable "Install unknown apps" for your browser or file manager to sideload.

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before opening a pull request.

See also: [MAINTAINERS.md](MAINTAINERS.md) · [ADDITIONAL.md](ADDITIONAL.md)

<a href="https://github.com/storm/Storm/graphs/contributors">
  <img src="https://raw.githubusercontent.com/storm/Storm/contributors/contributors.svg" alt="Contributors" />
</a>

## Disclaimer

Storm is an independent third-party client and is not affiliated with Google, YouTube, Spotify, or Discord. It does not host or distribute copyrighted audio; it only plays local files or streams through public or user-authenticated APIs. You are responsible for complying with applicable laws and third-party terms of service.

## License

Licensed under [GPLv3](LICENSE).
