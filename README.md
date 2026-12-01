<div align="center">

<img src="docs/images/icon.png" width="96" alt="Aurora icon">

# Aurora

**A Liquid Glass Chromium WebView browser for Android with floating side-rail chrome, spatial tab overview, extensions, and site translation**

Java · Android 8.0+ · Chromium WebView · AGSL Liquid Glass · Extensions

[![Latest release](https://img.shields.io/github/v/release/Bundelldebug/aurora-android?label=latest)](https://github.com/Bundelldebug/aurora-android/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Bundelldebug/aurora-android/total)](https://github.com/Bundelldebug/aurora-android/releases)
[![License](https://img.shields.io/github/license/Bundelldebug/aurora-android)](LICENSE)

[**Download APK**](https://github.com/Bundelldebug/aurora-android/releases/latest) · [All releases](https://github.com/Bundelldebug/aurora-android/releases) · [한국어](README-ko.md)

<table>
<tr>
<td width="30%"><img src="docs/images/phone-start-light.png" alt="Aurora portrait start page"></td>
<td width="70%"><img src="docs/images/tablet-wide-library.png" alt="Aurora wide tablet carousel library"></td>
</tr>
<tr>
<td align="center">Portrait Side-Rail Chrome</td>
<td align="center">Tablet Toolbar &amp; Carousel Popover</td>
</tr>
</table>

</div>

> These captures are rendered from the Robolectric UI test suite (`AuroraUiTest`). Live Chromium page rendering, CRX extension execution, VPN routing, and home-screen widget behavior have not been verified on physical devices.

## Contents

[Features](#features) · [Home-screen Widget](#home-screen-widget) · [Install](#install) · [Privacy and network](#privacy-and-network) · [Known limits](#known-limits) · [Build](#build)

## Features

### Floating Side Rail, Search Dropdown & Popover Menu

<table>
<tr>
<td width="33%"><img src="docs/images/phone-search-dropdown.png" alt="Anchored search suggestions"></td>
<td width="33%"><img src="docs/images/phone-menu.png" alt="Compact page menu"></td>
<td width="33%"><img src="docs/images/phone-library.png" alt="Library sheet"></td>
</tr>
<tr>
<td align="center">Anchored Search Suggestions</td>
<td align="center">Zoom &amp; Page Menu</td>
<td align="center">Carousel Library</td>
</tr>
</table>

- **Floating Chrome (`9.5 A1A1` Redesign)**: Vertical top-right Back/Reader rail and bottom-right New Tab/Tabs capsule paired with a translucent bottom pill bar (`Side Rail`, `Bottom Classic`, or `Top` selectable). Wide screens display a unified floating toolbar and live scrollable multi-tab strip.
- **Spatial Tab Overview**: Single-tab centered hero preview vs. multi-tab grid ([tabs preview](docs/images/phone-tabs.png)), horizontal swipe between Normal and Private tabs, inline tab filtering, and multi-column tablet support.
- **Anchored Liquid Glass Controls**: Direct page zoom (`%`) stepper, Hide Distractions overlay, per-domain translation toggles, carousel Library popover, and wide anchored menu popovers ([tablet popover](docs/images/tablet-wide-popover.png)).
- **Security, Extensions & PWAs**: Per-domain WebView permission prompt, `intent://` scheme validation, nonce-isolated extension JS bridge, ZIP-bomb bounded CRX installation, Security Shield, and SAF sync.

## Home-screen Widget

<table>
<tr>
<td width="50%"><img src="docs/images/widget-aurora-light.png" alt="Aurora Clear Liquid Glass widget light"></td>
<td width="50%"><img src="docs/images/widget-aurora-dark.png" alt="Aurora Clear Liquid Glass widget dark"></td>
</tr>
<tr>
<td align="center">Clear Liquid Glass Widget (Light)</td>
<td align="center">Clear Liquid Glass Widget (Dark)</td>
</tr>
</table>

Quick search bar plus one-tap **Search**, **Private Tab**, **New Tab**, and **Security Shield** orbs directly on your home screen.

## Install

**Requires:** Android 8.0 (API 26) or newer

1. Download `Aurora_Android.apk` from the [latest release](https://github.com/Bundelldebug/aurora-android/releases/latest) (or update via **State**).
2. Allow installing from your browser or file manager when prompted.

> **Self-signed APK.** Play Protect may ask you to confirm installation because the APK is signed with the project's own key. In-app updates verify GitHub Releases HTTPS URLs (`Bundelldebug/aurora-android`).

## Privacy and network

- **Local-first browsing**: Tabs, bookmarks, reading list, custom wallpapers, and history remain on your device unless you configure optional SAF sync.
- **Security controls**: Explicit site permission sheets, reader HTML tag sanitization, `allowBackup=false`, and safe external `intent://` URI checks.

## Known limits

- Verified on host Robolectric tests (`OK (7 tests)`); **live Chromium WebView pages, extensions, webpage translation requests, and home-screen widget placement have not been tested on physical hardware**.
- Report issues in [Issues](https://github.com/Bundelldebug/aurora-android/issues) with your Android version and reproduction steps.

## Build

Requires JDK 21 and Android SDK Build-Tools 35 (`aapt2`, `d8`, `zipalign`, `apksigner`).

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1
```

Outputs `dist/Aurora_Android.apk`.

## License

[MIT License](LICENSE)

An independent open-source project, not affiliated with Samsung Electronics, Apple Inc., or Google LLC.
