# SuperIsland2NowBar

> [!WARNING]
> **🚧 项目状态：仍处于测试与原型验证阶段（Testing / Work in Progress）**
>
> 双端核心通信与实况转发链路已初步跑通，但各第三方 App 的小米超级岛字段适配、断线重连退避、手表端卡片/详情页视觉以及低功耗表现仍在持续测试与迭代中，**暂不建议作为稳定日常主力工具依赖**。

将 **小米 HyperOS 超级岛（焦点通知 `miui.focus.param`）与 Android Live Updates**，在 **双端免 Root** 的前提下通过蓝牙 RFCOMM 实时转发到 **Samsung Galaxy Watch（One UI 8 Watch Now Bar 实况窗）**。

---

## 一、核心特性与当前实现情况

- **双端免 Root（不依赖国行 GMS Wear Data Layer）**：
  - 手机端：`NotificationListenerService` + 蓝牙 RFCOMM 服务端，直接监听 HyperOS 焦点通知与 Android `ProgressStyle` / `PROMOTED_ONGOING`，提取源应用 48×48 Logo、文本、进度与计时信息并推送到手表。
  - 手表端：`CompanionDeviceService`（CDM 无常驻通知静默保活）+ 蓝牙 RFCOMM 客户端 + `OngoingActivity` / `RemoteViews`，以原生 Now Bar 形式渲染在表盘与通知抽屉。
- **支持数据类型**：
  - 连续进度（`progressInfo`）：表盘胶囊显示短文本 + 百分比，展开卡片渲染着色 `ProgressBar`；
  - 多节点分段进度（`multiProgressInfo`，`0..4` 节点）：展开卡片渲染着色进度条 + 多节点轨迹；
  - 正计时 / 倒计时（`timerInfo`）：使用 `phoneNowMs` 消除手机与手表时钟差，由手表 `StopwatchPart` / `TimerPart` 本地跳秒，避免每秒蓝牙唤醒；
  - 通知关闭联动：手机端超级岛移除时自动销毁手表 Now Bar；手表端手动点「关闭」会回传 `island_dismiss`。
- **内置双端模拟 & 低功耗事件日志**：
  - 手机端内置美团外卖、滴滴出行、高德导航、京东快递、淘宝/菜鸟、时钟倒计时等 20s 双端同步模拟与一键日志导出；
  - 手表端内置原生 Wear OS / 三星 Now Bar 样式 QA 面板。

### 测试验证环境

| 端 | 实测设备与系统 | 当前包名与版本 |
| :--- | :--- | :--- |
| 手机端 | Xiaomi 17 Ultra（HyperOS 4 / Android 17）、Xiaomi MIX Flip 2 | `io.github.aragamiz.superisland2nowbar.phone`（`v0.1.0`） |
| 手表端 | Samsung Galaxy Watch8（`SM-L330` / One UI 8 Watch / Android 16 API 36） | `io.github.aragamiz.superisland2nowbar.watch`（`v0.2.0`） |

---

## 二、目录结构

```text
SuperIsland2NowBar/
├─ build.ps1                    # 一键离线编译双端 APK（aapt2 + javac + d8 + zipalign + apksigner）
├─ README.md                    # 项目总览、架构说明与构建指引
├─ .gitignore                   # 忽略 build/、*.apk、签名文件、logs 与 watch_refs/*.apk
├─ docs/
│  ├─ tester_quickstart.md      # 外部测试与真机联调 5 分钟快速上手指南
│  ├─ phone_guide.md            # 手机端安装、HyperOS 防冻结设置、抓包与日志导出说明
│  └─ watch_guide.md            # 手表端安装、CDM 无通知保活与 Now Bar 宽药丸样式设置
├─ scripts/
│  └─ setup_adb.ps1             # Windows PowerShell ADB 一键装包、授权与 CDM 绑定脚本
├─ libs/                        # 手表端编译依赖（collection / versionedparcelable / wear-ongoing）
├─ phone/                       # 小米手机端 Android 源码与清单
├─ ui_prototype/                # 三星 One UI 8 Watch Now Bar UI 提取规范与可视化原型（HTML + SVG）
├─ watch/                       # Galaxy Watch 手表端 Wear OS 源码、布局与清单
└─ watch_refs/                  # 本地逆向参考用三星原厂手表 APK 说明（.apk 本身不入库）
```

