<div align="center">

<img src=".github/thecloud_icon.svg" width="112" alt="The Cloud icon">

# The Cloud

Explore your full Google Photos & Teledrive library and back up privately to in one fast, Liquid Glass Android app.

[![Android](https://img.shields.io/badge/Android-10%20to%2017-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#about)
[![Version](https://img.shields.io/badge/Release-thecloud%20v3.0.0-1F883D?style=for-the-badge&logo=github&logoColor=white)](../../releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

</div>

---

## Contents

- [About](#about) · [What's New in thecloud v3.0.0](#whats-new-in-thecloud-v300) · [Screenshots](#screenshots) · [Credits & Acknowledgments](#credits--acknowledgments) · [License](#license)

---

## About

**The Cloud** (`com.thecloud`) supports **Android 10 to 17** and unifies **TeleDrive** (encrypted private Telegram channel storage) and **G-photos** inside one lightweight, smooth app. You can **explore your full Google Photos library right inside The Cloud**—browse timelines, search photos, open albums, favorites, archive & trash, stream videos, and back up to Telegram or Google Photos in parallel.

## What's New in thecloud v3.0.0

- **Dropped Highlights, Memories & People for Stability:** Removed the Highlights, Memories, and People tabs completely because Google Photos doesn't provide proper data consistently (may revisit in a future update).
- **Custom App DPI & UI Size Slider:** Resize every element, icon, card, and text size smoothly across TeleDrive and G-photos using quick presets or the new continuous DPI scale slider in Appearance Settings.
- **Add to Album & Create Album in G-photos Gallery:** Select photos or videos in G-photos Gallery, open the 3-dot menu, and tap **Add to album** to move them to any existing Google Photos album or create a new album directly.
- **Direct Web Albums for Folder Backups (No Album Manager):** Folder album destinations now load directly from your Google Photos account, completely removing the old manual link/key Album Manager.
- **Much Faster G-photos Video Startup:** New videos in G-photos now pre-resolve direct streams and skip redirect hops with fast-start playback buffering.
- **Live Video Quality Indicator in Player:** The video quality button in G-photos Gallery now shows the quality you actually selected (`Auto`, `1080p`, `720p`, `360p`, or `Orig`) instead of always showing `HQ`.
- **Fixed TeleDrive Gallery Thumbnail Rubber Touch:** Restored the bouncy rubber press feedback on media thumbnails inside TeleDrive Gallery.
- **Compact About Screen & Further Size/Performance Optimization:** Redesigned the About screen to be cleaner and more compact, pruned hundreds of unused strings/dependencies, stripped debug/assertion overhead in release builds, shared HTTP connection pools, and lowered image memory/cache overhead.

## What's New in thecloud v2.8.0

- **Live Memories & Highlights from Google Photos:** Memories and Highlights at the top of G-photos Gallery now sync directly with your Google Photos account, automatically adding new memories and removing expired ones.
- **New People & Pets Tab in G-photos:** Browse photos grouped by faces and pets inside G-photos Gallery, open any person's full collection, and add names, rename labels, remove names, or hide faces from memories.
- **Clean Memories Menu:** Opening any Memory or Highlight now keeps a clean menu with only **Save to device**, **Share**, and **Go to photo**.
- **Fixed Drag-to-Select Top Rows:** Pressing and dragging to select multiple photos now selects the very first rows properly in both TeleDrive Gallery and G-photos Gallery without skipping rows.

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
