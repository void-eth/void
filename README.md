<div align="center">

<img src="art/void-logo.svg" width="112" alt="Void logo" />

# Void

A toolkit to bypass Flutter TLS and SSL pinning and evade VPN and
developer-mode detection, on LSPosed and Vector.

[![Build](https://github.com/void-eth/void/actions/workflows/build.yml/badge.svg)](https://github.com/void-eth/void/actions/workflows/build.yml)
&nbsp;·&nbsp; Android 8.0 (API 26) to Android 17 (API 37)

<br/>

<img src="art/screenshots/home.png" width="200" alt="App list" />
&nbsp;
<img src="art/screenshots/tools.png" width="200" alt="Per-app tools" />
&nbsp;
<img src="art/screenshots/menu.png" width="200" alt="App controls" />
&nbsp;
<img src="art/screenshots/credits.png" width="200" alt="Credits" />

</div>

---

Void lists your installed apps. Open one, switch on the tools you want, and the
framework scopes that app for you. The hooks take effect the next time it launches.

### Tools

- **Flutter TLS**: bypass certificate checks in Flutter apps
- **SSL Unpinning**: defeat pinning across the common libraries
- **Hide VPN**: keep an active VPN out of sight
- **Hide Dev Options**: report developer mode and ADB as off
- **PairIP Bypass**: defeat Google Play PairIP checks and its forced exits

Each app keeps its own set of tools, so nothing runs where you did not ask for it.

### Requirements

- LSPosed or Vector on the modern Xposed API (101 or newer)
- Android 8.0 (API 26) or newer

### Build

```bash
./gradlew assembleRelease
```

Every push to `main` builds the APKs on GitHub Actions and uploads them as the
`void-apks` artifact.

### Credits

Built by [void-eth](https://github.com/void-eth). Glass UI from
[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass). The
in-app Credits screen lists the research behind each tool.
