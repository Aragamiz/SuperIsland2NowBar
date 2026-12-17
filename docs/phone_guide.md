# SuperIsland2NowBar · 手机端测试与抓包说明（Phone App）

> [!NOTE]
> 本文档对应当前 **测试/实验阶段** 构建包（`phone/` 源码），用于指导在小米 HyperOS 手机上安装、授权、运行双端模拟，以及采集真实第三方超级岛（美团、滴滴、高德、京东、淘宝等）的协议日志。

- **包名**：`io.github.aragamiz.superisland2nowbar.phone`
- **构建产物路径**：`build/out/si2nb-phone.apk`（通过根目录 `build.ps1` 编译生成）
- **依赖环境**：Android 12+（实测 Xiaomi 17 Ultra / HyperOS 4 / Android 17），**免 Root**（首次授权可用 ADB 或 Shizuku）。

---

## 一、安装与必做初始化设置

### 1. 安装 APK
- 若开启了开发者选项「USB 安装」，可直接 `adb install -r --no-incremental build/out/si2nb-phone.apk`。
- 若 HyperOS 拦截 USB 安装（`INSTALL_FAILED_USER_RESTRICTED`），推送到下载目录手动点击安装：
  ```powershell
  adb push .\build\out\si2nb-phone.apk /sdcard/Download/si2nb-phone.apk
  ```

### 2. 一次性授权（ADB 或 Shizuku 终端）
```bash
P=io.github.aragamiz.superisland2nowbar.phone
adb shell pm grant --user 0 $P android.permission.BLUETOOTH_CONNECT
adb shell pm grant --user 0 $P android.permission.POST_NOTIFICATIONS
adb shell appops set --user 0 $P ACCESS_RESTRICTED_SETTINGS allow
adb shell appops set --user 0 $P POST_PROMOTED_NOTIFICATIONS allow
adb shell cmd notification allow_listener $P/$P.SuperIslandListenerService
adb shell dumpsys deviceidle whitelist +$P
```

### 3. 必做：防 HyperOS 息屏冻结（非常关键）
打开手机 **设置 → 应用管理 → SuperIsland2NowBar**：
1. **省电策略** → 设为 **「无限制」**（否则息屏后 HyperOS `ActionExecute: freezeUid` 会冻住 RFCOMM 服务端，导致手表 Ping 不通、无法接收实时更新）。
2. **自启动** → **开启**。

---

## 二、界面功能与测试流程

打开手机端 App，顶部会实时显示 **蓝牙状态**（`Connected: Galaxy Watch8`）、**通知监听状态**（`已连接` / `未授权`）、**Ping 延迟** 以及 **自动转发计数与最近一条记录**：

- **自动转发真实超级岛到手表（默认开启）**：持久化总开关；开启后只要手机出现任意真实超级岛/实况通知即自动转发，且支持开机自启（`BootReceiver`）。
- **20s 模拟 Demo 同时推送到手表**：控制下方 6 个模拟案例是否同步发给手表。
- **📡 蓝牙 Ping 测试**：验证手机 ↔ 手表 RFCOMM 连通与实时 RTT。
- **🔄 同步当前 17u 真实超级岛**：立即扫描当前通知栏所有活跃的 `miui.focus.param` / `PROMOTED_ONGOING` 通知并推送到手表。
- **20 秒双端同步模拟（6 个模板）**：美团外卖（4 节点）、滴滴出行（含车牌号 `京A·D8866`）、高德导航（转向刷新）、京东快递（4 节点+丰巢码）、淘宝/菜鸟（4 节点+驿站码）、时钟 20 秒倒计时。
- **⏹ 停止模拟并清除手机 + 手表测试岛**：一键复位。
- **📄 导出手机端日志 (Download)**：将事件日志复制到 `/sdcard/Download/si2nb_phone.log`，方便直接发给开发者或 AI 分析。

---

## 三、人肉测试真实超级岛 & 采集协议日志（核心任务）

本阶段最重要的是在真实使用场景下收集各家第三方 App 的原始 `miui.focus.param` JSON，以便后续精细化适配字段和图标。

### 测试步骤
1. 确认手机端顶部显示 `Connected: Galaxy Watch8`，且 App 已设为省电「无限制」。
2. 正常使用以下 App 触发真实小米超级岛（无需手动点同步，后台自动监听转发）：
   - **美团外卖 / 饿了么**（下单 → 备餐 → 取餐 → 配送 → 送达）
   - **滴滴出行 / 高德打车**（叫车 → 接单车牌 → 赶来 → 到达）
   - **高德地图 / 百度地图**（导航转向刷新）
   - **京东 / 淘宝 / 菜鸟 / 顺丰**（快递派送与驿站取件码）
   - **系统时钟（秒表 / 倒计时）**、**录音机**、**航旅 / 12306**
3. 观察手表端表盘 Now Bar 胶囊与展开卡片是否同步出现、文案是否截断、进度条/计时器是否正确、订单结束后手表是否自动消失。
4. 测试完成后，打开手机端 App 点击 **「📄 导出手机端日志 (Download)」**，把 `/sdcard/Download/si2nb_phone.log` 发给开发者或 AI（或直接 `adb pull /sdcard/Android/data/io.github.aragamiz.superisland2nowbar.phone/files/si2nb_phone.log`）。

### 日志说明（低功耗设计）
- 仅在发生连接变化、收到超级岛 `RAW_FOCUS`、转发、移除时追加写入，**无定时轮询、无额外唤醒耗电**，单文件上限 256 KB 自动轮转（`si2nb_phone.prev.log`）。
- AI 阅读日志时重点关注 `RAW_FOCUS [<pkg>]: {...}` 与紧随其后的 `Forwarding island [<pkg>]` 对比，即可快速定位漏解析的字段（如特殊场景的 `param_island`、车牌号字段、动态进度节点等）。

---

## 四、ADB 调试广播（供自动化/AI 调试）

```bash
P=io.github.aragamiz.superisland2nowbar.phone
adb shell am broadcast -a $P.PING -n $P/.DebugReceiver
adb shell am broadcast -a $P.SYNC_ALL -n $P/.DebugReceiver
adb shell am broadcast -a $P.CLEAR_TEST -n $P/.DebugReceiver
```
