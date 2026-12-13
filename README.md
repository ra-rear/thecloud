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

- [About](#about) · [What's New in thecloud v2.4.0](#whats-new-in-thecloud-v240) · [Screenshots](#screenshot) · [Credits & Acknowledgments](#credits--acknowledgments) · [License](#license)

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


## Screenshot
<img width="1080" height="2264" alt="IMG_20261213_111259" src="https://github.com/user-attachments/assets/a4880bc0-5d7e-4008-abdd-f17639b33d46" />
<img width="1080" height="2256" alt="IMG_20261213_111149" src="https://github.com/user-attachments/assets/b4d3d99e-7714-4113-80c8-1ae0bd8deb1f" />
<img width="1080" height="2244" alt="IMG_20261213_111409" src="https://github.com/user-attachments/assets/b96ac8a8-b43e-4804-a9c0-fb84657d06e2" />
<img width="1080" height="2264" alt="IMG_20261213_111352" src="https://github.com/user-attachments/assets/c2c051b7-03ab-4fbf-a2dc-60081a2399ff" />
<img width="1080" height="2268" alt="IMG_20261213_111521" src="https://github.com/user-attachments/assets/0333dbc2-e77a-4681-9dc8-8544dad33411" />
<img width="1080" height="2264" alt="IMG_20261213_111352" src="https://github.com/user-attachments/assets/e1026f40-e9ba-4ff1-a678-18f5ccec9844" />
<img width="1080" height="2244" alt="IMG_20261213_111409" src="https://github.com/user-attachments/assets/73e38935-7390-47a0-a92e-6bbf4100e7b7" />
<img width="1080" height="2240" alt="IMG_20261213_111315" src="https://github.com/user-attachments/assets/bc985661-55be-4d15-8a11-c056eae46e97" />
<img width="1080" height="2268" alt="IMG_20261213_111721" src="https://github.com/user-attachments/assets/1563f208-c473-4b8c-ba38-08c06b8ce043" />
<img width="1080" height="2246" alt="IMG_20261213_111732" src="https://github.com/user-attachments/assets/e5d6cf6d-f44b-409d-b52c-41700da8c31a" />
<img width="1080" height="2377" alt="Screenshot_2026-12-13-11-08-39-44_b783bf344239542886fee7b48fa4b892" src="https://github.com/user-attachments/assets/14ecbaf3-823a-42fe-9d44-19a49934e9dd" />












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
