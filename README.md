<div align="center">

<img src="logo.png" alt="CompassX app icon" width="112">

# CompassX

### Free, open-source Material 3 Expressive compass & spirit level for Android.

Precision 72-tick compass dial, 2D bullseye & 1D edge inclinometer, tactile haptic detents, and 18+ expressive theme combinations. No ads, no accounts, no cloud: sensor processing stays on your phone.

<p>
  <a href="https://github.com/nobrocoding/CompassX/releases/latest"><img src="https://img.shields.io/badge/Download-CompassX-D9381E?style=for-the-badge&logo=android&logoColor=white" alt="Download the latest CompassX"></a>
  <a href="https://github.com/nobrocoding/CompassX/issues/new/choose"><img src="https://img.shields.io/badge/Report-an%20issue-111111?style=for-the-badge&logo=github&logoColor=white" alt="Report a problem or request a feature"></a>
</p>

<p>
  <a href="https://github.com/nobrocoding/CompassX/releases">All releases</a>
  · <a href="https://github.com/nobrocoding/CompassX/issues">Issues</a>
  · <a href="#build-and-run-from-source">Build from source</a>
</p>

<p>
  <a href="https://github.com/nobrocoding/CompassX/stargazers"><img src="https://img.shields.io/github/stars/nobrocoding/CompassX?style=flat-square&color=FF9F0A" alt="GitHub stars"></a>
  <a href="https://github.com/nobrocoding/CompassX/network/members"><img src="https://img.shields.io/github/forks/nobrocoding/CompassX?style=flat-square&color=64D2FF" alt="GitHub forks"></a>
  <a href="https://github.com/nobrocoding/CompassX/releases/latest"><img src="https://img.shields.io/github/v/release/nobrocoding/CompassX?include_prereleases&style=flat-square&color=0A84FF&label=latest%20release" alt="Latest release"></a>
  <a href="https://github.com/nobrocoding/CompassX/releases"><img src="https://img.shields.io/github/downloads/nobrocoding/CompassX/total?style=flat-square&color=BF5AF2&label=installs" alt="Total installs from GitHub releases"></a>
  <img src="https://img.shields.io/badge/status-1.0--beta-D9381E?style=flat-square" alt="Beta">
  <img src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 7.0 or newer">
  <img src="https://img.shields.io/badge/built%20with-Kotlin%20%26%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin and Jetpack Compose">
  <a href="#license"><img src="https://img.shields.io/badge/license-MIT%20%2F%20Apache--2.0-111111?style=flat-square" alt="License: MIT or Apache-2.0"></a>
</p>

<h3>Star history</h3>

<a href="https://star-history.com/#nobrocoding/CompassX&Date">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=nobrocoding/CompassX&type=Date&theme=dark">
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=nobrocoding/CompassX&type=Date">
    <img alt="Star history of CompassX" src="https://api.star-history.com/svg?repos=nobrocoding/CompassX&type=Date" width="480">
  </picture>
</a>

</div>

**CompassX** combines a precision **Compass** and a dual-mode **Spirit Level** in a focused, sensor-driven Android instrument built with **Jetpack Compose** and **Material 3 Expressive** design. Everything runs locally on your device's sensors—no accounts, no analytics, and no ads.

## What you can do

### Precision 72-Tick Compass

- Smooth, real-time rotating bezel with cardinal directions (`N`, `NE`, `E`, `SE`, `S`, `SW`, `W`, `NW`) and shortest-path angle rotation (crossing `359° → 0°` rotates smoothly forward).
- Subtle **±0.7° cardinal magnetic snap** detent when aligned with `N`, `E`, `S`, or `W`.
- **Target Bearing Lock:** tap the dial to lock a target heading and track your live offset (`0° ON`, `+R`, `-L`) with a one-tap unlock button.
- **True North / Magnetic North toggle:** computes geomagnetic declination when location permission is granted, falling back gracefully to Magnetic North if unavailable.
- **Integrated mini level:** live tilt readout directly on the compass screen.
- **Telemetry cards:**
  - **Coordinates:** switch between `DMS` and `DEC`, with one-tap copy.
  - **Elevation:** live altitude in `m` or `ft` with signal quality status (`Good`, `Weak`, `Low GPS`, `GPS…`, `No GPS`).
  - **Magnetic Field:** real-time µT strength with automatic quality detection (`Good`, `Fair`, `High` interference, `Weak`).
