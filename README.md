<div align="center">

<img src=".github/thecloud_icon.svg" width="112" alt="The Cloud icon">

# The Cloud

Explore your full Google Photos & Teledrive library and back up privately to in one fast, Liquid Glass Android app.

[![Android](https://img.shields.io/badge/Android-10%20to%2017-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#about)
[![Version](https://img.shields.io/badge/Release-thecloud%20v2.8.0-1F883D?style=for-the-badge&logo=github&logoColor=white)](../../releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

</div>

---

## Contents

- [About](#about) · [What's New in thecloud v2.8.0](#whats-new-in-thecloud-v280) · [Build a signed APK](#build-a-signed-apk) · [Screenshots](#screenshots) · [Credits & Acknowledgments](#credits--acknowledgments) · [License](#license)

---

## About

**The Cloud** (`com.thecloud`) supports **Android 10 to 17** and unifies **TeleDrive** (encrypted private Telegram channel storage) and **G-photos** inside one lightweight, smooth app. You can **explore your full Google Photos library right inside The Cloud**—browse timelines, search photos, open albums, favorites, archive & trash, stream videos, and back up to Telegram or Google Photos in parallel.

## What's New in thecloud v2.8.0

- **G-photos Gallery stability:** Removed Highlights, Memories, and People sections because Google Photos does not consistently expose reliable data for them. They may return if stable account data becomes available.
- **App size and resource use:** Kept release code/resource shrinking and ABI-specific APKs enabled, and reduced the in-app Google Photos image cache footprint.
- **Google Photos album destinations:** Album choices now load from the selected account. Selected gallery photos can be added to an existing album or a newly created one, replacing the manual Album Manager workflow.
- **Gallery interaction and video startup:** Restored press feedback on TeleDrive gallery thumbnails and reduced video playback startup buffering.
- **Adjustable interface size:** Added an app-only size slider so text and controls can be scaled without changing Android's system display density.
- **About screen:** Reduced the identity card and removed redundant platform, license, release, and download links.
- **Fixed Drag-to-Select Top Rows:** Pressing and dragging to select multiple photos now selects the very first rows properly in both TeleDrive Gallery and G-photos Gallery without skipping rows.

## Build a signed APK

The GitHub Actions workflow signs its APK with the app's release key, so it can update an installation signed by that same key. Before running the workflow, add these repository secrets under **Settings → Secrets and variables → Actions**:

- `RELEASE_KEYSTORE_BASE64`: Base64-encoded contents of `teledrive-flow-release.jks`
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Keep the keystore and secret values out of the repository and chat. Create the base64 value locally with `base64 -w 0 teledrive-flow-release.jks` on Linux, `base64 teledrive-flow-release.jks | tr -d '\n'` on macOS, or `[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\teledrive-flow-release.jks"))` in Windows PowerShell. Then go to **Actions → Build Android APK → Run workflow** and download the `TheCloud-APK-signed` artifact. The workflow fails rather than producing a misleading unsigned/debug-signed artifact if a signing secret is missing.

## What's New in thecloud v2.7.0

- **Brand-new automatic app updates:** Get a clean update sheet right inside the app whenever a new version is out, see what changed in simple words, download the update with a progress bar, and install it directly.
- **Instant G-photos video playback:** Fixed slow loading so videos in G-photos Gallery start playing right away, just like on the Google Photos app and website.
- **Upgraded G-photos video player:** Enjoy full swipe gestures for brightness and volume, lock mode, speed and resize options, and no duplicate web player controls.
- **Choose & remember video quality:** Switch between Auto, 1080p, 720p, 360p, and Original anytime while watching—your choice is saved automatically for future videos.
- **Memories & Highlights at top of G-photos:** Browse daily highlights, recent recaps, favorites, collages, and video moments right above your photos, with quick Save, Share, Favorite, Archive, and Trash actions.
- **Long-press & drag selection:** Press and hold any photo in G-photos Gallery and slide your finger across the screen to select multiple photos and videos quickly.
- **Delete forever in Trash:** Permanently delete selected photos and videos directly from G-photos Trash.
- **Faster & lighter performance:** Lower memory and cache usage for smoother scrolling and quicker responses.
- **Credits updated:** Added MeeTube to Credits & Acknowledgments for its Liquid Glass design and update flow inspiration.

## What's New in thecloud v2.6.0

- **Fixed G-photos Video Playback & Working Retry:** Replaced cleartext loopback playback with a direct HTTPS Media3 `GooglePhotosOkHttpDataSource` (carrying per-account Google Photos session cookies across redirects and verifying `video/*` streams via `VrseUb` + page fallbacks), added loopback network security config, and wired Retry to force-refresh sessions and reload streams cleanly.
- **Universal Liquid Glass Bottom Nav Bar Across All G-photos Tabs:** Removed bottom clipping in G-photos `Backup`, `Folders`, and `Settings` tabs so scrollable content flows edge-to-edge under the translucent Liquid Glass bottom bar everywhere.
- **Upgraded Media Zoom & Swipe-Lock:** Unified G-photos Gallery photo zooming onto TeleDrive's hardware sub-sampling `ZoomableImage` (`telephoto`), with `HorizontalPager` swipe locked while zoomed in until completely zoomed back to `1x`.
- **Clean Symmetric Selection Top Bar in G-photos Gallery:** Fixed single-line `"N selected"` title alignment and moved **Favorite** and **Move to trash / Restore** into the 3-dot overflow menu alongside `Archive`, `Save`, and `Share`.
- **About & Size/Performance Polish:** Updated TDLib credit icon to a heart icon matching TeleDrive and Lumen, added bounded Coil memory/disk caching (`120 MiB`) for smoother G-photos scrolling, removed unused preset card code (`PalettePresetCard`), and stripped APK dependency metadata.

## What's New in thecloud v2.5.0

- **G-photos Gallery Tab & Hardware Video Playback:** New bottom `Gallery` tab inside G-photos powered directly by your logged-in Google Photos library (`All`, `Photos`, `Videos`, `Albums` + drill-down, `Search`, `Favorites`, `Recently added`, `Archive`, `Trash`, category filters, storage quota indicator, quick multi-account switcher, fullscreen viewer with filmstrip & swipe-up info, authenticated loopback range proxy + Media3 ExoPlayer video playback, and Favorite/Archive/Trash/Restore/Save/Share actions).
- **Set Up G-photos First or TeleDrive First:** Workspace switcher bar is now accessible right from the welcome/onboarding screen alongside a quick `"Set up G-photos first"` option so TeleDrive sign-in is no longer mandatory before using G-photos.
- **Accounts Moved to G-photos Settings:** G-photos `Accounts` moved from the bottom navigation bar into Settings (matching TeleDrive), reachable from G-photos Settings, Backup, or the Gallery account switcher.
- **Universal Storage & Cache Management:** TeleDrive Storage stats, cache size limit enforcement, and **Clear Cache** now universally include and clean G-photos image/disk/temp/staging caches alongside TeleDrive caches.
- **Telegram Support, Idea/Bug Prompts & Auto-Update Popup:** Added clickable Telegram Support channel (`t.me/thecloudofficial`) and GitHub Issues feedback links in About, plus an automatic startup update check toggle (enabled by default) and blurred Liquid Glass Update Available changelog popup.
- **Upstream TeleDrive Ports & Installed Size Reduction:** Ported conditional `claimQueued` transfer claims (`PR #206`), thread-safe `sealLocks` thumbnail encryption & sealed proxy credentials (`PR #215`), collection toolbar sorting, and unescaped Compose strings; raised `minSdk` to 29 (Android 10–17), enabled zero-extract native `.so` mapping (`jniLibs.useLegacyPackaging = false`) with compressed `classes.dex`, and stripped ~73 KB of dead diagnostic/UI code.

## What's New in thecloud v2.4.0

- **Refractive Liquid Glass Overhaul:** Rounded-rect SDF perimeter lens (`circleMap` refraction + depth bulge + 7-band chromatic dispersion), 45-degree additive specular rim highlight, `1.5x` color saturation, dark `#66000000` / light `#D9F2F2F4` frosted tints, and subtle 4% luminance grain.
- **Universal Blurred Modals, Popups & Cards (TeleDrive + G-photos):** `SheetGlass`-backed `PixelCopy` backdrop + `FLAG_BLUR_BEHIND` applied across G-photos and TeleDrive dialogs, bottom sheets (`Add Account`, `Add Folder`, `Rename`, `Album Picker`, `Diagnostics`, `Sign-In`, `Speed/Track Picker`, `File Info`), and 3-dot/account dropdown popup cards.
- **About Section & GitHub Release Updater:** Dedicated About & Updates view inside both TeleDrive Settings and G-photos Settings with clickable GitHub repository (`ra-rear/thecloud`), live GitHub Releases update checker & direct APK download button, build details, and **TeleDrive** & **Lumen** credits.
- **Media Viewer & Player Rubber Touch Physics:** Interactive spring-press & stretch physics (`colorOsSpringPress`) and pull-to-inspect feedback across Gallery preview controls, filmstrip thumbnails, Share/Favorite/Rename/Trash/Info dock, and video/audio player buttons.
- **Android 10 to 17 Support & Size Optimization:** GPU `RenderEffect` glass on Android 12–17, CPU box-blurred `SheetGlass` + downsampled frost on Android 10–11, and tighter R8 + packaging exclusions.

## What's New in thecloud v2.3.0

- **Unified Dual Workspaces (`TeleDrive` + `G-photos`):** Quick icon-only workspace switcher at the top (with customizable width/height sliders and scroll auto-hide), plus left/right top-corner Auto-Backup sync toggles with always-visible blue active indicators.
- **Liquid Glass & Motion UI:** Clean default see-through Liquid Glass across bars, menus, and pills with `0%–100%` Blur and Transparency intensity sliders, Pure Black AMOLED theme, universal accent / Material You dynamic wallpaper color picker, ColorOS-style stretch & rubber overscroll physics, and universal `LiquidGlassSlider` / `LiquidGlassProgressBar` across screens and Live Alerts.
- **Swipe-Gliding Bottom Navigation Lens:** Horizontal drag along the floating bottom navigation pill glides a translucent magnified lens smoothly across tabs in both TeleDrive and G-photos.
- **Redesigned Photo & Media Preview:** Auto-hides the top workspace/sync bar in fullscreen viewer, shows stacked Date & Time in the top bar, adds a bottom thumbnail filmstrip scroller for quick jumping, features a 3-piece Liquid Glass action dock (`Share`, `Favorite`, `Edit/Rename`, `Trash`, `Info`), and supports swipe-up gesture to inspect file info.
- **Live Alert Capsule & Dual Sharesheet:** Unified Live Alert upload status capsule with pause/cancel controls and separate Android Sharesheet targets for sharing directly to **TeleDrive** or **G-photos**.
- **Size & Stability Optimizations:** English-only resources, R8 shrinking (`arm64-v8a`), fixed G-photos backup-completion crash & stuck notification island, preset built-in launcher icon styles.

## Screenshots

<div align="center">

<table>
  <tr>
    <td align="center" width="25%">
      <img src=".github/screenshots/01_teledrive_home.jpg" alt="TeleDrive Home" /><br/>
      <sub><b>1. TeleDrive Home</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/02_appearance_theme.jpg" alt="Theme & App Icon Presets" /><br/>
       <sub><b>2. both live upload </b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/03_appearance_glass.jpg" alt="Liquid Glass & Motion Settings" /><br/>
      <sub><b>3. Effects &amp; Glass</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/04_gallery_sort_menu.jpg" alt="Gallery & Sort Menu" /><br/>
      <sub><b>4. Gallery &amp; Sort Menu</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src=".github/screenshots/05_media_viewer.jpg" alt="Fullscreen Media Viewer" /><br/>
      <sub><b>5. Media Viewer &amp; Menu</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/06_file_info_sheet.jpg" alt="Blurred File Info Sheet" /><br/>
      <sub><b>6. File Info Sheet</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/07_rename_glass_dialog.jpg" alt="Blurred Rename Dialog" /><br/>
      <sub><b>7. look and theme </b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/08_gphotos_workspace.jpg" alt="G-photos Workspace" /><br/>
      <sub><b>8. G-photos home </b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src=".github/screenshots/09_gphotos_settings.jpg" alt="G-photos Settings" /><br/>
      <sub><b>9. G-photos Settings</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/10_live_island_gphotos.jpg" alt="Live Island G-photos Active" /><br/>
      <sub><b>10. Live upload status </b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/11_gphotos_uploading.jpg" alt="G-photos Active Upload & Queue" /><br/>
      <sub><b>11. Active Backup &amp; Queue</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/12_live_island_dual_upload.jpg" alt="Parallel Dual Upload Live Island" /><br/>
      <sub><b>12. Rename window </b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src=".github/screenshots/13_live_alert_notification.jpg" width="48%" alt="Live Alert Notification" /><br/>
      <sub><b>13. System Live Alert Notification</b></sub>
    </td>
    <td align="center" colspan="2">
      <img src=".github/screenshots/14_gphotos_gallery.jpg" width="48%" alt="G-photos Gallery Explorer" /><br/>
      <sub><b>14. G-photos Gallery</b></sub>
    </td>
  </tr>
</table>

</div>

## License & Credits

### Credits & Acknowledgments

**The Cloud** is built openly on top of outstanding open-source work from the community:

- **[TeleDrive](https://github.com/Mahmud0808/TeleDrive)** by **Mahmud0808** — Core Telegram private-channel storage architecture (`Apache License 2.0`).
- **[Lumen (`lumen-android`)](https://github.com/Reiux/lumen-android)** by **Reiux** — Integrated into the **G-photos** workspace for Google Photos backup and Live Alert upload progress support.
- **[MeeTube](https://github.com/yashoncode/meetube)** by **yashoncode** — Liquid Glass UI design and in-app update sheet flow inspiration.
- **[TDLib](https://github.com/tdlib/td)** / **[tdlibx/td](https://github.com/tdlibx/td)** (`BSL-1.0` / `Apache-2.0`) and **[tdlight-java](https://github.com/tdlight-team/tdlight-java)** — Underlying Telegram MTProto libraries.

### License

[Apache License 2.0](LICENSE).

TDLib is BSL-1.0. The prebuilt Android wrapper (`tdlibx/td`) is Apache-2.0.

---

<div align="center">
<sub>The Cloud is an independent open-source project built upon TeleDrive and Lumen, not affiliated with or endorsed by Telegram or Google.</sub>
</div>
