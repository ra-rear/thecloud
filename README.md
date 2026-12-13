<div align="center">

<img src="android/src/main/res/drawable/ic_thecloud_fg.xml" width="120" alt="The Cloud icon">

# The Cloud

Dual-workspace Android cloud backup & media suite combining **TeleDrive** (encrypted private Telegram channel storage) and **G-photos** (Lumen Google Photos uploader) with Liquid Glass UI, smooth spring physics, and Live Alert progress.

[![Android](https://img.shields.io/badge/Android-10%E2%80%9317%20(API%2026%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#requirements)
[![Version](https://img.shields.io/badge/Release-thecloud%20v2.4.0-1F883D?style=for-the-badge&logo=github&logoColor=white)](../../releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

</div>

---

## Contents

- [About](#about) Â· [What's New in thecloud v2.3.0](#whats-new-in-thecloud-v230) Â· [Features](#features) Â· [Credits & Acknowledgments](#credits--acknowledgments)
- [Install](#android) Â· [Requirements](#requirements) Â· [Getting started](#getting-started)
- [Architecture](#architecture) Â· [Security model](#security-model) Â· [Testing](#testing) Â· [Contributing](#contributing) Â· [License](#license)

---

## About

**The Cloud** (`com.thecloud`) unifies **TeleDrive** (Telegram private-channel storage) and **G-photos** (Lumen Google Photos backup) inside one lightweight, smooth Android application. Both workspaces operate completely independently in parallelâ€”so active uploads in TeleDrive and G-photos run concurrently without interfering with one another.

## What's New in thecloud v2.4.0

- **Refractive Liquid Glass Overhaul:** Rounded-rect SDF perimeter lens (`circleMap` refraction + depth bulge + 7-band chromatic dispersion), 45-degree additive specular rim highlight, `1.5x` color saturation, `#66000000` / `#D9F2F2F4` frosted tints, and subtle 4% luminance grain.
- **Universal Blurred Modals, Popups & Cards (TeleDrive + G-photos):** `SheetGlass`-backed `PixelCopy` backdrop + `FLAG_BLUR_BEHIND` applied across G-photos and TeleDrive dialogs, bottom sheets (`Add Account`, `Add Folder`, `Rename`, `Album Picker`, `Diagnostics`, `Sign-In`, `Speed/Track Picker`, `File Info`), and 3-dot/account dropdown popup cards.
- **Modern About Section & GitHub Release Updater:** Dedicated About & Updates view inside both TeleDrive Settings and G-photos Settings with clickable GitHub repository (`ra-rear/thecloud`), live GitHub Releases update checker & direct APK download button, build details, and **TeleDrive** & **Lumen** credits.
- **Media Viewer & Player Rubber Touch Physics:** Interactive spring-press & stretch physics (`colorOsSpringPress`) and pull-to-inspect feedback across Gallery preview controls, filmstrip thumbnails, Share/Favorite/Rename/Trash/Info dock, and video/audio player buttons.
- **Android 10–17 Support & Size Optimization:** Enabled GPU `RenderEffect` glass on Android 12 (`API 31–32`), CPU box-blurred `SheetGlass` + downsampled frost on Android 10–11 (`API 26–30`), and tighter R8 + packaging exclusions.

## What's New in thecloud v2.3.0

- **Unified Dual Workspaces (`TeleDrive` + `G-photos`):** Quick icon-only workspace switcher at the top (with customizable width/height sliders and scroll auto-hide), plus left/right top-corner Auto-Backup sync toggles with always-visible blue active indicators.
- **Liquid Glass & Motion UI:** Clean default see-through Liquid Glass across bars, menus, and pills with `0%â€“100%` Blur and Transparency intensity sliders, Pure Black AMOLED theme, universal accent / Material You dynamic wallpaper color picker, ColorOS-style stretch & rubber overscroll physics, and universal `LiquidGlassSlider` / `LiquidGlassProgressBar` across screens and Live Alerts.
- **Swipe-Gliding Bottom Navigation Lens:** Horizontal drag along the floating bottom navigation pill glides a translucent magnified lens smoothly across tabs in both TeleDrive and G-photos.
- **Redesigned Photo & Media Preview:** Auto-hides the top workspace/sync bar in fullscreen viewer, shows stacked Date & Time in the top bar, adds a bottom thumbnail filmstrip scroller for quick jumping, features a 3-piece Liquid Glass action dock (`Share`, `Favorite`, `Edit/Rename`, `Trash`, `Info`), and supports swipe-up gesture to inspect file info.
- **Live Alert Capsule & Dual Sharesheet:** Unified Live Alert upload status capsule with pause/cancel controls and separate Android Sharesheet targets for sharing directly to **TeleDrive** or **G-photos**.
- **Size & Stability Optimizations:** English-only resources, R8 shrinking (`arm64-v8a`), fixed G-photos backup-completion crash & stuck notification island, preset built-in launcher icon styles, and stripped unused easter-egg/mock/update-check code.

## Features

- **Automatic backup**: chosen folders upload on their own, with schedules and exclusion patterns, plus Wi-Fi and charging rules on Android
- **No file size limit**: a 20 GB video is one file in the app, whatever Telegram caps a message at
- **Encryption**: optional AES-256-GCM for file bodies, names, captions and the folder tree
- **File management**: folders, favorites, hidden and archived items, trash and bulk actions
- **Streaming**: video and audio play straight from Telegram with seeking, encrypted files included
- **Previews**: images, text and ZIP contents open inline, and PDFs too on Android
- **Multiple drives**: separate channels for personal, work or photos on one account
- **Sharing**: files arrive from the Android share sheet, and identical bytes are never uploaded twice
- **Transfers**: parallel queue with pause and resume that survives reboots
- **Recovery**: reinstall, sign in, enter your passphrase, and the whole drive is back
- **Device security**: biometric app lock, screenshot blocking and an encrypted local cache

## Screenshots

<div align="center">
<img src=".github/screenshots/1.png" width="24%" alt="Home"> <img src=".github/screenshots/2.png" width="24%" alt="Files"> <img src=".github/screenshots/3.png" width="24%" alt="Gallery"> <img src=".github/screenshots/4.png" width="24%" alt="Settings">
</div>

## Install

### Windows

Download `TeleDrive-<version>.msi` from the [releases page](../../releases) and
run it. It installs per user with no admin prompt, adds Start menu and desktop
shortcuts, and uninstalls from Windows Settings. Your session and settings live
in `%APPDATA%\TeleDrive` and survive reinstalls.

### Linux (x86_64)

Download from the [releases page](../../releases). Everything is included, so
there is nothing else to install.

**AppImage** (most distros from 2022 or later)

1. Download `TeleDrive-<version>-x86_64.AppImage`.
2. Make it executable: right-click â†’ **Properties** â†’ **Allow executing file as
   program**, or `chmod +x TeleDrive-<version>-x86_64.AppImage`.
3. Double-click it.

**.deb** (Ubuntu 24.04, Debian 13 or newer)

```bash
sudo apt install ./teledrive_<version>_amd64.deb
```

Then open TeleDrive from the applications menu.

Your session and settings live in `~/.local/share/TeleDrive`.

### macOS (Apple Silicon)

Download `TeleDrive-<version>.dmg` from the [releases page](../../releases), open
it and drag TeleDrive to Applications. The build is Apple Silicon only, because
the Telegram native library TeleDrive uses has no Intel Mac build.

The app is not signed with an Apple Developer ID, so Gatekeeper blocks it on
first launch. Clear the quarantine flag once and it opens normally from then on:

```bash
xattr -dr com.apple.quarantine /Applications/TeleDrive.app
```

Your session and settings live in `~/Library/Application Support/TeleDrive`.

Media preview works out of the box. Like the Windows build, the app ships its
own copy of libVLC, so there is nothing else to install. If it ever fails to
load, a VLC in `/Applications` is used instead, and failing that the app still
opens, browses, uploads and downloads, with preview falling back to opening the
file in your default application.

### Android

Grab an APK from the [releases page](../../releases). Builds are split per CPU
architecture, so pick the one that matches your device:

| APK | Use it when |
| --- | --- |
| `thecloud v2.3.0.apk` (`arm64-v8a`) | Modern 64-bit ARM Android phones (recommended) |
| `TeleDrive-<version>-armeabi-v7a-release.apk` | Older 32-bit ARM devices (when building all ABIs) |

The universal one carries every architecture at once, so prefer a specific build
unless you need the fallback. Most of that size is TDLib, the official Telegram
library the app is built on.

## Requirements

- Android 8.0 (API 26) or newer, 64-bit Windows 10+, Linux x86_64, or macOS on
  Apple Silicon
- A Telegram account
- Your own Telegram API credentials, free from
  [my.telegram.org](https://my.telegram.org) under *API development tools*

To get credentials: sign in at [my.telegram.org](https://my.telegram.org), open
*API development tools*, and fill in an app name and short name. Anything
sensible works, and the platform and description do not matter. The page then
shows an **api_id** and an **api_hash**, which is what TeleDrive asks for on
first launch.

You enter the API ID and hash at runtime and they are stored encrypted on
device. They are never bundled into the app, written to logs, or sent anywhere
except Telegram. Because they are yours rather than shared, your usage is never
pooled with anyone else's, and a rate limit on someone else cannot affect you.

## Getting started

```bash
./gradlew :android:assembleRelease -Pabi=arm64-v8a
```

Then in the app:

1. Enter your API ID and hash.
2. Sign in, either by phone number and login code, or by choosing **Sign in by
   QR code**. If Telegram is installed on the same device, the QR step offers a
   **Confirm in Telegram** button instead, so nothing needs scanning.
3. Choose the folders to back up.
4. Optionally enable **Encrypt uploads** and set a recovery passphrase.

TDLib native libraries come prebuilt on every platform: the
[`tdlibx/td`](https://github.com/tdlibx/td) AAR via JitPack on Android and
[tdlight](https://github.com/tdlight-team/tdlight-java) on desktop (Windows,
Linux and Apple Silicon macOS), so no native toolchain is needed. The build
picks the native matching the host, so a package never carries an unused set.

### Packaging the desktop app

jpackage does the packaging, and the Android Studio runtime does not ship it.
Point the build at a full JDK with a `desktopJavaHome` property in your global
`~/.gradle/gradle.properties`, then:

```bash
./gradlew :desktop:packageMsi           # Windows installer
./gradlew :desktop:packageDebUser       # Linux .deb with system dependencies
./gradlew :desktop:packageAppImage      # Linux AppImage for any distro
./gradlew :desktop:packageDmg           # macOS disk image
./gradlew :desktop:createDistributable  # portable app folder
```

`packageDebUser` produces `desktop/build/deb/teledrive_<version>_amd64.deb`. It
embeds a JVM runtime via jlink and declares its Debian dependencies, so end
users only need `sudo apt install ./teledrive_<version>_amd64.deb`. libVLC is
not bundled on Linux, it is pulled in as a package dependency instead.

`packageAppImage` produces
`desktop/build/appimage/TeleDrive-<version>-x86_64.AppImage` from the same app
folder and bundles the libVLC installed on the build machine along with the
libraries its plugins need. It runs
[`desktop/packaging/linux/build-appimage.sh`](desktop/packaging/linux/build-appimage.sh),
which needs `patchelf`, `desktop-file-utils`, the `libvlc5`, `libvlccore9`,
`vlc-plugin-base` and `vlc-plugin-video-output` packages,
[linuxdeploy](https://github.com/linuxdeploy/linuxdeploy) and
[appimagetool](https://github.com/AppImage/appimagetool). Put the last two on
the `PATH`, or pass `-Plinuxdeploy=/path/to/linuxdeploy` and
`-Pappimagetool=/path/to/appimagetool`. Build on the oldest distro you want to
support, since the bundled libraries set the minimum glibc; release builds use
Ubuntu 22.04.

## Bringing existing files in

Already have files sitting in a channel, a group, or Saved Messages? Forward
them into the drive TeleDrive created and they appear in the app after the next
sync. Forwarding happens on Telegram's servers, so nothing is downloaded or
uploaded again, and files of any size come across in seconds.

Select the messages in the Telegram app, forward them to your TeleDrive
channel, then pull to refresh in TeleDrive.

What to expect for forwarded files:

- Only messages sent **as documents** are picked up. A photo or video sent the
  normal way was compressed by Telegram into a media message, and those are
  skipped. Forward the original file version instead.
- **Captions are replaced.** TeleDrive stores each file's name, folder and
  flags in the caption, so the first rename, move or trash overwrites whatever
  text the message carried.
- **No checksum is recorded**, since the file is never read locally. Duplicate
  detection cannot match forwarded files, so uploading the same file later
  creates a second copy.
- Files land at the drive root and stay unencrypted, because they were already
  stored that way. Move them into folders in the app afterwards.

## Architecture

Kotlin Multiplatform with Clean Architecture and MVVM. The dependency rule is
`presentation -> domain <- data`, with `core` shared by both sides. No TDLib
type leaves `core/telegram`. Almost everything lives in common code; each
platform contributes only what the other cannot share, like workers, the
Keystore, DPAPI or the desktop file-key store, and the app shells.

```text
shared/               # KMP: storage engine, crypto, sync, transfers
â”œâ”€â”€ commonMain/           # core, data, domain
â”œâ”€â”€ jvmCommonMain/        # JVM pieces both apps use
â”œâ”€â”€ androidMain/          # Android logging, MIME types and APK icons
â””â”€â”€ desktopMain/          # tdlight client
ui/                   # KMP: every screen, theme and string resource
â”œâ”€â”€ commonMain/           # compose resources
â””â”€â”€ jvmCommonMain/        # the entire presentation layer
android/              # Android shell: Keystore, MediaStore, workers, media3 player
desktop/              # Desktop shell: window, tray, ciphers, schedulers, packaging
```

Stack: Kotlin Multiplatform, Coroutines, Compose Multiplatform, Material 3
Expressive, Koin, Room KMP, DataStore, WorkManager, Paging 3, Media3, Coil,
TDLib and tdlight.

## Security model

| Layer | What is protected |
| --- | --- |
| On device | Room and TDLib databases sealed with a random, platform-wrapped key (Android Keystore, Windows DPAPI, or a local file key on Linux and macOS). Thumbnails and caches AES-GCM encrypted by default. |
| In Telegram | With encryption on, the channel holds only sealed bytes, random file names, encrypted captions and an encrypted folder tree. |
| Key custody | Content keys are random, wrapped by the platform master key, and never leave the device unwrapped. |
| Recovery | The content key is backed up to your channel, sealed with your passphrase (PBKDF2, 310k iterations). Restoring it on a new device unlocks everything. |

Someone who reads the channel without your key learns only the file count,
sizes and timestamps. The passphrase has no reset path, which is the point, so
set a hint when you create it and keep the passphrase out of the hint.

## Good to know

- A file past Telegram's per-file cap is stored as several messages, so opening
  it in the Telegram app shows the parts rather than the whole file. Only
  TeleDrive puts it back together.
- Streaming authenticates the frames it plays, not the whole file. Downloading
  verifies everything, so use it when integrity matters more than starting fast.
- Telegram cannot rename a document inside a sent message, so a rename updates
  the caption manifest, which is what a rebuild reads.
- TDLib cannot resume a single upload, so pausing one that fits in one message
  restarts it. A split upload resumes at the last completed part, and downloads
  always resume.

## Testing

```bash
./gradlew :shared:desktopTest :ui:desktopTest  # Crypto, key backup, sync, backup
                                               # decisions, naming, view models
./gradlew testDebugUnitTest                    # Android query building and DI graph
./gradlew connectedDebugAndroidTest            # Room DAO behaviour on a device
./gradlew :desktop:test                        # Desktop DI graph and platform seams
```

## Contributing

Issues and pull requests are welcome. Keep the dependency rule intact, match the
surrounding code style, and add tests for changes in the domain or crypto
packages of `shared/`.

## License & Credits

### Credits & Acknowledgments

**The Cloud** is built openly on top of outstanding open-source work from the community:

- **[TeleDrive](https://github.com/Mahmud0808/TeleDrive)** by **Mahmud0808** â€” Core Telegram private-channel storage architecture, TDLib client & multi-part transfer engine, AES-256-GCM encryption, local Room index, streaming media player, gallery, and KMP UI foundation (`Apache License 2.0`).
- **[Lumen (`lumen-android`)](https://github.com/Reiux/lumen-android)** by **Reiux** â€” Integrated into the **G-photos** workspace for Google Photos backup, Material 3 Expressive components, and Live Alert upload progress support.
- **[TDLib](https://github.com/tdlib/td)** / **[tdlibx/td](https://github.com/tdlibx/td)** (`BSL-1.0` / `Apache-2.0`) and **[tdlight-java](https://github.com/tdlight-team/tdlight-java)** â€” Underlying Telegram MTProto libraries.

### License

[Apache License 2.0](LICENSE).

TDLib is BSL-1.0. The prebuilt Android wrapper (`tdlibx/td`) is Apache-2.0.

---

<div align="center">
<sub>The Cloud is an independent open-source project built upon TeleDrive and Lumen, not affiliated with or endorsed by Telegram or Google.</sub>
</div>
