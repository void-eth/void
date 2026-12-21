# Void

An Android toolkit app and **LSPosed module** with a dynamic-scope workflow and a
liquid-glass (iOS-style) UI built on the [Kyant0 AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass)
toolkit.

> Current stage: **UI/UX experiment.** The app lists installed apps and manages a
> module scope locally (SharedPreferences + an approval notification that mirrors
> the LSPosed add-to-scope flow). The real Xposed hooking is wired in later.

## What it does now

- Lists installed apps. **User apps only, newest-installed first, by default.**
- Hamburger menu to switch the view — user apps / system apps / all — and the sort
  order — recently installed / oldest installed / name. Choices persist in
  `SharedPreferences`.
- Search box to filter apps by name or package.
- Tap an app → a notification asks to add it to the Void scope; **Approve** adds it.
  Tapping an app that is already in scope removes it immediately.
- Liquid-glass top bar and side menu that refract the list scrolling behind them.

## Requirements

- Min SDK 26 (Android 8.0), target/compile SDK 37 (Android 17).
- Glass refraction uses `RuntimeShader` (Android 13+) and `RenderEffect` (Android 12+);
  on older devices it degrades gracefully to a flat translucent surface.

## Build

APKs are produced two ways, from the same Gradle project:

### GitHub Actions (cloud)

Every push to `main` (and manual **Run workflow**) runs
[`.github/workflows/build.yml`](.github/workflows/build.yml), which installs the
Android 37.2 platform + build-tools 37, builds debug and release APKs, and uploads
them as the **`void-apks`** artifact.

### Local

```bash
./gradlew :app:assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease    # app/build/outputs/apk/release/app-release-unsigned.apk
```

Toolchain: AGP 9.5.3, Kotlin 2.5.0 (AGP built-in Kotlin), Gradle 9.9.3, JDK 21,
Android build-tools 37.0.0, platform `android-37.2`.

## Project layout

```
app/src/main/kotlin/com/voidtoolkit/
  MainActivity.kt            launcher, edge-to-edge, notification permission
  VoidApp.kt                 Application; initialises ScopeManager
  data/                      AppInfo, AppRepository, VoidPrefs (settings)
  scope/                     ScopeManager + notification action receiver
  ui/                        VoidScreen, VoidViewModel
  ui/components/             Glass modifier, app row, menu sheet, icons
  ui/theme/                  Void palette + theme
```

## License

The bundled liquid-glass toolkit is Apache-2.0 (Kyant0).