---

## 三、文档导航

| 文档 | 说明 |
| :--- | :--- |
| **[外部联调快速上手](./docs/tester_quickstart.md)** | 5 分钟跑通手机端 + 手表端测试与日志反馈流程 |
| **[手机端测试与抓包说明](./docs/phone_guide.md)** | 权限授予、HyperOS 省电策略「无限制」、真实第三方超级岛测试与 `RAW_FOCUS` 日志导出 |
| **[手表端测试与样式说明](./docs/watch_guide.md)** | 手表端安装、CDM 无通知保活、切换「图标和文字」宽药丸样式、原生 QA 与日志拉取 |
| **[Now Bar 三态 UI 原型](./ui_prototype/README.md)** | 三星原厂表盘胶囊 → 点击展开 (`ExpandView2`) → 详情页 (`IslandDetailActivity`) 尺寸色值提取、SVG 蓝图与交互 HTML 原型 |
| **[原厂手表参考规范](./watch_refs/README.md)** | Galaxy Watch 原厂应用 Now Bar 逆向分析规划（`.apk` 仅本地保留，不上传仓库） |

---

## 四、系统架构与通信协议

```text
[小米手机 · HyperOS 4 · 免 Root]
  ├─ SuperIslandListenerService (NotificationListenerService)
  │    ├─ 捕获 HyperOS 焦点通知 extras["miui.focus.param"] (param_v2 / param_island / progressInfo / multiProgressInfo / timerInfo)
  │    ├─ 捕获 Android 16/17 原生 PROMOTED_ONGOING / Notification.ProgressStyle
  │    ├─ 提取源应用图标 (48x48 PNG Base64 -> iconB64)
  │    └─ 签名去重 + 1500ms 突发节流 + phoneNowMs 时钟偏移基准
  ├─ FileLogger (事件驱动低功耗日志，零轮询，上限 256 KB 轮转，支持一键导出至 Download)
  └─ RfcommServerService (蓝牙 RFCOMM 服务端，UUID 安全/非安全双监听，4 字节大端长度前缀 UTF-8 JSON)
          │  (Watch 主动向外拨号连接，不依赖国行 GMS)
          ▼
[Galaxy Watch · One UI 8 Watch · 免 Root]
  ├─ LinkPresenceService (Wear OS CompanionDeviceService，无常驻通知静默保活)
  ├─ RfcommClientService (静默守护线程，自动重连已配对手机，双向 JSON 帧)
  ├─ FileLogger (事件驱动低功耗日志，上限 128 KB 轮转)
  └─ NowBarPublisher + OngoingBridgeHelper
       ├─ 写入 android.wearable.ongoingactivities.EXTENSIONS (VersionedParcelable)
       ├─ 展开卡片挂载 RemoteViews (nowbar_progress_card.xml：Logo + 着色进度条 + 多节点轨)
       ├─ 通知栏直接提供「关闭」Action 按钮（回传 island_dismiss 同步停止手机端模拟）
       └─ 点击跳转独立 IslandDetailActivity
```

### 双向 JSON 帧协议（`[int32 big-endian len][UTF-8 JSON]`）
- **Phone → Watch**：
  - `{"type":"ping","ts":<ms>}`
  - `{"type":"island_post","key":"...","pkg":"...","app":"...","title":"...","text":"...","shortText":"...","progress":68,"progressMax":100,"progressPoints":4,"progressType":"continuous|multi_node|indeterminate|none","colorReach":"#FFD100","iconB64":"...","timerMode":0|1|-1,"timerWallMs":<ms>,"phoneNowMs":<ms>,"category":"..."}`
  - `{"type":"island_remove","key":"..."}`
  - `{"type":"island_clear_all"}`
- **Watch → Phone**：
  - `{"type":"pong","ts":<origTs>,"watchTs":<ms>}`
  - `{"type":"island_dismiss","key":"..."}`

---

