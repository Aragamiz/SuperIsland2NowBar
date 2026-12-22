# ColorOS 15 / 16 流体云适配与流式插件架构（2026-12-19）

> **日期**：2026-12-19（独立记录，与 2026-12-18 文档分开）
> **分支**：`feat/coloros-fluid-cloud`
> **关联 Issue**：[#3 · Live Updates are not forwarded on OnePlus 12, and UI rendering issue](https://github.com/Aragamiz/SuperIsland2NowBar/issues/3)
> **状态**：实验性逆向分析 + 免 Root 探针 APK 已就绪，等待真机回传验证（暂未合并至 `main` / 暂未发 Release）

---

## 1. Issue #3 日志与截图排查结论

复核反馈者（OnePlus 12 / ColorOS 16 CN / Galaxy Watch7 SM-L315U / Wear OS 6 / `v0.9.0`）提供的 `si2nb_phone.log`、`si2nb_watch.log` 与截图后，定位到 3 个问题：

1. **Issue 1：时钟实况不转发**
   - `12-18 19:05:12` 时 `NotificationListener` 已连接，但整个手机端日志无任何 `Forwarding island` / `RAW_FOCUS` 输出——原因在于 `SuperIslandParser.isSuperIslandOrLive()` 只检测 `miui.focus.*` 与 Android 原生 `FLAG_PROMOTED_ONGOING` / `shortCriticalText` / `ProgressStyle`，ColorOS 伴生通知被静默丢弃。
   - 同时 `12-19 12:06–12:08` 截图中显示 **「通知监听: 已授权，等待连接」**，说明 ColorOS 后台存在杀掉/延迟重绑 NLS 的可能，后续需结合探针结果补充保活与重绑诊断。
2. **Issue 2：顶部细竖条挤压（已在 `main` `529949c` 修复）**
   - 截图中被压成窄竖条的组件是 `MainActivity` 顶部的版本号胶囊 `verBadge`（与较长标题 `SuperIsland2NowBar` 及右侧状态胶囊同排且未设 `setSingleLine(true)`，导致逐字竖向折行）。
   - 修复方式：将 `verBadge` 移至标题下方并强制单行，标题添加单行省略。
3. **附带发现：手表端 RFCOMM 重连扫描耗时过长（已在 `main` `529949c` 修复）**
   - `si2nb_watch.log` 显示断连后手表遍历了所有已配对蓝牙设备（包括电动车、PC 和两副耳机），耗时近 2 分钟才重新连回 `OnePlus 12`。
   - 修复方式：持久化并优先直连上次成功连接的手机 MAC，同时按 `BluetoothClass` 排除非手机类设备。

---

## 2. ColorOS 15 vs ColorOS 16 流体云 ROM 逆向对比

基于一加 `PJD110` 的 ColorOS 15 (`15.0.0.862`) 与 ColorOS 16 (`16.0.10.501`) 完整包提取分析（涉及 `Clock.apk`、`NewSoundRecorder.apk`、`OplusScreenRecorder.apk`、`UMS.apk`、`SystemUI.apk`、`SystemUIPlugin.apk`、`NotificationCenter.apk`、`oplus-services.jar`、`framework.jar`）：

| 维度 | ColorOS 15（旗舰 / 一加 12） | ColorOS 16（旗舰 / 一加 12） | ColorOS 16（LightOS 轻量版） |
| :--- | :--- | :--- | :--- |
| **流体云本体通道** | 纯潘塔纳尔 **Seedling / UMS** (`SeedlingTool.sendSeedling`) | **仍是** Pantanal Seedling / UMS | `LightOSFluid` (`AlarmLightOSFluid` / `TimerLightOSFluid`) |
| **Android 16 `requestPromotedOngoing`** | 无 | 系统框架已支持，但旗舰版 `Clock` 不走 `LightOSFluid` | 启用（`android.requestPromotedOngoing=true` + `oplus.livealert.capsule` / `card` + `oplusLiveAlertAppConfig`） |
| **`LightOSFluid` 门控条件** | — | 旗舰不满足门控 | `com.oplus.calculator.light_weight_low` **且** `oplus.software.support_lite_livealert`（见 `Clock.apk` 中 `i6.f`） |
| **伴生通知关键字段** | `extras["op_fluid_serviceId"]`（不含 `FLAG_PROMOTED_ONGOING` / `ProgressStyle` / `shortCriticalText`） | **与 COS 15 一致** | 含 `oplus.livealert.*` JSON + `android.requestPromotedOngoing` |
| **自带应用差异** | 时钟、录音机、录屏均走 Seedling + `op_fluid_serviceId` | `OplusScreenRecorder` 新增 `LightOSFluid`；`NewSoundRecorder` 仍为纯 Seedling | — |

### 已知时钟 `op_fluid_serviceId`（COS 15 / 16 完全一致）

| 场景 | 国行 / 常规 | 海外 / EX | Pantanal Action |
| :--- | :--- | :--- | :--- |
| 计时器（Timer） | `268451854` | `268451943` | `pantanal.intent.business.app.system.TIMER` |
| 秒表（Stopwatch） | `268451930` | `268451950` | `pantanal.intent.business.app.system.STOPWATCH` |

> **注意**：时钟前台服务保活通知（channelId = `clock_foreground_service_channel_id`）也会写入 `op_fluid_serviceId`，解析插件必须过滤该纯保活频道，避免误报。

### 系统级通知替换机制

`oplus-services.jar` 中的 `FluidCardReplaceNotificationHelper` 在 `oplus.software.fluid_replace_ntf` 特性开启时，会对命中白名单包（`com.coloros.soundrecorder`、`com.coloros.alarmclock`、`com.oplus.screenrecorder`、`com.android.incallui`、`com.heytap.health`）且携带 `op_fluid_serviceId`（或匹配 `Settings.System["fluid_seeding_notification"]` / `Settings.Global["fluid_seeding_notification_default"]`）的通知返回 `shouldBeReplacedByFluidCard() == true`。

**待真机验证的核心问题**：这些被标记替换的伴生通知，在 ColorOS 16 旗舰机上是否仍会完整派发给第三方 `NotificationListenerService`？

---

## 3. 免 Root / Shizuku 权限边界（基于 `UMS.apk` & `SystemUI.apk` 清单）

| 组件 | Authority / 名称 | `exported` | 权限要求 | 免 Root 可读 |
| :--- | :--- | :--- | :--- | :--- |
| `UMS` `CardDataProvider` | `com.oplus.pantanal.ums.cardService.provider` | `true` | `com.oplus.permission.safe.ASSISTANT` | 否（签名/系统） |
| `UMS` `CardServiceClientProvider` | `...cardservice.provider.CardServiceClientProvider` | `true` | `com.oplus.permission.safe.ASSISTANT` | 否 |
| `UMS` `CardComponentService` | `...CardComponentService` | `true` | `com.oplus.permission.safe.ASSISTANT` | 否 |
| `UMS` `AssistantProvider` | `...AssistantProvider` | `true` | `com.oplus.permission.safe.ASSISTANT` | 否 |
| `UMS` `IntentProvider` | `com.oplus.pantanal.ums.IntentProvider` | `true` | manifest 无声明（写入/注册入口，dex 内含 `checkCallingPermission`） | 待探针实测 |
| `UMS` `CardServiceServerProvider` | `...CardServiceServerProvider` | `true` | manifest 无声明（第三方 SDK 入口） | 待探针实测 |
| `SystemUI` `SeedlingCardProvider` | `com.oplus.card.server.systemui.provider` | `true` | `com.oplus.permission.safe.ASSISTANT` | 否 |
| `SystemUI` `LiveAlertService` | `...livealert.LiveAlertService` | `false` | — | 否 |
| `SystemUI` `NotificationIntentProvider` | `com.oplus.notificationintentprovider` | `true` | `com.oplus.permission.safe.CONNECTIVITY` | 否 |
| 伴生通知（NLS） | `StatusBarNotification` | — | 用户授权通知监听 | **待真机确认是否透传** |

---

## 4. 跨系统流式插件架构（本分支已落地骨架）

为方便后续将 HyperOS、ColorOS、Android 16 原生、OriginOS 等不同系统适配器解耦管理，本分支在 `coloros_probe/src/io/github/aragamiz/superisland2nowbar/plugin/` 落地了轻量级插件 SPI（纯 Android SDK，兼容本项目无 Gradle 的 `build.ps1` 构建方式）：

- **`IslandSourcePlugin`**：统一接口（`getId()` / `getDisplayName()` / `getVersion()` / `getPriority()` / `onLoad(host)` / `onUnload()` / `canHandle(sbn)` / `parse(sbn, appLabel)`）。
- **`PluginHostContext`**：宿主向插件暴露的最小受控上下文（`getAppContext()` / `log()`）。
- **`PluginRegistry`**：线程安全插件注册表，支持：
  - 内置插件加载 `loadPlugin(plugin)`
  - 基于 **`InMemoryDexClassLoader`** 的字节流热加载 `loadFromDexBytes(byte[] dexBytes, String entryClassName)`（`minSdk=31`，免落盘权限麻烦）
  - 热卸载 `unloadPlugin(id)`：调用 `onUnload()` 并释放实例与 `ClassLoader` 引用，**无需重启主 App**
- **`ColorOsFluidPlugin`**：首个按该 SPI 实现的 ColorOS 15/16 流体云适配器（优先级 `100`），覆盖 `oplus.livealert.*`、`android.requestPromotedOngoing`、`FLAG_PROMOTED_ONGOING`、`ProgressStyle` 以及 `op_fluid_serviceId`（排除纯保活频道）。

> 安全规划：后续主 App 若接入远程插件下载，必须强制校验插件签名或 SHA-256，防止任意代码加载。

---

## 5. `coloros_probe` 独立测试探针 APK 使用说明

本分支提供独立、轻量（约 29 KB）、纯免 Root 的探针应用 **`si2nb-coloros-probe.apk`**，用于在一加 12（ColorOS 15/16）上快速验证实况读取能力。

### 本地构建

```powershell
# 仅构建探针 APK -> build/out/si2nb-coloros-probe.apk（不影响 phone/watch 主包）
powershell -ExecutionPolicy Bypass -File .\build.ps1 -ProbeOnly
```

### 真机测试步骤

1. 安装 `si2nb-coloros-probe.apk`，点击 **「1. 授权通知监听」** 并确认顶部状态显示 `已授权 · 已连接 ✓`。
2. 在手机上启动**时钟倒计时 / 秒表 / 录屏 / 录音**（若有美团/滴滴等流体云实况也可一并开启），保持流体云显示。
3. 切回探针 App：
   - 点击 **「2. 抓取当前通知」**（默认仅记录持续通知与流体云候选通知，含完整 `extras` 与 `PLUGIN_MATCH`；如无结果可开启 **「捕获全部通知」** 再抓一次）。
   - 点击 **「3. 探测 UMS/特征」**（免 Root 探测系统包版本、`OplusFeatureConfigManager` 特征位、`Settings` 键值以及 6 个 `UMS` / `SystemUI` ContentProvider 可读性）。
   - 可选：点击 **「卸载 ColorOS 插件 / 加载 ColorOS 插件」** 验证热插拔行为。
4. 点击 **「导出 Download」**，将生成的 `Download/si2nb_coloros_probe_*.txt` 附回 Issue #3。
