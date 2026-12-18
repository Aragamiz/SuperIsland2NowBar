# 外部联调与人肉测试快速上手

> [!WARNING]
> **项目当前仍处于测试与原型验证阶段（Testing / WIP）**：功能与解析逻辑尚在持续调整中，测试期间如遇到断连、卡片样式错位或特定 App 超级岛未能识别，欢迎导出日志协助排查。

本文档用于指导在 **非 Root 小米手机 + Samsung Galaxy Watch（One UI 8 Watch / Wear OS）** 上快速安装双端测试包、跑通蓝牙链路并收集真实第三方超级岛原始日志。

---

## 快速上手（约 5 分钟）

### 1. 准备 APK
先在仓库根目录运行构建脚本生成最新双端测试包：
```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1
```
产物位于 `build/out/si2nb-phone.apk` 与 `build/out/si2nb-watch.apk`。

### 2. 直接安装 APK 与初次引导（免脚本）或一键脚本
- **直接安装 APK（推荐普通用户）**：
  1. 手机端安装 `si2nb-phone.apk` 后首次打开会弹出 **「初次使用与手表 Wi-Fi ADB 安装引导」**（也可随时在主页点击 **「📖 手表 Wi-Fi ADB 安装向导」** 重开）。
  2. 点击 **「🔐 申请附近设备与通知权限」** 授出蓝牙/通知权限，再点击右上角 **「授权通知监听 ↗」** 开启系统通知访问权限。
  3. 按引导在手表开启 **`开发者选项 → ADB 调试 → 通过 Wi-Fi 调试`**，通过电脑 `adb pair/connect + adb install -r si2nb-watch.apk` 或手机端 Wear Installer 2 / Bugjaeger 安装手表端 APK。
  4. 手表端打开 **SI2NowBar**，点击 **「🔐 申请附近设备与通知权限」**（手表 CDM 关联仍可按原流程或通过下方脚本完成）。

连接手机 USB 调试与手表无线 ADB 后，也可直接运行辅助脚本一键安装并授权：
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup_adb.ps1 `
  -PhoneSerial <phone_adb_serial> `
  -WatchSerial <watch_ip>:<port> `
  -PhoneBtMac <phone_bt_mac>
```
或参考分端详细说明手动执行：
- 手机端详细配置与抓包：[phone_guide.md](./phone_guide.md)
- 手表端保活与实况窗样式配置：[watch_guide.md](./watch_guide.md)

### 3. 必做的两项系统设置
1. **手机端防息屏冻结**：`设置 → 应用管理 → SuperIsland2NowBar → 省电策略设为「无限制」+ 开启「自启动」`。
2. **手表端切换宽药丸样式**：`手表设置（或 Galaxy Wearable）→ 高级功能 → Now bar（实况窗）→ 应用样式 → SI2NowBar → 切换为「图标和文字」`。

### 4. 连通性验证与真实超级岛测试
1. 打开手机端 App，确认顶部显示 `通知监听: 已连接`，且「自动转发真实超级岛到手表」处于开启状态。
2. 点击 **「📡 蓝牙 Ping 测试」**，出现 `Connected` 与 `最近延迟` 即说明蓝牙 RFCOMM 通道已打通。
3. 可先点击 **美团外卖 / 滴滴出行 / 高德导航 / 京东 / 淘宝 / 时钟** 跑一轮 20 秒双端模拟，确认表盘胶囊、展开进度条与「关闭」按钮正常。
4. 随后保持后台挂机，正常使用真实 App（美团、饿了么、滴滴、高德、京东、淘宝/菜鸟、系统时钟/录音机等）触发小米超级岛，观察手表端同步与自动销毁情况。

---

## 如何导出日志反馈

- **手机端日志（核心，包含完整 `RAW_FOCUS` JSON）**：
  - 在手机端 App 底部点击 **「📄 导出手机端日志 (Download)」**，将 `/sdcard/Download/si2nb_phone.log` 发回即可。
  - 或通过 ADB 拉取：
    ```bash
    adb pull /sdcard/Android/data/io.github.aragamiz.superisland2nowbar.phone/files/si2nb_phone.log .
    ```
- **手表端日志（排查断连或 Now Bar 渲染异常时附带）**：
  ```bash
  adb -s <watch_ip>:<port> pull /sdcard/Android/data/io.github.aragamiz.superisland2nowbar.watch/files/si2nb_watch.log .
  ```
- **反馈建议附带信息**：手机机型与 HyperOS 版本、手表型号与系统版本、触发超级岛的 App 名称、表盘/展开卡片实拍图、以及 `si2nb_phone.log`。
