<div align="center">

<img src="art/logo.svg" width="120" alt="Void logo" />

# Void

Android toolkit and LSPosed module with a liquid-glass UI.

[![Build](https://github.com/void-eth/void/actions/workflows/build.yml/badge.svg)](https://github.com/void-eth/void/actions/workflows/build.yml)
&nbsp;·&nbsp; minSdk 26 &nbsp;·&nbsp; targetSdk 37 (Android 17)

</div>

---

Void lists your installed apps and lets you add each one to the module scope.
Tap an app, approve the notification, and it is in scope; tap it again to remove it.

Glass UI is built on [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).

> Early stage: this is the UI/UX pass. Scope is stored locally for now; the
> Xposed hooking is wired in later.

### Features

- User apps only, newest installed first, by default.
- Hamburger menu to switch view (user / system / all) and sort
  (recent, oldest, name). Saved to SharedPreferences.
- Live search by name or package.
- Glass top bar and side menu that refract the list behind them.

### Build

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/
./gradlew assembleRelease    # app/build/outputs/apk/release/ (unsigned)
```

Or let CI do it: every push to `main` builds both APKs and uploads them as the
`void-apks` artifact (see the Actions tab).

Toolchain: AGP 9.5.3, Kotlin 2.5.0, Gradle 9.9.3, JDK 21, build-tools 37.

### Layout

```
app/src/main/kotlin/com/voidtoolkit/
  MainActivity.kt      launcher + edge-to-edge
  data/                app list, settings
  scope/               scope store + notification actions
  ui/                  screen, view model, glass components
```
