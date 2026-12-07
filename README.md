# M6 Launcher (dilah)

An open-source, dark, Tesla-style home-screen launcher for the **BYD M6 (DiLink head unit), Singapore edition**.

- Near-black background, big thin clock, calm and minimal.
- "Liquid Glass" cards and dock: frosted, fairly opaque dark glass so it stays readable in sun and at night.
- A customisable widget grid: you choose which widgets go where, and how big they are.
- A glass dock with your pinned apps, plus a searchable "All apps" screen.
- Dark only. No white theme anywhere.

**Status: v1.** The layout system is complete, but widgets show placeholder data (`--`). Real car data, LTA data and the map arrive in v2.

> This is an independent hobby project. It is not made or supported by BYD, Tesla, Apple, Google or LTA.
> Only install, test or change it while **parked**.

---

## Contents

1. [What's in v1](#whats-in-v1)
2. [Build it on Windows](#build-it-on-windows)
3. [Make a signed release APK](#make-a-signed-release-apk)
4. [Connect to the head unit with ADB](#connect-to-the-head-unit-with-adb)
5. [Install and try it](#install-and-try-it)
6. [Rollback plan (read before installing)](#rollback-plan-read-before-installing)
7. [First test on the car: checklist](#first-test-on-the-car-checklist)
8. [Logs and crash reports](#logs-and-crash-reports)
9. [What to customise first](#what-to-customise-first)
10. [Project structure](#project-structure)
11. [Roadmap](#roadmap)
12. [Licence](#licence)

---

## What's in v1

| Area | What it does |
|---|---|
| Home | Big clock and date (follows the system 12/24-hour setting), widget grid, glass dock. |
| Widget grid | 6 × 3 by default (4–8 columns, 2–4 rows in Settings). Cell size is worked out from the real screen size, so it adapts to any resolution and density. |
| Edit mode | Long-press the home screen or tap the pencil. Drag to move (snaps to the grid; drop on another widget to swap them), tap the size button (e.g. `2×2`) to cycle sizes, ✕ to remove, **Add widget** for the catalog, **Reset layout** (tap twice), **Done**. Saved automatically. |
| Widgets (placeholder data) | Car, Battery & range, Weather, ERP, Carparks, EV charger, Map, Media, Sentry, Quick launch. |
| Dock | Up to 7 apps plus **All apps**. Defaults to whichever of Google Maps, Waze, Spotify, YouTube, YouTube Music, Phone and Settings are installed. |
| All apps | Full-screen glass list, alphabetical, with search. Tap to open; **long-press to pin or unpin** an app in the dock. |
| Settings | Accent colour (7 choices, red by default), glass quality (Full / Lite / Off), grid size, reset layout, dock order and removal, hide or show the system bars, "Choose home app", and an About section with your Android version, screen size and active glass mode. |
| Safety | Back never exits the launcher. Pressing Home closes any open panel. Editing is meant for when you're parked: v1 can't read the car's speed yet, so it can't block editing while you drive. |

**Glass on your head unit.** Real blur needs Android 12+. On Android 10 or 11, "Lite" (the default) draws tinted glass with no blur, which is fast. "Full" tries a slower blur (RenderScript). "Off" draws solid dark cards. **Settings → About → Glass** shows which mode is active.

---

## Build it on Windows

You only do this once.

1. **Install Android Studio** from <https://developer.android.com/studio> (the current stable version). Accept the defaults. On first launch it downloads the Android SDK; let it finish.
2. **Get the code.** In Android Studio's welcome screen choose **Clone Repository** (or, if a project is already open, **File → New → Project from Version Control**).
   - URL: `https://github.com/makkaupeylaki/dilah.git`
   - Directory: anywhere you like, e.g. `C:\Users\<you>\AndroidStudioProjects\dilah`
   - Sign in to GitHub if it asks.
3. **Switch to the v1 branch** (until it's merged): bottom-right of the window, click the branch name → `origin/claude/new-session-e3u5zc` → **Checkout**.
4. **Wait for "Gradle sync"** to finish (progress bar at the bottom; the first time takes several minutes because it downloads Gradle and the libraries).
   - If it says an **SDK platform is missing** (Android API 37.2), click the blue **Install missing SDK package** link in the error, accept, then **File → Sync Project with Gradle Files**.
   - If it asks to upgrade the Android Gradle Plugin, choose **Don't remind me / Cancel** for now.
5. **Build a debug APK**: **Build → Generate App Bundles or APKs → Generate APKs** (older versions call it *Build Bundle(s) / APK(s) → Build APK(s)*).
   Or use the **Terminal** tab at the bottom of Android Studio:
   ```powershell
   .\gradlew.bat assembleDebug
   ```
   The APK is at `app\build\outputs\apk\debug\app-debug.apk`.

**Preview the screens without a car:** open `app/src/main/java/com/luqman/m6launcher/ui/previews/HomePreviews.kt` and click **Split** (top right of the editor). It shows the home screen at 1280×720, 1920×720, 1920×1080, 1024×600, plus edit mode.

---

## Make a signed release APK

Debug APKs are fine for testing. A release APK is smaller and faster. Pick **one** way to sign it and keep using it: Android refuses to update an app signed with a different key.

### Option A: the wizard (easiest)

1. **Build → Generate Signed App Bundle or APK… → APK → Next**.
2. **Create new…** keystore:
   - Path: somewhere **outside** the project folder, e.g. `C:\Users\<you>\keystores\m6launcher.jks`.
   - Choose a password, an alias (e.g. `m6launcher`), and a key password. Fill in at least your name.
   - **Back up the `.jks` file and both passwords** (e.g. to a USB stick and your password manager). If you lose them, you can never update the installed app; you'd have to uninstall it and lose your layout.
   - **Never commit the keystore.** `.gitignore` already blocks `*.jks`.
3. Choose **release** → **Create**.
4. The APK is at `app\release\app-release.apk`.

### Option B: Gradle reads the key from `local.properties`

`local.properties` is in the project root, is created by Android Studio, and is **never committed** (it's in `.gitignore`). Add these lines and use **forward slashes** in the path:

```properties
RELEASE_STORE_FILE=C:/Users/<you>/keystores/m6launcher.jks
RELEASE_STORE_PASSWORD=your-store-password
RELEASE_KEY_ALIAS=m6launcher
RELEASE_KEY_PASSWORD=your-key-password
```

Then build:

```powershell
.\gradlew.bat assembleRelease
```

The APK is at `app\build\outputs\apk\release\app-release.apk`. Without these lines, Gradle builds `app-release-unsigned.apk`, which **won't install**.

---

## Connect to the head unit with ADB

1. **Get `adb`.** Android Studio already installed it at:
   `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`
   The easiest way to use it is the **Terminal** tab inside Android Studio. If `adb` isn't found there, run it with its full path:
   ```powershell
   & "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" devices
   ```
   (Optional: add that folder to your Windows PATH, or install it with `winget install Google.PlatformTools`.)
2. **Same network.** The PC and the head unit must be on the same Wi-Fi, e.g. your phone's hotspot with both connected to it.
3. **Connect.** You've already used ADB on the car, so use the same method as before. For wireless ADB this is usually:
   ```powershell
   adb connect <head-unit-ip>:<port>
   adb devices
   ```
   The IP is in the head unit's Wi-Fi settings (tap the connected network). The port is often `5555`, but **I can't confirm DiLink's default**: use whatever worked for you before. If a prompt appears on the car screen asking to allow USB/wireless debugging from this computer, tap **Allow** (tick "Always allow" if offered). `adb devices` should list the unit as `device` (not `unauthorized` or `offline`).

---

## Install and try it

```powershell
# 1. BEFORE installing for the first time: write down the stock launcher (see Rollback plan)
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME

# 2. Install (or update). -r keeps your layout and settings.
adb install -r app\build\outputs\apk\debug\app-debug.apk

# 3. Open it WITHOUT making it the default home screen
adb shell am start -n com.luqman.m6launcher/.MainActivity
```

If you get **`INSTALL_FAILED_UPDATE_INCOMPATIBLE`** or a **signature mismatch**, the installed copy was signed with a different key (e.g. a debug build over a release build). Uninstall it, then install again. This resets your layout and dock.

```powershell
adb uninstall com.luqman.m6launcher
adb install app\build\outputs\apk\debug\app-debug.apk
```

### Make it the default home screen (only after it's been stable for a while)

Safest first:

a. Press the head unit's **Home** button. If Android asks which app to use, pick **M6 Launcher**, then **Always**.
b. If DiLink never shows that chooser, try:
   ```powershell
   adb shell cmd package set-home-activity com.luqman.m6launcher/.MainActivity
   ```
   **Honest caveat:** this command exists on Android 10+, but BYD may block or override it. If the stock launcher still opens on Home, DiLink is enforcing its own launcher and you can still open M6 Launcher from the app list.

---

## Rollback plan (read before installing)

Do this **before** the first install, while the car is parked:

1. Find the stock BYD launcher and **save the result somewhere you can read without the car screen** (your phone's notes app):
   ```powershell
   adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
   ```
   The last line is the component, something like `com.byd.xxx/.SomeActivity` (yours will differ).
2. Copy this command into the same note, with your component filled in:
   ```powershell
   adb shell cmd package set-home-activity <the-component-from-step-1>
   ```

If M6 Launcher misbehaves or the screen goes blank, use whichever of these works first:

- **On the screen:** M6 Launcher → Settings → **Choose home app**, or Android Settings → Apps → Default apps → Home app, and pick the BYD launcher. (Menu names on DiLink may differ.)
- **From the PC:** run the `set-home-activity` command from your note.
- **From the PC, last resort:** remove M6 Launcher completely. Android then falls back to the stock launcher.
  ```powershell
  adb uninstall com.luqman.m6launcher
  ```

---

## First test on the car: checklist

- [ ] Parked, handbrake on, engine/ready state as you prefer. **Never test or edit while driving.**
- [ ] Phone hotspot on, PC and head unit both connected to it, `adb devices` shows `device`.
- [ ] Rollback note saved on your phone (stock launcher component and both rollback commands).
- [ ] Install the debug APK and open it with `am start` (don't set it as default yet).
- [ ] Clock shows the right time and 12/24-hour format; date is right.
- [ ] All 8 default widgets are visible and nothing is cut off. Is the text readable from the driver's seat?
- [ ] Dock shows your apps; tapping one opens it; Home brings you back.
- [ ] **All apps**: list loads, search works, the keyboard appears, long-press pins/unpins.
- [ ] Edit mode: long-press, drag a widget onto another (they swap), resize, remove, add, Done. Then restart the launcher (`am start` again): is the layout kept?
- [ ] Settings → About: **note the Android version, Screen line and Glass line and send them to me.**
- [ ] Try glass **Full** vs **Lite**: does either feel slow? Which looks better?
- [ ] Press Back many times on the home screen: the launcher must not close.
- [ ] Only after all that works: set it as the default home screen and test Home again.

---

## Logs and crash reports

Logcat shows what the app is doing. In Android Studio, the **Logcat** tab does this with filters (`package:com.luqman.m6launcher`). From PowerShell:

```powershell
# Live log from this launcher (Ctrl+C to stop)
adb logcat -v time -s M6Launcher M6Apps M6Settings M6Icons AndroidRuntime

# After a crash: save the crash log to a file and send it to me
adb logcat -b crash -d > crash.txt
adb logcat -d -v time > full-log.txt
```

At startup the launcher logs one line with the facts I need, for example:
`M6Launcher: Start: Android 10 (API 29), BYD ..., ABI arm64-v8a, screen 1920x1080 px, density 1.5 ...`

---

## What to customise first

1. **Accent colour**: Settings → Appearance (no code needed). To add your own, edit `AccentOption` in `ui/theme/Theme.kt`.
2. **Dock apps**: long-press apps in **All apps**, and reorder or remove them in Settings → Dock.
3. **Default widget layout** (what you get after "Reset layout"): `widgets/WidgetLayout.kt` → `DefaultLayout`.
4. **Glass strength**: Settings → Glass quality. For tint darkness edit `GlassDefaults.TINT_ALPHA` in `ui/glass/Glass.kt` (0.55 to 0.75 recommended), and `blurRadius` in `GlassPath`.
5. **Hide system bars by default**: `LauncherConfig.IMMERSIVE_MODE_DEFAULT` in `LauncherConfig.kt`, or the switch in Settings.

All paths are under `app/src/main/java/com/luqman/m6launcher/`.

---

## Project structure

```
dilah/
├── LICENSE                     GPL-3.0 full text
├── NOTICE                      copyright, third-party libraries, attributions
├── README.md
├── build.gradle.kts            root build file
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml      all library versions in one place
│   └── wrapper/                Gradle wrapper (pins the Gradle version)
├── gradlew, gradlew.bat
└── app/
    ├── build.gradle.kts        app build: SDK levels, signing, dependencies
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml          HOME launcher activity, app-visibility queries
        ├── res/                         window theme (black), app icon, strings
        └── java/com/luqman/m6launcher/
            ├── MainActivity.kt          the home activity, immersive mode, Home-press handling
            ├── LauncherApplication.kt   app-wide objects
            ├── LauncherConfig.kt        tunable constants
            ├── data/                    settings (DataStore), app list, icon cache, default dock
            ├── vehicle/                 VehicleState + data source interface (fake in v1)
            ├── widgets/                 grid maths, widget registry, placeholder widgets, car drawing
            ├── ui/
            │   ├── LauncherRoot.kt      screen switching, Back handling, glass setup
            │   ├── LauncherViewModel.kt state + actions
            │   ├── theme/               colours, accent options, typography
            │   ├── glass/               GlassPanel + glass quality/path detection
            │   ├── components/          clock, buttons, app icons, background
            │   ├── home/                home screen, widget grid + edit mode, dock, widget catalog
            │   ├── apps/                All apps overlay
            │   ├── settings/            Settings screen
            │   └── previews/            Android Studio previews at head-unit sizes
            └── util/                    screen size helper
```

**Libraries used in v1** (one line each):
- **Jetpack Compose + Material 3**: the UI toolkit (dark colour scheme only).
- **Activity / Lifecycle**: hosting Compose, the Back button, the clock pausing in the background.
- **DataStore**: saves settings, dock and widget layout on the device.
- **kotlinx.serialization**: turns the widget layout into JSON for saving.
- **Haze**: the frosted-glass blur (falls back to tint on Android 10/11).
- **Material Icons (core)**: a few standard icons (settings, edit, close…).

MapLibre, Retrofit/Ktor and Coil are not needed until v2, so they're not included yet.

---

## Roadmap

**v2: real data** (starts once v1 works on the car)
- Vehicle data (battery, range, cabin temperature, and speed so editing can be blocked while driving) via the public OverDrive `stubs-bydauto` module, read-only. Only values the car really exposes.
- LTA DataMall: carpark availability, traffic incidents, traffic cameras, ERP. Your API key stays in `local.properties` or the in-app settings, never in git.
- NEA weather from data.gov.sg; nearest EV charger (with an honest fallback if there's no live dataset).
- Embedded dark MapLibre map with toggleable LTA layers, from a proper tile provider (not the public OSM tile servers).
- Media: try hosting app widgets (AppWidgetHost), a YouTube web card that only plays while parked, and big tiles as the guaranteed fallback.
- Sentry card: shows whether OverDrive is installed and opens it.

**v3: polish**
- Layout presets (Drive / Park / Charge), per-widget settings, night dimming, light animations, crash-log screen, error and offline states, performance and memory pass, licence review.

**Someday**
- Deeper Sentry integration with OverDrive, if it exposes a public way to read its status. Sentry itself stays in OverDrive and is not rebuilt here (getting it wrong can drain the 12 V battery).

---

## Licence

GPL-3.0. See [`LICENSE`](LICENSE). Third-party notices and attributions are in [`NOTICE`](NOTICE).
