<div align="center">

<img src="art/void-logo.svg" width="120" alt="Void logo" />

# Void

Android toolkit and LSPosed module with a liquid-glass UI.

[![Build](https://github.com/void-eth/void/actions/workflows/build.yml/badge.svg)](https://github.com/void-eth/void/actions/workflows/build.yml)
&nbsp;·&nbsp; minSdk 26 &nbsp;·&nbsp; targetSdk 37 (Android 17)

</div>

---

Void lists your installed apps. Tap one to open its tools and switch them on.
The first tool you turn on asks LSPosed to add the app to the module scope;
approve the LSPosed notification and the tool runs the next time the app starts.

Glass UI is built on [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).

> Early stage: the three tools are placeholders that show a toast. Built on the
> modern Xposed API (libxposed 102), so it needs an LSPosed build with API 101+.

### Features

- User apps only, newest installed first, by default.
- Hamburger menu to switch view (user / system / all) and sort
  (recent, oldest, name). Saved to SharedPreferences.
- Live search by name or package.
- Glass top bar and side menu that refract the list behind them.

### Build

```bash
./gradlew assembleDebug      # app/build/outputs/apk/debug/
./gradlew assembleRelease    # app/build/outputs/apk/release/
```

Or let CI do it: every push to `main` builds both APKs and uploads them as the
`void-apks` artifact (see the Actions tab).

Toolchain: AGP 9.5.3, Kotlin 2.5.0, Gradle 9.9.3, JDK 21, build-tools 37.

### Layout

```
app/src/main/kotlin/com/voidtoolkit/
  MainActivity.kt      app list
  ToolsActivity.kt     per-app tool switches
  data/                app list, settings
  scope/               LSPosed service: scope + tool settings
  tools/               tool list shared by the app and the module
  xposed/              module entry point (runs inside hooked apps)
  ui/                  screen, view model, glass components
```