- Built-in **SIM badge / controls** for testing when hardware sensors are unavailable.

### Spirit Level & Inclinometer

- **2D Bullseye Level:** surface spirit level displaying live **Roll (X)** and **Pitch (Y)**, marking exact level within `±0.8°`.
- **1D Edge Inclinometer:** edge horizon gauge for vertical and horizontal surface alignment, marking exact level within `±0.8°`.
- **Adaptive Auto Level:** optional setting to automatically switch between **2D Bullseye** (flat surface) and **1D Edge** (vertical/tilted).
- **Zero / Calibrate & Reset Zero:** set a custom reference offset on any surface and reset it anytime.

### Tactile Haptics & Auto-Calibration

- **Bezel Tick Interval:** choose tactile detent frequency while turning — `Off`, `1°`, `5°` *(default)*, or `15°`.
- **Haptic Intensity:** pick `Subtle` (`60 / 8 ms`), `Crisp` (`145 / 14 ms`, *default*), or `Strong` (`235 / 22 ms`).
- **Live Sensor Diagnostics:** shows auto-calibration status with real-time µT field readings and auto-filtering alerts in high-interference or weak-field environments.
- **Open Source & Updates:** quick links to the repository, GitHub Releases, and Issues tracker, plus a dynamic version badge (`v1.0-beta`).

### Theme Studio

Personalize **CompassX** with **3 main surface modes**, **6 built-in instrument palettes (sub-themes)**, **Material You Dynamic Color**, and **High Contrast** mode. All choices are persisted locally via DataStore Preferences.

## Themes & palettes

### Main surface modes

| Mode | Description |
|---|---|
| **System** | Automatically follows your device's light or dark theme |
| **Light** | Clean, high-legibility light instrument surfaces |
| **Dark** | Deep dark surfaces *(default)* optimized for low-light reading |

### Built-in instrument palettes (sub-themes)

| Palette | Style | Dark Accent | Dark Canvas | Light Accent | Light Canvas |
|---|---|---|---|---|---|
| **OnePlus Vermilion** *(default)* | Precision crimson default | `#D9381E` | `#0E0E11` | `#D9381E` | `#FDF8FD` |
| **Botanical** | Expressive forest lime | `#8CE668` | `#0F1511` | `#1D6B31` | `#F5FAF6` |
| **Cobalt** | Telemetry cyan blue | `#67E8F9` | `#0F141A` | `#1D4ED8` | `#F5F8FC` |
| **Terracotta** | Warm burnt clay tone | `#C85228` | `#171210` | `#B83B0A` | `#FCF7F4` |
| **Ultraviolet** | Deep royal violet pulse | `#8B5CF6` | `#14111B` | `#6D28D9` | `#F9F6FD` |
| **Monochrome** | Swiss titanium contrast | `#FFFFFF` | `#111113` | `#18181B` | `#F8F8FA` |

### Additional theme modifiers

- **System Dynamic Color:** pulls wallpaper-derived Material You colors on **Android 12+ (API 31+)**.
- **High Contrast:** boosts foreground contrast, outline opacity, and dial tick sharpness for maximum readability.

## Supported Android versions

- **Android 7.0 (API 24) or newer** is required (`compileSdk 37`, `targetSdk 37`).
- Package ID: `com.aistudio.compasslevel.vqrmkx`
- Current version: `v1.0-beta`

## Download

<p>
  <a href="https://github.com/nobrocoding/CompassX/releases/latest"><img src="https://img.shields.io/badge/Go%20to-Latest%20Release-D9381E?style=for-the-badge&logo=github&logoColor=white" alt="Go to the latest release page"></a>
</p>

Open the release page and download the signed `.apk` from **Assets**, then install it on your Android device.

### Install the latest APK via ADB

On Windows (PowerShell):

