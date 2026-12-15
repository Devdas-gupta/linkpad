<p align="center">
  <img src="assets/banner.png" alt="Linkpad, wireless Bluetooth keyboard, mouse, Steam Deck and media remote for Android" />
</p>

<h1 align="center">Linkpad</h1>

<p align="center">
  <em>Turn your Android phone into a wireless trackpad, keyboard, Steam Deck remote, and media controller for any Bluetooth host. No companion app on the target device.</em>
</p>

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.btremote.app"><img alt="Get it on Google Play" src="https://img.shields.io/badge/Google_Play-Download-3DDC84?logo=google-play&logoColor=white" /></a>
  <a href="https://www.android.com/"><img alt="Platform" src="https://img.shields.io/badge/platform-Android-3DDC84?logo=android&logoColor=white" /></a>
  <a href="https://developer.android.com/"><img alt="Min SDK" src="https://img.shields.io/badge/minSdk-28-1976D2" /></a>
  <a href="https://developer.android.com/"><img alt="Target SDK" src="https://img.shields.io/badge/targetSdk-35-1976D2" /></a>
  <a href="https://kotlinlang.org/"><img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white" /></a>
  <a href="https://github.com/Devdas-gupta/linkpad/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/Devdas-gupta/linkpad?color=00E5C3&label=release" /></a>
  <a href="#license"><img alt="License" src="https://img.shields.io/badge/license-MIT-lightgrey" /></a>
</p>

---

## Download

<p align="center">
  <a href="https://play.google.com/store/apps/details?id=com.btremote.app">
    <img src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" alt="Get it on Google Play" height="80"/>
  </a>
</p>

