> [!IMPORTANT]
> **Active Testing · OPPO / OnePlus (ColorOS) & Samsung (One UI / Galaxy Watch)**
> - **OPPO / OnePlus (ColorOS 15/16 Fluid Cloud)**: Actively testing on the [`feat/coloros-fluid-cloud`](https://github.com/Aragamiz/SuperIsland2NowBar/tree/feat/coloros-fluid-cloud) branch (`ColorOsFluidPlugin v0.2.1-beta`, tracking [Issue #3](https://github.com/Aragamiz/SuperIsland2NowBar/issues/3) — see [ColorOS 15/16 Research & Plugin SPI](https://github.com/Aragamiz/SuperIsland2NowBar/blob/feat/coloros-fluid-cloud/docs/coloros_fluid_cloud_2026-12-19.md)).
> - **Samsung (Galaxy Watch7/8 · One UI Watch)**: Actively testing cross-device forwarding, Sleep Mode auto-pause, and Now Bar styling (companion phone/One UI testing welcome).
> - *Xiaomi HyperOS 4 Super Island & Android Live Updates remain the primary baseline (`v0.9.2`).*

<div align="center">

<img src="assets/logo.png" width="96" height="96" alt="SuperIsland2NowBar Logo" />

# SuperIsland2NowBar

**Rootless Dual-End Bridge · Stream Xiaomi HyperOS Super Island & Android Live Updates to Samsung Galaxy Watch Now Bar**

**English (Default)** | [简体中文](./docs/README.zh-CN.md)

Stage 1 Watchface Pill & Icon-Only · Stage 2 ExpandView2 w/ Blurred Album Backdrop · Stage 3 Circular Specular Progress Ring & Classic Card · 20-Scene Interactive Web Tuner · Smart IM Chat-to-Island · 4-Language UI

[**Quick Start**](./docs/tester_quickstart.md) · [**Phone Guide**](./docs/phone_guide.md) · [**Watch Guide**](./docs/watch_guide.md) · [**ColorOS Research (12-19)**](https://github.com/Aragamiz/SuperIsland2NowBar/blob/feat/coloros-fluid-cloud/docs/coloros_fluid_cloud_2026-12-19.md) · [**Three-State UI Prototype**](./ui_prototype/README.md) · [**Releases**](https://github.com/Aragamiz/SuperIsland2NowBar/releases)

<p>
  <img src="https://img.shields.io/badge/Version-0.9.2-0ea5e9?style=flat-square" alt="Version 0.9.2" />
  <img src="https://img.shields.io/badge/Phone-HyperOS%204%20%7C%20ColorOS%20(Beta)%20%7C%20Android%2014--17-1e293b?style=flat-square" alt="Phone Platform" />
  <img src="https://img.shields.io/badge/Watch-One%20UI%208%20Watch%20%7C%20Wear%20OS%206-0f172a?style=flat-square" alt="Watch Platform" />
  <img src="https://img.shields.io/badge/Rootless-Dual--End%20RFCOMM-2563eb?style=flat-square" alt="Rootless Dual-End RFCOMM" />
  <img src="https://img.shields.io/badge/i18n-EN%20%7C%20简中%20%7C%20繁中%20%7C%20日本語-6366f1?style=flat-square" alt="i18n" />
</p>

<img src="assets/screenshots/hero-showcase.png" width="100%" alt="SuperIsland2NowBar Stage 1 to Stage 3 showcase" />

<sub>Preview stills above and the five `1080×1080` live videos in [`ui_prototype/live_showcase/`](./ui_prototype/live_showcase) are rendered frame-by-frame directly from this repository's front-end UI prototype, matching the Watch app specifications.</sub>

</div>

> **Project Status & Trademark Disclaimer**
>
> **🚧 Current Status (`v0.9.2` · Active Testing)**: Core dual-end Bluetooth RFCOMM transport, three-stage Now Bar rendering, MediaSession album-cover backdrops, rule-based IM island forwarding, and **Sleep Mode auto-pause / low-power anti-spam** are working cleanly; the `feat/coloros-fluid-cloud` branch ships `ColorOsFluidPlugin v0.2.1-beta` for ongoing real-device testing.
> **SuperIsland2NowBar is an independent open-source project and is not affiliated with, sponsored by, or endorsed by Xiaomi Inc., OPPO / OnePlus, Samsung Electronics, or Google LLC.**

---

## Highlights

- **100% Rootless & China-ROM Ready (Zero GMS Wear Data Layer Dependency)**:
  - **Phone**: Reads HyperOS `miui.focus.param` focus notifications and Android `ProgressStyle` / `PROMOTED_ONGOING` natively via `NotificationListenerService`, streaming directly over a dual-mode Bluetooth RFCOMM server.
  - **Watch**: Stays silently alive via Wear OS `CompanionDeviceService` (CDM — zero persistent foreground-service clutter) and renders live telemetry through native `OngoingActivity` + Now Bar + custom `IslandDetailActivity`.
- **Complete 3-Stage Choreography & Dual-Style Coexistence**:
  - **Stage 1 (Watchface Pill & Icon-Only)**: Adapts seamlessly between Samsung's **"Icon and text"** wide pill (`shortText` / live ETA / on-watch `Chronometer`) and **"Icon only"** compact dot (`+N` stack counter when multiple islands run).
  - **Stage 2 (`ExpandView2` Activity List)**: Translucent multi-card stack; during music playback (`MediaIslandBridge`), displays the `128×128` album cover thumbnail paired with a **softened, blurred album artwork backdrop** across the card.
  - **Stage 3 (`IslandDetailActivity` Immersion)**: Offers both a **Borderless Circular Progress Ring** (accent arc with **bright white leading-edge specular tail**, crisp white node tick dots, and pulsing accent status aura) and a **Classic Segmented Card**, while preserving album art thumbnails and breathing backdrop glow.
- **20+ Live Scenarios & Calming Progress Hygiene**:
  - Covers delivery fulfillment (Meituan 350m ETA & 5-stage nodes), ride-hailing (Didi), turn-by-turn navigation (Amap), parcel pickup (Cainiao 4-node code), QSR pickup (McDonald's order code), music playback (NetEase Cloud Music album cover forwarding), audio recorder (low-power pseudo-random static waveform with zero artificial progress bar), timers/stopwatch, calendar, weather alerts, OTA downloads, and 120W SuperCharge.
- **Rootless Smart IM Chat-to-Island Engine (`ChatIslandRuleEngine`)**:
  - Built-in presets for **19 global messaging apps** (WeChat, QQ, Telegram, WhatsApp, Discord, Slack, Line, Teams, etc.) plus automatic installed-app discovery; supports **Convert All** or **Keyword Rule Mode** (coexisting include & exclude keyword lists, defaulting to `@`, `ok`, and multilingual time expressions such as `14:30` / `tomorrow` / `明天`).
- **Sleep Mode Auto-Pause & Low-Power Transport (New in `v0.9.2`)**:
  - Watch-side `SleepModeMonitor` watches `setting_bedtime_mode_running_state` via zero-polling `ContentObserver` and syncs `sleep_state` to the phone, suppressing non-critical updates at the source before Bluetooth encoding while **keeping `alarm` / `call` (`isCritical`) active**.
  - `MediaIslandBridge` adds `180ms` burst coalescing, progress throttling (`8%` / `≥12s`, 5s seek bypass), and bitmap-fingerprint `iconReuse` paired with watch-side `NowBarPublisher` cover caching and duplicate skipping. Also fixes dark-mode `EditText` black text and excludes Watch companion package echoes.
- **Globalized 4-Language UI · Redesigned Settings · Embedded 20-Scene Web Debugger**:
  - Available in **English**, **简体中文**, **繁體中文**, and **日本語** on both Phone & Watch, with collapsible **Debug** drawers housing log export, an **embedded interactive 20-scene web prototype with live SeekBar progress tuning** (`WebSceneDemos`), and built-in **GitHub Releases OTA update checks** (`GitHubUpdater`).

---

## Visual Overview

### 1. Three-Stage Choreography & Watchface Modes (Stage 1 → Stage 2 → Stage 3)

<p align="center">
  <img src="assets/screenshots/stages-choreography.png" width="100%" alt="SuperIsland2NowBar Stage 1 to Stage 3 Choreography" />
</p>

| Stage | Surface Presentation | Design & Behavioral Highlights |
| :--- | :--- | :--- |
| **Stage 1 · Watchface** | Bottom Wide Pill / Icon-Only Dot | Shows condensed distance/timer via on-watch `Chronometer`; auto-displays stack badge (`+N`) for concurrent islands |
| **Stage 2 · `ExpandView2`** | Expandable Live Card List | Surfaces quick action & live progress bars; **media sessions display album cover art and render a dimmed blurred cover backdrop** |
| **Stage 3 · Round Dial** | Edge-Hugging Circular Ring | Borderless typography, **28° white specular arc leading tail**, clean white step ticks, and **glowing accent ripple indicator** |
| **Stage 3 · Classic Card** | Centered Multi-Node Card | Aligns notification card density with glowing progress head, node ticks, and dual-end synced `Return` / `Close Island` actions |

### 2. 20-Scenario Live Rendering Matrix

> Full motion showcases (`1080×1080 · 30fps · 10s`) spanning Stage 1 → Stage 2 → Stage 3 across round dials, square cards, and supplemental scenes are available in [`ui_prototype/live_showcase/`](./ui_prototype/live_showcase), or test interactively inside [`ui_prototype/nowbar_ui_prototype.html`](./ui_prototype/nowbar_ui_prototype.html).

<p align="center">
  <img src="assets/screenshots/scenes-matrix.png" width="100%" alt="SuperIsland2NowBar 20 Scenes Matrix" />
</p>

| Category | Covered Apps & Templates | Adaptation Highlights |
| :--- | :--- | :--- |
| **Delivery & Mobility** | Meituan, Didi, Amap Nav, McDonald's, Cainiao | Replaces raw percentages with real metrics (`350m`, `A082`, `3-2-1048`) and formats step subtitles as `Step N · Up next` |
| **Media & Audio** | NetEase Cloud Music, System Media, HyperOS Recorder | `MediaSession` forwards `128×128` cover art + artist + album across Stage 2 & Stage 3 backdrops; recorder uses a calm low-power waveform |
| **System & Productivity** | HyperOS OTA Download, 120W Charge, Timer, Stopwatch, Weather, Calendar | Continuous tasks show edge white-tail progress; non-progress modes omit progress chrome and rely on subtle header breathing glow |
| **IM Messaging** | WeChat, QQ, Telegram, WhatsApp, Discord, Slack (19+ apps) | Local rule engine converts `@mentions`, `ok`, and scheduled times into rootless live islands on the watch |

<details>
<summary><strong>Technical Details: Architecture, RFCOMM Framing, Media Backdrop & Adaptive Icons</strong> (Click to expand)</summary>

```text
[Xiaomi Phone · HyperOS 4 · Rootless]
  ├─ SuperIslandListenerService (NotificationListenerService)
  │    ├─ Parses HyperOS extras["miui.focus.param"] (param_v2 / progressInfo / multiProgressInfo / timerInfo)
  │    ├─ Parses native Android PROMOTED_ONGOING / Notification.ProgressStyle
  │    ├─ MediaIslandBridge: extracts 128×128 JPEG cover art (iconB64), artist & album via MediaSessionManager
  │    ├─ ChatIslandRuleEngine: 19+ IM presets, All vs Keyword mode, multilingual time expression matcher
  │    └─ Signature dedup + 1500ms burst throttle + phoneNowMs clock anchor
  ├─ WebSceneDemos: embedded 20-scene interactive web debugger with live progress SeekBar
  ├─ GitHubUpdater & FileLogger: GitHub Releases check + rotating 256 KB low-power file log
  └─ RfcommServerService (Bluetooth RFCOMM server, 4-byte big-endian length prefix + UTF-8 JSON)
          │  (Watch dials outbound — zero dependency on China-restricted GMS Wear Data Layer)
          ▼
[Galaxy Watch · One UI 8 Watch · Rootless]
  ├─ LinkPresenceService (Wear OS CompanionDeviceService silent keepalive)
  ├─ RfcommClientService (auto-reconnects paired phone, bi-directional JSON frames)
  ├─ NowBarPublisher + OngoingBridgeHelper
  │    ├─ Populates android.wearable.ongoingactivities.EXTENSIONS (VersionedParcelable)
  │    ├─ Expanded RemoteViews (nowbar_progress_card.xml: cover/logo + tinted bar + step track)
  │    └─ Dismiss action sends island_dismiss back to phone for bi-directional cleanup
  └─ IslandDetailActivity (circular white-tail progress arc, pulsing node dot, Stage 2/3 cover backdrop, classic card)
```

### Bi-Directional JSON Frame Protocol (`[int32 big-endian len][UTF-8 JSON]`)
- **Phone → Watch**:
  - `ping`: `{"type":"ping","ts":<ms>}`
  - `island_post`: pushes/updates live card (`key`, `pkg`, `app`, `scene`, `title`, `text`, `artist`, `album`, `shortText`, `progress`, `progressMax`, `progressPoints`, `progressType`, `colorReach`, `iconB64`, `timerMode`, `timerWallMs`, `phoneNowMs`, `category`)
  - `island_remove` / `island_clear_all`: removes one or all active islands
- **Watch → Phone**:
  - `pong`: `{"type":"pong","ts":<origTs>,"watchTs":<ms>}`
  - `sleep_state`: syncs watch bedtime/sleep state `{"type":"sleep_state","sleeping":<bool>,"allowCritical":<bool>,"reason":"samsung_bedtime"}`
  - `island_dismiss`: syncs manual dismissal from watch back to phone demos/state

### Adaptive Launcher Icons
- Both `phone` and `watch` apps ship complete Android Adaptive Icons (`mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`, `66/108` safe-zone `drawable-nodpi/ic_launcher_fg.png` & `ic_launcher_bg.png`) alongside multi-density round/square fallbacks to ensure clean rendering under both HyperOS squircles and Galaxy Watch circular launchers.

</details>

---

## Quick Start

### 1. Offline Build (No Gradle Required)
Requires a local Android toolchain folder (`bin/javac.exe`, `android-all.jar`, `framework-res.apk`, `build-tools/`, and keystore; configure via `$env:SI2NB_TOOLS` if outside default path):

```powershell
# Build both APKs -> build/out/si2nb-phone.apk & build/out/si2nb-watch.apk
powershell -ExecutionPolicy Bypass -File .\build.ps1

# Build Phone, Watch, or ColorOS probe APK individually
powershell -ExecutionPolicy Bypass -File .\build.ps1 -PhoneOnly
powershell -ExecutionPolicy Bypass -File .\build.ps1 -WatchOnly
powershell -ExecutionPolicy Bypass -File .\build.ps1 -ProbeOnly

# Build, install, grant permissions & bind Wear OS CDM keepalive
powershell -ExecutionPolicy Bypass -File .\build.ps1 -Install -PhoneSerial <phone_serial> -WatchSerial <watch_ip:port>
powershell -ExecutionPolicy Bypass -File .\scripts\setup_adb.ps1 -PhoneSerial <phone_serial> -WatchSerial <watch_ip:port> -PhoneBtMac <phone_bt_mac>
```

### 2. Required On-Device Settings
1. **Phone (Xiaomi / HyperOS 4)**:
   - Grant **Notification Access** to **SuperIsland2NowBar**;
   - Set **Battery Saver → No restrictions** and enable **Autostart** under **App Info → SuperIsland2NowBar** so HyperOS does not freeze the RFCOMM server while the screen is off.
2. **Watch (Samsung Galaxy Watch / One UI 8 Watch)**:
   - To show the full wide text pill instead of a minimal icon dot on the watchface, open **Watch Settings (or Galaxy Wearable) → Advanced features → Now bar → App style → `SuperIsland2NowBar` → Icon and text**.

---

## Documentation & Repository Layout

| Document / Path | Purpose |
| :--- | :--- |
| **[简体中文 README](./docs/README.zh-CN.md)** | Complete Chinese documentation |
| **[Tester Quickstart](./docs/tester_quickstart.md)** | 5-minute dual-end setup, ADB installation & verification checklist |
| **[Phone Guide](./docs/phone_guide.md)** | HyperOS notification access, anti-freeze policy & `RAW_FOCUS` capture export |
| **[Watch Guide](./docs/watch_guide.md)** | Wireless ADB setup, CDM binding, Now Bar pill style toggle & log retrieval |
| **[ColorOS 15/16 Fluid Cloud & Plugin SPI (2026-12-19)](https://github.com/Aragamiz/SuperIsland2NowBar/blob/feat/coloros-fluid-cloud/docs/coloros_fluid_cloud_2026-12-19.md)** | `feat/coloros-fluid-cloud` branch: Issue #3 root cause, COS 15/16 ROM diff, streaming plugin SPI & `ColorOsFluidPlugin v0.2.1-beta` |
| **[Three-State UI Prototype](./ui_prototype/README.md)** | Interactive HTML prototype, SVG blueprints & `live_showcase/*.mp4` specs |

<details>
<summary><strong>Repository Tree (Click to expand)</strong></summary>

```text
SuperIsland2NowBar/
├─ build.ps1                          # Offline APK builder (aapt2 + javac + d8 + zipalign + apksigner)
├─ assets/                            # App Logo & README studio preview banners (hero / stages / scenes)
├─ docs/                              # Chinese README, quickstart, phone & watch testing guides
├─ scripts/                           # setup_adb.ps1 permission + CDM keepalive helper
├─ libs/                              # wear-ongoing / versionedparcelable / collection JARs
├─ phone/                             # Phone app source, Adaptive Icons & 4-locale strings
├─ watch/                             # Galaxy Watch Wear OS app source, Adaptive Icons & 4-locale strings
├─ coloros_probe/                     # [Branch] Streaming plugin SPI & rootless ColorOS 15/16 probe APK
├─ ui_prototype/                      # 20-scene HTML prototype & live_showcase/*.mp4 videos
└─ watch_refs/                        # Reference notes for stock Samsung Now Bar (APKs omitted)
```

</details>

---

## Boundaries & Privacy

1. **Third-Party Focus Whitelist**: Because Xiaomi enforces a private whitelist for displaying MIUI Super Island pills on the phone itself, local demo notifications appear as standard notifications on the phone while **all whitelisted third-party focus notifications (Meituan, Didi, Amap, Cainiao, NetEase Cloud Music, etc.) are read in full and forwarded to the watch**.
2. **100% Local Processing**: No root, bootloader unlock, LSPosed module, or cloud relay is required. Notifications, media artwork thumbnails, and IM chat filters are processed strictly on-device and sent over local Bluetooth RFCOMM to your paired Galaxy Watch.