## 五、已知限制与踩坑说明

1. **三星手表需手动开启宽药丸样式**：
   - One UI 8 Watch 对第三方 App 默认仅显示表盘小圆图标（`isIconText=false`）。请前往 **手表设置（或 Galaxy Wearable）→ 高级功能 → Now bar → 应用样式 → `SI2NowBar` → 切换为「图标和文字」**。
   - 表盘未展开胶囊原生仅支持 `[图标 + 短文本 / Chronometer]`，进度条和多节点轨展示在展开后的通知卡片中。
2. **HyperOS 息屏断连问题**：
   - 手机端必须在 **设置 → 应用管理 → SuperIsland2NowBar** 中将 **省电策略设为「无限制」** 并 **开启「自启动」**，否则息屏后容易被 HyperOS 墓碑机制冻结导致蓝牙服务端断连。
3. **测试包发出的自定义超级岛不会在手机顶栏弹出小米样式**：
   - 小米私有 `miui.focus.param` 白名单需要应用侧向小米报备；因此本 App 的 20s 模拟模板在手机端表现为普通测试通知 + 蓝牙推给手表，而**手机上已获白名单的真实第三方 App（美团、滴滴、高德、京东、淘宝、系统时钟等）发出的超级岛均可被 `NotificationListenerService` 完整读取并转发**。

---

## 六、离线编译与部署

本项目不依赖 Gradle，使用 JDK 17 + Android `build-tools`（`aapt2`、`d8`、`zipalign`、`apksigner`）即可离线编译。

1. 准备包含工具链的目录（需含 `bin/javac.exe`、`android-all.jar`、`framework-res.apk`、`build-tools/`、`flipclock.keystore`），设置环境变量 `$env:SI2NB_TOOLS`（或 `$env:FLIPCLOCK_TOOLS`；若本机位于关联目录 `G:\work\code\mixflip_tool\04_工具链\tools` 可自动识别）。
2. 执行编译：

```powershell
# 编译双端最新 APK -> build/out/si2nb-phone.apk & build/out/si2nb-watch.apk
powershell -ExecutionPolicy Bypass -File .\build.ps1

# 仅编译手机端或手表端
powershell -ExecutionPolicy Bypass -File .\build.ps1 -PhoneOnly
powershell -ExecutionPolicy Bypass -File .\build.ps1 -WatchOnly

# 编译并安装到指定设备（需先连上 ADB）
powershell -ExecutionPolicy Bypass -File .\build.ps1 -Install -PhoneSerial <phone_serial> -WatchSerial <watch_ip:port>
```

也可在编译完成后使用一键授权脚本完成权限与手表 CDM 保活绑定：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup_adb.ps1 -PhoneSerial <phone_serial> -WatchSerial <watch_ip:port> -PhoneBtMac <phone_bt_mac>
```

---

## 七、后续计划（TODO）

- [ ] **真实第三方超级岛字段深度适配**：收集更多美团、饿了么、滴滴、高德、京东、淘宝、12306 等 `RAW_FOCUS` 日志，补全车牌号、取件码、导航转向图标与多阶段节点映射。
- [ ] **参考三星原厂 Now Bar 样本优化 UI**：基于 `watch_refs/` 中提取的原厂应用特征，完善渐变色、展开卡片布局与 `IslandDetailActivity` 详情页交互。
- [ ] **蓝牙重连与保活调优**：缩短 RFCOMM 断线退避上限并评估轻量心跳策略，进一步验证长时间挂机稳定性。
- [ ] **小米真实闹钟修复联动**：评估在免 Root 桥接侧补充读取 `Settings.Global["next_alarm_clock_long"]`，解决 HyperOS 时钟提前 1 小时/15 分钟注册系统闹钟导致的误报问题。
- [ ] **GitHub 软件更新检测**：在手机端（及可选手表端）增加针对 [Aragamiz/SuperIsland2NowBar Releases](https://github.com/Aragamiz/SuperIsland2NowBar/releases) 的版本更新检测与升级引导（当前双端尚未声明 `INTERNET` 权限，后续可按需接入最小只读请求做版本比对与 APK 下载引导）。
