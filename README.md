<div align="center">

<img src="branding/icon-512.png" width="112" alt="M3U Glow icon">

# M3U Glow

**An IPTV player for Android phones, tablets, and TV.**

[![Release](https://img.shields.io/github/v/release/crstian19/m3u-glow?label=release)](https://github.com/crstian19/m3u-glow/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-6B50FF?logo=android&logoColor=white)](https://developer.android.com)
[![License](https://img.shields.io/badge/license-GPL--3.0-FF60FF)](LICENSE)

</div>

---

M3U Glow plays IPTV streams from your own sources: M3U playlists, Xtream accounts,
and Emby or Jellyfin servers. It has a programme guide (EPG), DLNA casting, an Android TV
app, and no ads.

M3U Glow does not include any channels. You need your own playlist or provider.

## Download

- [GitHub Releases](https://github.com/crstian19/m3u-glow/releases/latest)

## What is different from M3UAndroid

M3U Glow is a fork of [M3UAndroid](https://github.com/oxyroid/M3UAndroid) by
[oxyroid](https://github.com/oxyroid), which was archived in 2026. It adds:

- A new name, icon, and default theme (colors from Charm's
  [charmtone](https://github.com/charmbracelet/x/tree/main/exp/charmtone) palette).
- Its own application ID, so it installs next to M3UAndroid.
- Fixes for crashes and stuck playlist refreshes, and the programme guide named in a playlist
  header is added automatically on the first import.

## Extensions

- [Extension documentation (English)](docs/extensions/README.md)
- [插件文档（简体中文）](docs/extensions/README.zh-CN.md)

Extensions built for M3UAndroid must ask for the
`me.crstian.m3uglow.permission.BIND_EXTENSION_HOST` permission to work with M3U Glow.

## Branding

The icons are generated from `branding/generate.py`. Edit the script and run
`python3 branding/generate.py` from the repository root.

## License

M3U Glow is free software under the [GNU General Public License v3.0](LICENSE), the same
license as M3UAndroid. The original copyright belongs to oxyroid and the M3UAndroid
contributors.