Or grab the latest APK directly from [GitHub Releases](https://github.com/Devdas-gupta/linkpad/releases/latest).

---

## Overview

**Linkpad** is a Bluetooth HID controller built natively for Android. It pairs with hosts that support Classic Bluetooth (macOS, Windows, Linux, SteamOS / Steam Deck, iPadOS, Android TV, and most smart TVs) and registers as a standard combo keyboard and mouse. No driver, helper app, or extra software is needed on the target device.

Use it as a couch remote for a docked Steam Deck or TV, a Mac trackpad with multi-finger gestures when your laptop is plugged into a monitor, or a spare keyboard when you need one fast.

---

## Features

- **Touchpad with Mac 3-finger & 4-finger gestures**: 1-finger move with optional pointer acceleration, tap-to-drag, 2-finger scroll (vertical and horizontal AC Pan with Natural Scrolling), 2-finger pinch-to-zoom, 3-finger swipes (Mission Control, App Exposé, Spaces, or optional 3-finger drag), and 4-finger gestures (Spotlight, Launchpad, Show Desktop, App Switcher, Browser Back/Forward, Screenshot). Includes an in-pad gesture HUD, touch indicators, a gesture cheat sheet, and an edge scroll strip.
- **Steam Deck support**: Dedicated Steam Deck remote mode with STEAM menu (`Ctrl+1`), Quick Access (`Ctrl+2`), Steam Overlay, Screenshot (`F12`), `L1`/`R1`, `A`/`B`/`X`/`Y`, switchable D-Pad / WASD ring, and Desktop Mode helpers (KRunner, Overview, Show Desktop, terminal Copy/Paste).
- **Software & hardware keyboard**: Live typing relay, optional shortcut strips for Steam Deck, Windows, and macOS, custom shortcuts editor, F-keys, Edit cluster, Arrow keys, and raw hardware Direct Input forwarding.
- **Air mouse**: Gyroscope cursor with drift-free Game Mode (sensor fusion) and a low-pass filter fallback. Runs globally across all tabs with dead-zone filtering, non-linear curve, axis invert, and configurable click buttons.
- **Media remote**: Brightness, volume, mute, prev/next track, play/pause, and press-and-hold FF/RW for continuous seeking.
- **TV Remote**: D-Pad ring with hold-to-repeat, Back/Home/Menu, volume and channel controls, color keys (F1 to F4), Power/Input buttons, and a numeric keypad.
- **Multi-host profiles**: Save Mac, PC, Steam Deck, iPad, or TV profiles, each with its own target OS layout and last device. Switch profiles in one tap right from the top bar.
- **Quick Settings Tile & Switcher**: Reconnect from the Android notification shade or switch, disconnect, and forget hosts from the connection bar dropdown.
- **Adaptive Dark & Light UI**: SoulExtender Synth dark theme and Porcelain Studio light theme with frosted surfaces, per-tab accents, and Connection Diagnostics in Settings.

---

## Screens

| Touchpad | Keyboard | Air Mouse |
| :-: | :-: | :-: |
| Multi-touch pad, 3F/4F HUD, gesture guide & scroll strip | Live typing relay, custom & OS shortcut chips | Gyro cursor visualizer & click row |

| Media | TV / Steam Deck | Connect | Settings |
| :-: | :-: | :-: | :-: |
| Brightness, volume & transport | Dual-mode TV Remote & Steam Deck controller | Scan, device types & paired history | Controls, Mouse/Gestures, Keyboard, Profiles, Display, Diagnostics |

---

## Build

### Android Studio (recommended)

1. **File -> Open** and select the project root.
2. When prompted "Gradle Wrapper not found", choose **OK / Use Gradle from gradle-wrapper.properties**.
3. Wait for Gradle sync to finish, then hit **Run**.

### Terminal

Make sure you have JDK 17 or 21 installed, then build the debug APK using:

```sh
./gradlew assembleDebug
```

### Variants

| Command | Output |
| --- | --- |
| `./gradlew assembleDebug` | `app-debug.apk` (`com.btremote.app.debug` suffix) |
| `./gradlew assembleRelease` | R8-shrunk signed release APK |
| `./gradlew bundleRelease` | AAB for Play Store |
| `./gradlew lint` | Lint report |
| `./gradlew test` | Unit tests |

---

## Pair with a host

1. Open Linkpad, go to the **Connect** tab, and tap **Scan**.
2. Pick your Mac, PC, Steam Deck, iPad, or TV from the list (paired devices appear first).
3. Accept the pairing prompt on the host (Linkpad shows up as **Linkpad**).
4. Switch to Touchpad, Keys, Air, Media, or TV/Deck to control the host immediately.

After pairing once, your active profile remembers the host. Tap **QUICK** on the connection bar next time to reconnect without scanning.

### Tested hosts

- macOS 12+ (including 3-finger and 4-finger trackpad gestures)
- Windows 10 / 11
- Linux (BlueZ 5.50+)
- iPadOS / iOS 14+
- Android TV / Google TV
- Most smart TVs (LG, Samsung) accept it as a Bluetooth keyboard

### Experimental / untested on hardware

- **SteamOS / Steam Deck (Gaming Mode & Desktop Mode)**: Supported via standard SteamOS and KDE Plasma HID shortcuts, not yet tested on physical Steam Deck hardware. If you test Linkpad on a Steam Deck or have any suggestions, please [open an issue](https://github.com/Devdas-gupta/linkpad/issues) or fork and open a pull request so we can refine and upgrade it.

> **Not supported:** Android phones as the *host*. Stock and skinned Android (MIUI / One UI / ColorOS) filters out HID-Combo from another phone. Not fixable app-side.

---

## Tech stack

- **Kotlin** + **Jetpack Compose** (no XML layouts)
- **Hilt** dependency injection
- **DataStore Preferences** (app prefs, paired devices, host profiles)
- **BluetoothHidDevice** API for HID reports
- **MVVM** with one ViewModel per screen
- **Foreground Service** owning the HID profile proxy and connection lifecycle
- Min SDK 28, Target SDK 35

---

## Architecture

```
app/
├── bluetooth/         HID descriptor, report sender, direct input mapper, service, scan manager, QS tile
├── data/              Preferences, paired-device cache, host profiles
├── sensor/            Gyroscope and game rotation vector reader for air mouse
└── ui/
    ├── components/    Connection bar, glass card, mouse buttons, shared press helpers
    ├── navigation/    Compose nav graph
    ├── screens/       Touchpad / Keyboard / AirMouse / Media / TV & Deck / Connect / Settings / Onboarding
    └── theme/         Adaptive Dark & Light Material3 theme tokens & typography
```

The HID descriptor is a combo layout (Boot Keyboard + 5-button mouse with AC Pan + Consumer control). Mouse polling runs at ~125 Hz to match commercial HID devices, and keyboard input uses 6-key rollover with mutex-guarded slot allocation.

---

## Privacy

Linkpad never connects to the internet. All Bluetooth traffic stays local. Only the following data is stored on your phone:

- A list of recently paired devices (name and MAC address).
- Your settings (speeds, gesture options, toggles, theme).
- Host profiles and custom shortcuts you create.

Nothing leaves your phone.

---

## Contributing

Issues, feature suggestions, forks, and pull requests are welcome. If you hit any quirk on Steam Deck, macOS gestures, or another host, open a [GitHub Issue](https://github.com/Devdas-gupta/linkpad/issues) or send a PR and we will upgrade it. Before submitting code:

1. Run `./gradlew lint` and `./gradlew test`.
2. Keep diffs focused (one feature or fix per PR).
3. If you touch the HID descriptor, **re-pair every test host** before retesting because hosts cache the descriptor at bond time.

---

## License

MIT (see [LICENSE](LICENSE))

---

## Author

**Devdas Kumar** · [@Devdas-gupta](https://github.com/Devdas-gupta)

If Linkpad saved you a Bluetooth dongle, a star on the repo is appreciated.
