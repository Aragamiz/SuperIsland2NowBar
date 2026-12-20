> [!IMPORTANT]
> **适配测试中 · OPPO / 一加（ColorOS）与 三星（One UI / Galaxy Watch）**
> - **OPPO / 一加（ColorOS 15/16 流体云）**：正在 [`feat/coloros-fluid-cloud`](https://github.com/Aragamiz/SuperIsland2NowBar/tree/feat/coloros-fluid-cloud) 分支推进真机测试（`ColorOsFluidPlugin v0.2.1-beta`，关联 [Issue #3](https://github.com/Aragamiz/SuperIsland2NowBar/issues/3)，详见 [ColorOS 15/16 逆向与插件架构](https://github.com/Aragamiz/SuperIsland2NowBar/blob/feat/coloros-fluid-cloud/docs/coloros_fluid_cloud_2026-12-19.md)）。
> - **三星（Galaxy Watch7/8 · One UI Watch）**：正在持续验证跨端转发、睡眠模式自动暂停与 Now Bar 样式（欢迎更多三星手机 / One UI 设备反馈）。
> - *小米 HyperOS 4 超级岛与 Android 实况更新仍为当前主线基准（`v0.9.2`）。*

<div align="center">

<img src="../assets/logo.png" width="96" height="96" alt="SuperIsland2NowBar Logo" />

# SuperIsland2NowBar

**双端免 Root · 将小米 HyperOS 超级岛与 Android 实况更新实时转发至三星 Galaxy Watch Now Bar**

[English (Default)](../README.md) | **简体中文 (当前)**

Stage 1 表盘胶囊/纯图标 · Stage 2 二级展开列表（含专辑封面虚化垫底） · Stage 3 圆形白光拖尾进度环 & 多节点经典卡片 · 20 场景全交互网页调试器 · IM 聊天智能转岛 · 四语全球化 UI

[**快速上手**](./tester_quickstart.md) · [**手机端指南**](./phone_guide.md) · [**手表端指南**](./watch_guide.md) · [**ColorOS 适配 (12-19)**](https://github.com/Aragamiz/SuperIsland2NowBar/blob/feat/coloros-fluid-cloud/docs/coloros_fluid_cloud_2026-12-19.md) · [**三态 UI 原型**](../ui_prototype/README.md) · [**Releases**](https://github.com/Aragamiz/SuperIsland2NowBar/releases)

<p>
  <img src="https://img.shields.io/badge/Version-0.9.2-0ea5e9?style=flat-square" alt="Version 0.9.2" />
  <img src="https://img.shields.io/badge/Phone-HyperOS%204%20%7C%20ColorOS%20(Beta)%20%7C%20Android%2014--17-1e293b?style=flat-square" alt="Phone Platform" />
  <img src="https://img.shields.io/badge/Watch-One%20UI%208%20Watch%20%7C%20Wear%20OS%206-0f172a?style=flat-square" alt="Watch Platform" />
  <img src="https://img.shields.io/badge/Rootless-Dual--End%20RFCOMM-2563eb?style=flat-square" alt="Rootless Dual-End RFCOMM" />
  <img src="https://img.shields.io/badge/i18n-EN%20%7C%20简中%20%7C%20繁中%20%7C%20日本語-6366f1?style=flat-square" alt="i18n" />
</p>

<img src="../assets/screenshots/hero-showcase.png" width="100%" alt="SuperIsland2NowBar Stage 1 to Stage 3 showcase" />

<sub>上方展示画面与 [`ui_prototype/live_showcase/`](../ui_prototype/live_showcase) 内的 5 套 `1080×1080` Live 演示视频由原生前端原型逐帧渲染直出，对应手表端实装样式与交互规格。</sub>

</div>

> **项目状态与商标免责声明**
>
> **🚧 当前版本（`v0.9.2`）仍处于公开测试与高频适配期**：双端核心蓝牙 RFCOMM 转发、三态实况渲染、媒体封面垫底、IM 规则转岛与 **睡眠模式自动暂停 / 低功耗防抖** 均已跑通；`feat/coloros-fluid-cloud` 分支已推进 ColorOS 15/16 流体云插件（`v0.2.1-beta`）并持续收集实机反馈。
> 本项目为独立开源工具，与小米科技（Xiaomi / HyperOS）、OPPO / 一加（ColorOS）、三星电子（Samsung / One UI Watch）及 Google LLC 无任何官方关联或背书关系。

---

## Highlights

- **双端免 Root，彻底摆脱国行 GMS Wear Data Layer 限制**：
  - 手机端通过 `NotificationListenerService` 实时捕获 HyperOS `miui.focus.param` 焦点通知与 Android 原生 `ProgressStyle` / `PROMOTED_ONGOING`，直连本地蓝牙 RFCOMM 服务端向手表推流。
  - 手表端基于 `CompanionDeviceService`（CDM 无常驻通知静默保活）维持守护连接，通过 `OngoingActivity` 与自定义详情页将实况常驻于 **One UI 8 Watch Now Bar**。
- **完整三态交互闭环，圆形环与经典卡片同台共存**：
  - **Stage 1 表盘桌面态**：同步支持手表「图标和文字」宽药丸与「仅图标」轻量小圆点，支持端内实时倒计时 / 正计时跳秒，避免每秒蓝牙唤醒。
  - **Stage 2 二级展开列表（`ExpandView2`）**：复用高透背景材质；音乐播放场景自动提取 `MediaSession` 专辑封面缩略图，并在卡片底层渲染柔和虚化的专辑封面垫底氛围。
  - **Stage 3 沉浸详情页（`IslandDetailActivity`）**：同时提供 **圆形进度外圈（参考小米高光逻辑实现前端白色高亮拖尾 + 节点白点刻度 + 当前态强调色脉冲波纹）** 与 **经典方卡进度视图**，并在媒体场景延续专辑封面缩略图与封面呼吸垫底。
- **20+ 全场景实况覆盖 & 无进度呼吸美学**：
  - 完整适配外卖履约（美团 350m 距您 / 多节点）、网约车（滴滴）、地图导航（高德转向与 ETA）、快递取件（菜鸟驿站 4 节点）、餐饮取餐（麦当劳）、音乐媒体（网易云音乐封面透传）、录音机（低耗固定伪随机波形，不强上进度条）、计时/秒表、日程/天气与系统下载/闪充。
- **免 Root IM 聊天智能转岛引擎（`ChatIslandRuleEngine`）**：
  - 内置微信、QQ、Telegram、WhatsApp、Discord、Slack 等 **19 款全球常用 IM 应用**预设并支持本机自动扫描；支持「全部消息转换」与「关键词转换（包含词 × 排除词双策略共存）」，默认开启 `@`、`ok` 及多语言时间表达（如 `14:30` / `明天` / `tomorrow`）自动上岛。
- **睡眠模式自动暂停 & 低功耗传输（`v0.9.2` 新增）**：
  - 手表端 `SleepModeMonitor` 基于 `ContentObserver` 零轮询监听系统就寝/睡眠模式（`setting_bedtime_mode_running_state`），自动回传 `sleep_state`；手机端在睡眠期直接于蓝牙编码前拦截非关键实况，**闹钟 / 来电（`isCritical`）默认放行**。
  - `MediaIslandBridge` 新增 `180ms` 突发合并、进度节流（`8%` / `≥12s`，快进 5s 旁路）与封面位图指纹 `iconReuse` 复用，配合手表端 `NowBarPublisher` 封面缓存与重复帧跳过，大幅降低蓝牙唤醒与流量；同时修复暗色弹窗 `EditText` 黑字问题并排除手表伴侣包回声。
- **全球化四语 UI · 现代化设置页 · 20 场景网页调试器**：
  - 手机端与手表端同步重构设置界面并支持 `简体中文 / 繁體中文 / English / 日本語`；将日志导出与 **全 20 场景可调进度条网页调试器（`WebSceneDemos`）** 收纳进折叠「调试」抽屉，并内置 GitHub Releases 在线版本检查更新。

---

## Visual Overview

### 1. 三态流转与双表盘样式（Stage 1 → Stage 2 → Stage 3）

<p align="center">
  <img src="../assets/screenshots/stages-choreography.png" width="100%" alt="SuperIsland2NowBar Stage 1 to Stage 3 Choreography" />
</p>

| 阶段 | 表盘展示形态 | 关键视觉特征与交互职责 |
| :--- | :--- | :--- |
| **Stage 1 · 表盘桌面态** | 底部宽药丸胶囊 / 纯图标圆点 | 读取 `shortText` / 距离与端内计时器；多任务自动呈现堆叠标 `+N`，不抢占表盘主体 |
| **Stage 2 · 二级实况列表** | `ExpandView2` 纵向展开卡 | 承载多条并发实况与快捷进度条；**媒体场景展示专辑封面缩略图并作为卡片虚化垫底** |
| **Stage 3 · 圆形白光进度环** | 贴边圆弧进度 + 无框大字信息 | 去除重边框束缚，**外弧前端带白色高亮拖尾**，多节点显示白色刻度点与**当前状态光晕脉冲** |
| **Stage 3 · 经典卡片视图** | 居中分段轨 + 高亮进度条 | 对齐原生卡片信息密度，保留透色呼吸背景与底部「返回卡片 / 关闭实况」双向联动按钮 |

### 2. 核心 20 场景实时渲染矩阵

> 完整动态效果可查看项目内的 5 套 `1080×1080 · 30fps · 10s` Live 视频集合：[`ui_prototype/live_showcase/`](../ui_prototype/live_showcase)（包含圆表、方卡与媒体/麦当劳/菜鸟/QQ 等补充场景，均从 Stage 1 完整演示至 Stage 3），或直接打开 [`ui_prototype/nowbar_ui_prototype.html`](../ui_prototype/nowbar_ui_prototype.html) 实时交互预览。

<p align="center">
  <img src="../assets/screenshots/scenes-matrix.png" width="100%" alt="SuperIsland2NowBar 20 Scenes Matrix" />
</p>

| 场景类别 | 覆盖代表应用 / 模板 | 关键适配要点 |
| :--- | :--- | :--- |
| **履约与出行** | 美团外卖、滴滴快车、高德导航、麦当劳、菜鸟驿站 | 距离/餐号/取件码大字居中（替代干瘪百分比），多节点文字自动拼接 `当前步 · 即将下一步` |
| **媒体与音频** | 网易云音乐、系统媒体中心、HyperOS 录音机 | `MediaSession` 提取 `128×128` 专辑封面、歌手与专辑名，Stage 2/3 双重封面垫底；录音机使用低功耗伪随机静态波形 |
| **系统与效率** | HyperOS 更新下载、120W 闪充、计时器、秒表、日程/天气 | 计时器与下载展示贴边白光拖尾进度，秒表/天候/IM 等无进度场景移除多余进度条，保留上部柔和呼吸背景 |
| **IM 即时通讯** | 微信、QQ、Telegram、Slack、Discord 等 19+ 应用 | 本地规则实时过滤 `@提及` / `ok` / 时间节点消息，直接生成免 Root 手表实况通知 |

<details>
<summary><strong>Technical Details：双端架构、RFCOMM 协议、专辑封面透传与自适应图标</strong>（点击展开）</summary>

```text
[小米手机 · HyperOS 4 · 免 Root]
  ├─ SuperIslandListenerService (NotificationListenerService)
  │    ├─ 解析 HyperOS 焦点通知 extras["miui.focus.param"] (param_v2 / progressInfo / multiProgressInfo / timerInfo)
  │    ├─ 解析 Android 原生 PROMOTED_ONGOING / Notification.ProgressStyle
  │    ├─ MediaIslandBridge：通过 MediaSessionManager 提取专辑封面 JPEG Base64 (iconB64)、歌手与专辑名
  │    ├─ ChatIslandRuleEngine：针对 19+ 常用 IM 实施全量 / 包含+排除关键词 + 多语言时间表达式过滤
  │    └─ 签名去重 + 1500ms 突发节流 + phoneNowMs 时钟基准消除双端时差
  ├─ WebSceneDemos：内嵌 20 场景全交互网页工作台 + SeekBar 实时调参联调
  ├─ GitHubUpdater & FileLogger：GitHub Releases 更新检测 + 256 KB 轮转低功耗日志
  └─ RfcommServerService (蓝牙 RFCOMM 服务端，UUID 安全/非安全双监听，4 字节大端长度前缀 UTF-8 JSON)
          │  (Watch 主动向外连接，完全绕过国行 GMS 限制)
          ▼
[Galaxy Watch · One UI 8 Watch · 免 Root]
  ├─ LinkPresenceService (Wear OS CompanionDeviceService，无常驻通知静默保活)
  ├─ RfcommClientService (自动重连已配对手机 + 双向 JSON 帧解析)
  ├─ NowBarPublisher + OngoingBridgeHelper
  │    ├─ 写入 android.wearable.ongoingactivities.EXTENSIONS (VersionedParcelable)
  │    ├─ 展开态挂载 RemoteViews (nowbar_progress_card.xml：封面/Logo + 着色条 + 多节点)
  │    └─ 通知「关闭」回传 island_dismiss，双端同步销毁实况
  └─ IslandDetailActivity (圆表外圈白光拖尾弧 + 节点脉冲点 + 专辑封面虚化垫底 + 经典方卡)
```

### 双向 JSON 帧协议（`[int32 big-endian len][UTF-8 JSON]`）
- **Phone → Watch**：
  - `ping`：心跳探针 `{"type":"ping","ts":<ms>}`
  - `island_post`：推送或更新实况（含 `key`, `pkg`, `app`, `scene`, `title`, `text`, `artist`, `album`, `shortText`, `progress`, `progressMax`, `progressPoints`, `progressType`, `colorReach`, `iconB64`, `timerMode`, `timerWallMs`, `phoneNowMs`, `category`）
  - `island_remove` / `island_clear_all`：撤销或清空手表实况
- **Watch → Phone**：
  - `pong`：返回手表时钟 `{"type":"pong","ts":<origTs>,"watchTs":<ms>}`
  - `sleep_state`：同步手表睡眠模式状态 `{"type":"sleep_state","sleeping":<bool>,"allowCritical":<bool>,"reason":"samsung_bedtime"}`
  - `island_dismiss`：用户于手表端关闭实况时通知手机端同步清理演示/状态

### Adaptive Launcher Icon 适配
- 双端已完整配备 `mipmap-anydpi-v26/ic_launcher.xml`、`ic_launcher_round.xml`、`drawable-nodpi/ic_launcher_fg.png`（严格遵循 `66/108` 安全区居中裁切，防止小米 HyperOS 矩形圆角或三星圆形表盘裁切发光轮廓）与多密度圆/方 fallback。

</details>

---

## Quick Start

### 1. 离线一键编译双端 APK（无需 Gradle）
确保本地具备工具链目录（含 `bin/javac.exe`、`android-all.jar`、`framework-res.apk`、`build-tools/`、`flipclock.keystore`；若已配置关联目录可自动识别，也可设置 `$env:SI2NB_TOOLS`）：

```powershell
# 编译双端 APK -> build/out/si2nb-phone.apk & build/out/si2nb-watch.apk
powershell -ExecutionPolicy Bypass -File .\build.ps1

# 单独编译手机端、手表端或 ColorOS 探针 APK（不触发主包）
powershell -ExecutionPolicy Bypass -File .\build.ps1 -PhoneOnly
powershell -ExecutionPolicy Bypass -File .\build.ps1 -WatchOnly
powershell -ExecutionPolicy Bypass -File .\build.ps1 -ProbeOnly

# 编译并直连 ADB 安装、授权及绑定 CDM 保活
powershell -ExecutionPolicy Bypass -File .\build.ps1 -Install -PhoneSerial <phone_serial> -WatchSerial <watch_ip:port>
powershell -ExecutionPolicy Bypass -File .\scripts\setup_adb.ps1 -PhoneSerial <phone_serial> -WatchSerial <watch_ip:port> -PhoneBtMac <phone_bt_mac>
```

### 2. 真机必做配置清单
1. **手机端（Xiaomi / HyperOS 4）**：
   - 在 **设置 → 通知监听权限** 中允许 **SuperIsland2NowBar** 读取焦点与聊天通知；
   - 在 **设置 → 应用管理 → SuperIsland2NowBar → 省电策略** 设为 **无限制**，并开启 **自启动**，防止息屏被墓碑冻结断连。
2. **手表端（Samsung Galaxy Watch / One UI 8 Watch）**：
   - 如需在表盘底部显示完整文字胶囊而非小圆点，请前往 **手表设置（或 Galaxy Wearable）→ 高级功能 → Now bar → 应用样式 → `SuperIsland2NowBar` → 切换为「图标和文字」**。

---

## 文档导航 & 仓库结构

| 文档 / 目录 | 说明 |
| :--- | :--- |
| **[English README（默认）](../README.md)** | 英文主文档 |
| **[外部联调 5 分钟上手](./tester_quickstart.md)** | 手机 + 手表测试安装、联调确认与反馈清单 |
| **[手机端测试与抓包说明](./phone_guide.md)** | 权限配置、防冻结检查、`RAW_FOCUS` 焦点报文抓包与导出 |
| **[手表端测试与样式说明](./watch_guide.md)** | 无线 ADB 装包、CDM 保活绑定、宽药丸样式切换与日志拉取 |
| **[ColorOS 15/16 流体云逆向与插件架构（2026-12-19）](https://github.com/Aragamiz/SuperIsland2NowBar/blob/feat/coloros-fluid-cloud/docs/coloros_fluid_cloud_2026-12-19.md)** | `feat/coloros-fluid-cloud` 分支：Issue #3 排查、COS 15/16 对比、流式插件 SPI、`ColorOsFluidPlugin v0.2.1-beta`（Timer `-1127/-1014` 保活）与 Beta 包 |
| **[Now Bar 三态 UI 原型与演示](../ui_prototype/README.md)** | 三态 HTML 交互原型、SVG 蓝图与 `live_showcase/*.mp4` 渲染说明 |

<details>
<summary><strong>目录树索引（点击展开）</strong></summary>

```text
SuperIsland2NowBar/
├─ build.ps1                          # 离线编译双端 APK（aapt2 + javac + d8 + zipalign + apksigner）
├─ assets/                            # 项目 Logo 与 README 高清预览图（hero / stages / scenes）
├─ docs/                              # 简体中文 README、快速上手、手机端与手表端完整测试文档
├─ scripts/                           # setup_adb.ps1 一键授权与 CDM 绑定脚本
├─ libs/                              # wear-ongoing / versionedparcelable / collection 编译依赖
├─ phone/                             # 手机端源码、Adaptive Icon 与四语资源
├─ watch/                             # Galaxy Watch 端源码、布局、Adaptive Icon 与四语资源
├─ coloros_probe/                     # [分支] 流式插件 SPI 骨架 & ColorOS 15/16 免 Root 探针 APK
├─ ui_prototype/                      # 20 场景 HTML 原型（nowbar_ui_prototype.html）与 live_showcase/*.mp4
└─ watch_refs/                        # 原厂参考说明（APK 不入库）
```

</details>

---

## 注意事项与免责声明

1. **第三方焦点适配边界**：小米 `miui.focus.param` 为系统私有焦点结构，本应用发出的本地调试示例在手机侧表现为标准通知与蓝牙同步，而**已获小米白名单的真实 App（美团、滴滴、高德、菜鸟、网易云音乐等）**发出的焦点通知可被直接解析并推向手表。
2. **仅作本地跨端研究与个人效率辅助**：不修改系统分区、无需解锁 Bootloader 或刷入 Root/LSPosed，所有通知、媒体封面与规则过滤均在手机端本地处理后通过点对点加密蓝牙通道发送至配对个人手表，无任何第三方云端上传行为。
