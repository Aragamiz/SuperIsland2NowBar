# 三星原厂手表端 Now Bar 参考 APK（`watch_refs`）

提取自 Galaxy Watch8（`SM-L330` / One UI 8 Watch / Android 16 API 36 / `BP2A.250325.020.L330ZCS2AZF4`），仅供本地逆向分析三星原厂 Now Bar 胶囊、展开卡片与详情页 UI 规范使用（勿上传至公开 Git 仓库）。

## 已提取清单

| 文件 | 大小 | 对应原厂应用 | 研究重点 |
| :--- | :---: | :--- | :--- |
| `com.samsung.android.watch.stopwatch.apk` | 3.91 MB | 三星秒表 | `nowBarData` Bundle 构造、表盘宽药丸（`cardChronometerRemoteView` / `cardColorStart/End`）、点击展开态与秒表详情页 UI |
| `com.samsung.android.watch.timer.apk` | 5.35 MB | 三星计时器 | 倒计时胶囊、进度环/条与展开卡片布局 |
| `com.samsung.android.wear.voicerecorder.apk` | 5.43 MB | 三星录音机 | 实时状态胶囊、快捷暂停/停止 Action、展开卡片排版 |
| `com.samsung.android.wearable.media.sessions.apk` | 9.19 MB | 媒体控制器 | 媒体播放胶囊与展开卡片按钮交互 |
| `com.samsung.android.wear.shealth.apk` | 98.04 MB | 三星健康 | 运动实况窗（多指标排版、心率/配速实时刷新与详情页 UI） |
| `com.samsung.android.wearable.sysui.apk` | 18.72 MB | `SecClockworkSysUi` | Now Bar 宿主（`ConvertingNowBarData`、`NowBarData`、`WFOverlayNowBarCardView`、`NowBarCardController`），确认第三方 App 可用的全部 `nowBarData` 扩展字段 |

## TODO（后续逆向清单）
- [ ] 反编译 `stopwatch.apk` 与 `timer.apk`，检查原厂是如何向通知注入 `nowBarData` Bundle（`cardColorStart`、`cardColorEnd`、`expandPrimaryInfo`、`expandSecondaryInfo`、`expandRemoteViews` 等）。
- [ ] 核对 `SecClockworkSysUi.apk` 中 `nowBarData` 是否有系统签名/白名单限制，确认第三方 App 能否直接使用渐变底色、双图标与原生展开卡片样式。
- [ ] 参考原厂 `stopwatch` / `voicerecorder` / `shealth` 的详情页与圆屏卡片 UI 规范，重构美化 `IslandDetailActivity` 与 `nowbar_progress_card.xml`。
