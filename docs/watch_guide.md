# SuperIsland2NowBar · 手表端测试与样式说明（Watch App）

> [!NOTE]
> 本文档对应当前 **测试/实验阶段** 构建包（`watch/` 源码），用于指导在 Samsung Galaxy Watch（One UI 8 Watch / Wear OS）上安装、配置无通知保活、开启三星宽药丸 Now Bar 样式，以及进行样式 QA 与日志采集。

- **包名**：`io.github.aragamiz.superisland2nowbar.watch`
- **构建产物路径**：`build/out/si2nb-watch.apk`（通过根目录 `build.ps1` 编译生成）
- **实测设备**：Samsung Galaxy Watch8（`SM-L330` / 国行 CHC / One UI 8 Watch / Android 16 API 36），**免 Root**。

---

## 一、安装与无通知静默保活配置

### 1. 安装并授权（无线 ADB）
```bash
W=io.github.aragamiz.superisland2nowbar.watch
adb connect <watch_ip>:<port>
adb -s <watch_ip>:<port> install -r --no-incremental build/out/si2nb-watch.apk
adb -s <watch_ip>:<port> shell pm grant $W android.permission.BLUETOOTH_CONNECT
adb -s <watch_ip>:<port> shell pm grant $W android.permission.POST_NOTIFICATIONS
adb -s <watch_ip>:<port> shell dumpsys deviceidle whitelist +$W
```

### 2. 开启无通知静默保活（Companion Device Manager）
绑定手机蓝牙 MAC 后，手表端启动时会自动调用 `CompanionDeviceManager.startObservingDevicePresence(mac)`（需 `REQUEST_OBSERVE_COMPANION_DEVICE_PRESENCE` 权限），Wear OS 系统即正式以 `SYSTEM_ALLOW_LISTED` 级别 bind `LinkPresenceService` 保活进程，**通知栏零常驻「SI2NowBar Link」通知，且退后台/息屏永不触发 Android 16 缓存冻结**：
```bash
# <phone_bt_mac> 可通过手机设置或手表 dumpsys bluetooth_manager 查看（例如 aa:bb:cc:dd:ee:ff）
adb -s <watch_ip>:<port> shell cmd companiondevice associate 0 $W <phone_bt_mac>
adb -s <watch_ip>:<port> shell dumpsys deviceidle whitelist +$W
adb -s <watch_ip>:<port> shell am broadcast -a $W.START_LINK -n $W/.DebugReceiver -f 0x20
```
验证绑定与系统服务保活状态：
```bash
adb -s <watch_ip>:<port> shell cmd companiondevice list 0
adb -s <watch_ip>:<port> shell "dumpsys activity services $W | grep -E 'LinkPresenceService|SYSTEM_ALLOW_LISTED'"
```

---

## 二、必做：切换三星宽药丸实况窗样式（「图标和文字」）

三星 One UI 8 Watch 对第三方 App 默认 `isIconText=false`（表盘底部仅显示一个小圆图标，看起来像原生 Wear OS Ongoing 图标）。请务必切换一次样式：

- 路径：**手表设置**（或手机 `Galaxy Wearable → 手表设置`）→ **高级功能** → **Now bar（实况窗）** → **样式 / 应用设置** → 找到 **`SI2NowBar`** → 切换为 **「图标和文字」**。
- 切换后即可呈现与三星自带秒表/运动一致的 **表盘底部宽药丸胶囊**，同时支持多条超级岛自动堆叠切换。

---

## 三、交互与关闭机制说明

1. **表盘胶囊**：显示 `[应用 Logo + 短文本 / 本地跳秒计时器]`；进度类任务会自动追加紧凑百分比（如 `距您 300m 68%`）。
2. **展开卡片**：点击胶囊展开三星实况卡片，显示带 Logo 的着色进度条与多节点轨（`● ━━ ● ━━ ● ── ○`），并在通知操作栏提供 **「关闭」** 按钮。
3. **点击进入详情页**：点击会打开独立的 `IslandDetailActivity`（不再误跳进 QA 测试列表），展示完整信息与「关闭此实况」按钮。
4. **如何关闭一条实况**：
   - **真实场景（推荐）**：手机端订单结束或划掉通知后，手表端会 **自动消失**。
   - **手表手动关闭**：可在展开通知/通知栏直接点 **「关闭」**，或在详情页点 **「关闭此实况」**；手表会立即移除本地 Now Bar 并回传 `island_dismiss` 给手机（若手机正在跑 20 秒模拟，也会同步停止，不会再弹出）。

---

## 四、手表端原生样式 QA 工具（`MainActivity`）

直接从手表应用列表打开 **`SI2NowBar`**，内置两类测试入口（无需连手机即可独立 QA）：
- **原生 Wear OS / 三星样式（无转译，`rawNative=true`）**：`TextPart`、`StopwatchPart`、`TimerPart`、原生 `setProgress(65%)`、原生不定长进度、`BigTextStyle`、以及 `NAVIGATION` / `TRANSPORT` / `CALL` / `ALARM` 不同优先级类别。
- **自定义 RemoteViews 对照组**：带 4 节点进度轨的美团外卖卡片、多岛堆叠、一键清除全部测试岛。

---

## 五、日志拉取与 ADB 调试（供人类与 AI 排查）

### 1. 拉取低功耗事件日志
手表端采用事件驱动 `FileLogger`（零轮询、上限 128 KB 自动轮转），记录连接状态、收包与 Now Bar 发布/移除：
```bash
adb -s <watch_ip>:<port> pull /sdcard/Android/data/io.github.aragamiz.superisland2nowbar.watch/files/si2nb_watch.log .
```

### 2. 查看三星原生 Now Bar 仓库状态
```bash
adb -s <watch_ip>:<port> shell "dumpsys activity service com.samsung.android.wearable.sysui | grep -A 20 'NowBarModule'"
```
重点检查：`NowBarRepository size:=N`、`cardContents`、`pkg=io.github.aragamiz.superisland2nowbar.watch isIconText=true isEnabled=true`。

### 3. ADB 触发本地预设测试
```bash
W=io.github.aragamiz.superisland2nowbar.watch
adb -s <watch_ip>:<port> shell am broadcast -a $W.TEST_NOWBAR -n $W/.DebugReceiver --es preset multi_node
adb -s <watch_ip>:<port> shell am broadcast -a $W.CLEAR_NOWBAR -n $W/.DebugReceiver
```
