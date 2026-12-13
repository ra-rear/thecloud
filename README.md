<div align="center">

<img src="android/src/main/res/drawable/ic_thecloud_fg.xml" width="120" alt="The Cloud icon">

# The Cloud

Dual-workspace Android cloud backup & media suite combining **TeleDrive** (encrypted private Telegram channel storage) and **G-photos** (Lumen Google Photos uploader) with Liquid Glass UI, smooth spring physics, and Live Alert progress.

[![Android](https://img.shields.io/badge/Android-10%20to%2017-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#about)
[![Version](https://img.shields.io/badge/Release-thecloud%20v2.4.0-1F883D?style=for-the-badge&logo=github&logoColor=white)](../../releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

</div>

---

## Contents

- [About](#about) · [What's New in thecloud v2.4.0](#whats-new-in-thecloud-v240) · [Screenshots](#screenshots) · [Credits & Acknowledgments](#credits--acknowledgments) · [License](#license)

---

## About

**The Cloud** (`com.thecloud`) supports **Android 10 to 17** and unifies **TeleDrive** (Telegram private-channel storage) and **G-photos** (Lumen Google Photos backup) inside one lightweight, smooth Android application. Both workspaces operate independently in parallel so active uploads in TeleDrive and G-photos run concurrently without interfering with one another.

## What's New in thecloud v2.4.0

- **Refractive Liquid Glass Overhaul:** Rounded-rect SDF perimeter lens (`circleMap` refraction + depth bulge + 7-band chromatic dispersion), 45-degree additive specular rim highlight, `1.5x` color saturation, dark `#66000000` / light `#D9F2F2F4` frosted tints, and subtle 4% luminance grain.
- **Universal Blurred Modals, Popups & Cards (TeleDrive + G-photos):** `SheetGlass`-backed `PixelCopy` backdrop + `FLAG_BLUR_BEHIND` applied across G-photos and TeleDrive dialogs, bottom sheets (`Add Account`, `Add Folder`, `Rename`, `Album Picker`, `Diagnostics`, `Sign-In`, `Speed/Track Picker`, `File Info`), and 3-dot/account dropdown popup cards.
- **Modern About Section & GitHub Release Updater:** Dedicated About & Updates view inside both TeleDrive Settings and G-photos Settings with clickable GitHub repository (`ra-rear/thecloud`), live GitHub Releases update checker & direct APK download button, build details, and **TeleDrive** & **Lumen** credits.
- **Media Viewer & Player Rubber Touch Physics:** Interactive spring-press & stretch physics (`colorOsSpringPress`) and pull-to-inspect feedback across Gallery preview controls, filmstrip thumbnails, Share/Favorite/Rename/Trash/Info dock, and video/audio player buttons.
- **Android 10 to 17 Support & Size Optimization:** GPU `RenderEffect` glass on Android 12–17, CPU box-blurred `SheetGlass` + downsampled frost on Android 10–11, and tighter R8 + packaging exclusions.

## What's New in thecloud v2.3.0

- **Unified Dual Workspaces (`TeleDrive` + `G-photos`):** Quick icon-only workspace switcher at the top (with customizable width/height sliders and scroll auto-hide), plus left/right top-corner Auto-Backup sync toggles with always-visible blue active indicators.
- **Liquid Glass & Motion UI:** Clean default see-through Liquid Glass across bars, menus, and pills with `0%–100%` Blur and Transparency intensity sliders, Pure Black AMOLED theme, universal accent / Material You dynamic wallpaper color picker, ColorOS-style stretch & rubber overscroll physics, and universal `LiquidGlassSlider` / `LiquidGlassProgressBar` across screens and Live Alerts.
- **Swipe-Gliding Bottom Navigation Lens:** Horizontal drag along the floating bottom navigation pill glides a translucent magnified lens smoothly across tabs in both TeleDrive and G-photos.
- **Redesigned Photo & Media Preview:** Auto-hides the top workspace/sync bar in fullscreen viewer, shows stacked Date & Time in the top bar, adds a bottom thumbnail filmstrip scroller for quick jumping, features a 3-piece Liquid Glass action dock (`Share`, `Favorite`, `Edit/Rename`, `Trash`, `Info`), and supports swipe-up gesture to inspect file info.
- **Live Alert Capsule & Dual Sharesheet:** Unified Live Alert upload status capsule with pause/cancel controls and separate Android Sharesheet targets for sharing directly to **TeleDrive** or **G-photos**.
- **Size & Stability Optimizations:** English-only resources, R8 shrinking (`arm64-v8a`), fixed G-photos backup-completion crash & stuck notification island, preset built-in launcher icon styles, and stripped unused easter-egg/mock/update-check code.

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
      <sub><b>2. Look &amp; Theme</b></sub>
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
      <sub><b>7. Rename Glass Dialog</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/08_gphotos_workspace.jpg" alt="G-photos Workspace" /><br/>
      <sub><b>8. G-photos Workspace</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="25%">
      <img src=".github/screenshots/09_gphotos_settings.jpg" alt="G-photos Settings" /><br/>
      <sub><b>9. G-photos Settings</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/10_live_island_gphotos.jpg" alt="Live Island G-photos Active" /><br/>
      <sub><b>10. Live Island (G-photos)</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/11_gphotos_uploading.jpg" alt="G-photos Active Upload & Queue" /><br/>
      <sub><b>11. Active Backup &amp; Queue</b></sub>
    </td>
    <td align="center" width="25%">
      <img src=".github/screenshots/12_live_island_dual_upload.jpg" alt="Parallel Dual Upload Live Island" /><br/>
      <sub><b>12. Parallel Dual Live Island</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="4">
      <img src=".github/screenshots/13_live_alert_notification.jpg" width="24%" alt="Live Alert Notification" /><br/>
      <sub><b>13. System Live Alert Notification</b></sub>
    </td>
  </tr>
</table>

</div>

## License & Credits

### Credits & Acknowledgments

**The Cloud** is built openly on top of outstanding open-source work from the community:

- **[TeleDrive](https://github.com/Mahmud0808/TeleDrive)** by **Mahmud0808** — Core Telegram private-channel storage architecture, TDLib client & multi-part transfer engine, AES-256-GCM encryption, local Room index, streaming media player, gallery, and KMP UI foundation (`Apache License 2.0`).
- **[Lumen (`lumen-android`)](https://github.com/Reiux/lumen-android)** by **Reiux** — Integrated into the **G-photos** workspace for Google Photos backup, Material 3 Expressive components, and Live Alert upload progress support.
- **[TDLib](https://github.com/tdlib/td)** / **[tdlibx/td](https://github.com/tdlibx/td)** (`BSL-1.0` / `Apache-2.0`) and **[tdlight-java](https://github.com/tdlight-team/tdlight-java)** — Underlying Telegram MTProto libraries.

### License

[Apache License 2.0](LICENSE).

TDLib is BSL-1.0. The prebuilt Android wrapper (`tdlibx/td`) is Apache-2.0.

---

<div align="center">
<sub>The Cloud is an independent open-source project built upon TeleDrive and Lumen, not affiliated with or endorsed by Telegram or Google.</sub>
</div>