```powershell
# 1 — download the latest APK
$url = (Invoke-RestMethod "https://api.github.com/repos/nobrocoding/CompassX/releases/latest").assets |
       Where-Object { $_.name -like "*.apk" } |
       Select-Object -First 1 -ExpandProperty browser_download_url
Invoke-WebRequest $url -OutFile compassx.apk

# 2 — install
adb install -r compassx.apk
```

## Privacy and sensor use

CompassX processes all magnetometer, accelerometer, rotation, and optional location readings locally on your device. Location permission is only used for **True North declination**, **Coordinates**, and **Elevation**—if denied, CompassX automatically falls back to **Magnetic North**. Nothing is uploaded to any server.

## Technology

- **Language:** Kotlin (Java 11 target)
- **UI:** Jetpack Compose & Material 3 (`material-icons-core`, `material-icons-extended`)
- **State & Persistence:** ViewModel, StateFlow, Lifecycle Runtime Compose, AndroidX DataStore Preferences
- **Sensors & Haptics:** Android `SensorManager` & `Vibrator` / `VibrationEffect`
- **Testing:** JUnit, Robolectric, Compose UI Test, Espresso

## Build and run from source

### Requirements

- Android Studio with JDK 11+ (JBR)
- Android SDK Platform 37

### Build a debug APK

```bash
git clone https://github.com/nobrocoding/CompassX.git
cd CompassX
./gradlew assembleDebug
```

> **Note:** `app/build.gradle.kts` expects a `debug.keystore` in the project root for debug builds.

The generated APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

### Project layout

| Path | What it is |
|---|---|
| `app/src/main/java/com/example/MainActivity.kt` | Root Compose app, splash screen, permissions & lifecycle hooks |
| `app/src/main/java/com/example/data/` | `InstrumentModels`, `InstrumentPreferences` (DataStore) |
| `app/src/main/java/com/example/sensors/` | `InstrumentSensorManager`, `HapticEngine` |
| `app/src/main/java/com/example/viewmodel/` | `InstrumentViewModel` |
| `app/src/main/java/com/example/ui/screens/` | `CompassScreen`, `LevelScreen` |
| `app/src/main/java/com/example/ui/sheets/` | `ThemeStudioSheet`, `HapticsSheet`, `ExpressiveBottomSheet` |
| `app/src/main/java/com/example/ui/components/` | `CompassDial`, `InstrumentComponents`, `GlowDraw` |
| `app/src/main/java/com/example/ui/theme/` | `Color`, `Theme`, `Type` (3 surface modes, 6 palettes, Dynamic Color, High Contrast) |

> **Note:** Active navigation focuses on the two core instruments (**Compass** and **Level**). Legacy map/track files remain in the repository from an earlier refactor but are not wired into the active UI.

## Contributing and support

Issues, ideas, and pull requests are welcome.

- [Report a bug](https://github.com/nobrocoding/CompassX/issues/new/choose)
- [Request a feature](https://github.com/nobrocoding/CompassX/issues/new/choose)
- [Browse all issues](https://github.com/nobrocoding/CompassX/issues)

If CompassX is useful to you, starring the repository helps others discover it.

## License

CompassX is dual-licensed under either of the following, at your option:

- **MIT License** — see [LICENSE-MIT](LICENSE-MIT)
- **Apache License, Version 2.0** — see [LICENSE-APACHE](LICENSE-APACHE)

## FAQ

<details>
<summary><strong>Does CompassX require location permission?</strong></summary>

No. Location is optional and only used to calculate **True North** declination, live **Coordinates**, and **Elevation**. Without it, CompassX falls back cleanly to **Magnetic North**.
</details>

<details>
<summary><strong>How do I customize the theme?</strong></summary>

Tap the **Settings (gear)** icon in the top bar to open **Theme Studio**, where you can choose between **System / Light / Dark**, pick any of the **6 instrument palettes**, toggle **System Dynamic Color** (Android 12+), or enable **High Contrast**.
</details>

<details>
<summary><strong>What Android version do I need?</strong></summary>

Android 7.0 (API 24) or newer.
</details>

---

Built with ❤️ in India.
