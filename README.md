<div align="center">

<img src="art/void-logo.svg" width="120" alt="Void logo" />

# Void

Per-app bypass tools for LSPosed and Vector, wrapped in a liquid-glass UI.

[![Build](https://github.com/void-eth/void/actions/workflows/build.yml/badge.svg)](https://github.com/void-eth/void/actions/workflows/build.yml)
&nbsp;·&nbsp; minSdk 26 &nbsp;·&nbsp; targetSdk 37

</div>

---

Pick an app, flip on the tools you want. Void asks the framework to scope that
app; the tools take effect the next time it launches.

### Tools

- **Flutter TLS**: bypass certificate checks in Flutter apps
- **SSL Unpinning**: defeat pinning across the common libraries
- **Hide VPN**: keep an active VPN out of sight
- **Hide Dev Options**: report developer mode and ADB as off

### Requirements

- LSPosed or Vector on the modern Xposed API (101+)
- Android 8 (API 26) or newer

### Build

```bash
./gradlew assembleRelease
```

Every push to `main` builds the APKs on GitHub Actions (the `void-apks` artifact).

### Credits

Built by [void-eth](https://github.com/void-eth). Glass UI from
[Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).
The in-app Credits screen lists the research the tools build on.
