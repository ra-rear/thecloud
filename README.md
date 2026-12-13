<div align="center">

<img src="android/src/main/res/drawable/ic_thecloud_fg.xml" width="120" alt="The Cloud icon">

# The Cloud

Dual-workspace Android cloud backup & media suite combining **TeleDrive** (encrypted private Telegram channel storage) and **G-photos** (Lumen Google Photos uploader) with Liquid Glass UI, smooth spring physics, and Live Alert progress.

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#requirements)
[![Version](https://img.shields.io/badge/Release-thecloud%20v2.3.0-1F883D?style=for-the-badge&logo=github&logoColor=white)](../../releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Compose%20Multiplatform-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![License](https://img.shields.io/badge/license-Apache%202.0-6750A4?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

</div>

---

## Contents

- [About](#about) Â· [What's New in thecloud v2.3.0](#whats-new-in-thecloud-v230) Â· [Features](#features) Â· [Credits & Acknowledgments](#credits--acknowledgments) Â· [Contributing](#contributing) Â· [License](#license)

---

## About

**The Cloud** (`com.thecloud`) unifies **TeleDrive** (Telegram private-channel storage) and **G-photos** (Lumen Google Photos backup) inside one lightweight, smooth Android application. Both workspaces operate completely independently in parallelâ€”so active uploads in TeleDrive and G-photos run concurrently without interfering with one another.

## What's New in thecloud v2.3.0

- **Unified Dual Workspaces (`TeleDrive` + `G-photos`):** Quick icon-only workspace switcher at the top (with customizable width/height sliders and scroll auto-hide), plus left/right top-corner Auto-Backup sync toggles with always-visible blue active indicators.
- **Liquid Glass & Motion UI:** Clean default see-through Liquid Glass across bars, menus, and pills with `0%â€“100%` Blur and Transparency intensity sliders, Pure Black AMOLED theme, universal accent / Material You dynamic wallpaper color picker, ColorOS-style stretch & rubber overscroll physics, and universal `LiquidGlassSlider` / `LiquidGlassProgressBar` across screens and Live Alerts.
- **Swipe-Gliding Bottom Navigation Lens:** Horizontal drag along the floating bottom navigation pill glides a translucent magnified lens smoothly across tabs in both TeleDrive and G-photos.
- **Redesigned Photo & Media Preview:** Auto-hides the top workspace/sync bar in fullscreen viewer, shows stacked Date & Time in the top bar, adds a bottom thumbnail filmstrip scroller for quick jumping, features a 3-piece Liquid Glass action dock (`Share`, `Favorite`, `Edit/Rename`, `Trash`, `Info`), and supports swipe-up gesture to inspect file info.
- **Live Alert Capsule & Dual Sharesheet:** Unified Live Alert upload status capsule with pause/cancel controls and separate Android Sharesheet targets for sharing directly to **TeleDrive** or **G-photos**.
- **Size & Stability Optimizations:** English-only resources, R8 shrinking (`arm64-v8a`), fixed G-photos backup-completion crash & stuck notification island, preset built-in launcher icon styles, and stripped unused easter-egg/mock/update-check code.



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
