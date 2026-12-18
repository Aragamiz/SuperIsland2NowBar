# One UI 8 Watch Now Bar UI 提取规范与岛转发原型参考（`ui_prototype`）

> 基于本地 `watch_refs/` 中从 **Galaxy Watch8（`SM-L330` / One UI 8 Watch / Android 16 API 36 / `BP2A.250325.020.L330ZCS2AZF4`）** 提取的原厂 APK 反编译产物整理，作为 `SuperIsland2NowBar` 手表端卡片（`nowbar_progress_card.xml`）与实况详情页（`IslandDetailActivity`）的视觉与交互重构原型。

## 文件清单

| 文件 | 用途 | 推荐打开方式 |
| :--- | :--- | :--- |
| [`nowbar_ui_prototype.html`](./nowbar_ui_prototype.html) | **可交互 450×450 圆表原型**（支持三态联动点击：表盘胶囊 → 点击展开层 → App 详情页，内置外卖/打车/秒表/录音/计时器多场景，支持「当前实现 vs 目标原型」对比与标注检查） | 任意现代浏览器直接打开（纯本地零外部依赖） |
| [`nowbar_3stage_overview.svg`](./nowbar_3stage_overview.svg) | **三态全局尺寸标注矢量蓝图**（一图看清表盘胶囊、点击展开卡、进入后详情页的 `dp`/`sp`/Hex 参数） | VS Code / 浏览器 / GitHub Markdown 预览 |
| `README.md` | 本文档：原厂三层 UI 结构、精准测量尺寸色值、第三方权限边界与 `SuperIsland2NowBar` 改造蓝图 | Markdown 阅读器 |

---

## 一、三星 Now Bar 三层交互结构总览

在 One UI 8 Watch 上，“从表盘看到实况胶囊 → 点击展开 → 进入详情控制”分为清晰的 **三层（3 Stages）**：

```text
[Stage 1 · 表盘底部药丸]                    [Stage 2 · 点击胶囊后的展开层]                  [Stage 3 · 点击卡片进入的详情页]
WFOverlayNowBarCardView                     ExpandActivity / ExpandView2                     App Detail Activity (全屏圆表)
┌──────────────────────┐     Tap Pill      ┌────────────────────────────┐     Tap Card      ┌────────────────────────────┐
│ [Icon] 6:08 ···      │ ────────────────► │ 半透明黑底模糊 #59000000     │ ────────────────► │ 纯黑 AMOLED 底 #000000      │
│ ───── (64dp stacked) │                   │ 鱼眼缩放 WearableRecycler   │                   │ 顶部 TextClock 当前时间     │
│  ───  (53dp stacked) │                   │ 30dp 大圆角渐变卡片/自定义卡 │                   │ 大字号数字 / 环形/节点视觉区  │
└──────────────────────┘                   └────────────────────────────┘                   │ 底部 58×38dp 双胶囊或圆按钮 │
                                                                                             └────────────────────────────┘
```

> [!IMPORTANT]
> **系统签名限制与第三方 App 实况可用路径（关键实测结论）**：
> 通过核对 `SecClockworkSysUi`（`ConvertingNowBarData.java` 与 `OngoingActivityStreamItem.java`）：
> 1. 第三方 App 通过 `androidx.wear.ongoing.OngoingActivity` 接入 Now Bar 时，系统会将其映射到 `type=1`，填充 `cardIconLeft`、`queIcon`、`cardContents`、`expandViewIcon`、`expandPrimaryInfo`、`expandSecondaryInfo` 与远程计时器视图，但 **不会转发 `cardColorStart/End` 或 `expandViewColorStart/End`**（均默认 `-1`）。
> 2. 在系统 `ExpandView2` 中，`expandColorStart == -1` 时系统会为 `nowbar_expand_general_view` 自动套用默认灰蓝渐层底（`nowbar_expand_view_chunk_background_default_color_gradient` + `#408d8d90` 叠层，`30dp` 圆角）。
> 3. **我们可以完全自主掌控的两块 UI**：
>    - **通知中心自定义卡片 `RemoteViews`（`nowbar_progress_card.xml`）**：可参考原厂 `stopwatch_now_bar_expanded.xml` 的大圆角渐变卡片与双胶囊操作按钮规范；
>    - **点击卡片跳转的 App 详情页（`IslandDetailActivity.java`）**：完全由我们自己的 Wear OS Activity 绘制，可直接 1:1 复刻原厂 `stopwatch_digital` / `timer` / `voicerecorder` 的 One UI 8 Watch 圆表美学。

---

## 二、Stage 1：表盘底部胶囊（Watchface Overlay Pill）

对应 `com.samsung.android.wearable.sysui` 布局：
- `watchface_overlay_nowbar_card_view.xml`
- `watchface_overlay_nowbar_cue_view.xml`
- `non_sec_nowbar_chronometer.xml`

| 元素 | 精准尺寸 / 参数（`sysui/res/values/dimens.xml` & `colors.xml`） |
| :--- | :--- |
| 容器高度 (`overlay2_nowbar`) | `46dp`（距表盘底边 `marginBottom = 9dp`） |
| 主药丸胶囊 | 高度 `28dp`，宽度 `68dp ~ 90dp`，圆角半径 `16dp`，背景实时模糊 `blur_radius = 14dp` |
| 主药丸底色 & 渐变 | 默认灰底 `#66727272`；原厂默认渐变 `#ff8190a8 → #238190a8` |
| 左侧图标 (`card_view_icon`) | `18dp × 18dp`，外边距 `5dp`，前景内边距 `fg_padding = 2dp` |
| 文本 (`card_view_primary_info`) | `13dp`，字体 `sec` 字重 `600`，跑马灯横向滚动，文字区宽 `35dp ~ 60dp` |
| 多岛堆叠底条 (`card_stack_bg`) | 中层宽 `64dp × 6dp`（`#998d9194`，`marginBottom = 6dp`）；底层宽 `53dp × 6dp`（`#66878787`，`marginBottom = 3dp`） |
| 侧边 Cue 提示 | `18dp` 图标或堆叠小圆，支持双击捏合快捷操作提示 `nowbar_cue_quick_action_guide` |

---

## 三、Stage 2：点击胶囊后的展开视图（重点参考）

### 3.1 系统展开弹窗：`ExpandActivity` / `ExpandView2`

对应 `sysui` 类与布局：`expand_root_view.xml`、`expand_view.xml`、`nowbar_expand_general_view.xml`、`nowbar_expand_concise_view.xml`、`ExpandAdapter.java`、`ExpandGeneralViewHolder.java`、`ExpandView2.java`。

1. **全屏背景遮罩**：`blur_bg` 全屏高斯模糊 + `@color/nowbar_expand_view_bg_dim_blur`（`#59000000`，约 35% 黑色压暗）。
2. **列表容器（`WearableRecyclerView` + `Seslw` 鱼眼）**：
   - 左右安全边距：`marginHorizontal = 21dp`
   - 动态上下内边距：随条目数变化（`1` 条 / `2` 条 / `3+` 条使用不同 `paddingVertical` 居中分布）
   - 卡片间距：`marginTopBottom = 4dp`（卡片间总距 `8dp`）
   - 动效：`ExpandViewVi` 弹簧入场 + 鱼眼缩放（中间焦点卡片 100%，上下边缘略微收缩淡出）
3. **展开卡片背景层**：
   - 外层圆角：`30dp`
   - 灰色玻璃层（`nowbar_expand_view_chunk_background_gray.xml`）：`#408d8d90` 叠 `#26000000`
   - 默认渐变层（`nowbar_expand_view_chunk_background_default_color_gradient.xml`）：`315°` 线性渐变 `#cc4b505b → #001c1e23`
   - 原厂应用专属渐变：
     - **计时器 Timer**：`#b63b45b5 → #00353535`（卡片 `#99506bd0 → #007f73ff`）
     - **录音机 VoiceRecorder**：`#cb8a3438 → #002b1516`（卡片 `#99b2454a → #00b2454a`）
     - **媒体 Media Sessions**：使用系统 `nowBarData` 传 `expandPrimaryInfo`（曲名）+ `expandSecondaryInfo`（歌手）+ `expandViewIcon`
4. **卡片内部排版**：
   - **双行通用卡（`nowbar_expand_general_view`）**：最小高 `60dp`，文本区宽 `156dp`
     - 左侧 `icon_container`：`34dp × 34dp`，`marginVertical = 13dp`
     - 主标题 `primary_info`：`16sp`，`sec` 字重 `600`，`#ffffff`（支持跑马灯或内嵌 `remote_chrono_primary`）
     - 副标题 `secondary_info`：`12dp / 12sp`，`sec` 字重 `400`，`#e1e1e1`（或内嵌 `remote_chrono_secondary`）
   - **单行精简卡（`nowbar_expand_concise_view`）**：无副标题且计时器不在第二行时使用，`34dp` 图标 + `18sp` 单行 `sec` 字重 `600` `#ffffff`。
   - **展开卡标准控件尺寸（`sysui/dimens.xml`）**：
     - 进度条：高 `12dp`，`marginHorizontal = 29dp`，`marginTop = 25dp`
     - 文字胶囊按钮：高 `38dp`，单按钮宽 `110dp` / 双按钮各宽 `58dp`（间距 `8dp`），底色 `#4dadadad`
     - 图标按钮：高 `38dp`，色值 `#fafafa`

### 3.2 自定义富展开卡片：`stopwatch_now_bar_expanded.xml`（通知栏 / 富卡片模板）

原厂秒表展示了一个极具代表性的 **对称居中式大圆角控制卡片**，非常适合用来重构我们的 `nowbar_progress_card.xml`：

| 属性 | 原厂实测值（`stopwatch_now_bar_expanded.xml` & `stopwatch_nowbar_background.xml`） |
| :--- | :--- |
| 卡片总尺寸 | `182dp × 132dp`（完美适配 40mm / 44mm 圆屏通知槽） |
| 外框圆角 & 描边 | `corners = 66dp`（极度饱满的胶囊卡）+ 细微高光描边 `0.5dp #1affffff` |
| 背景渐变 | `40°` 线性渐变 `#cc727fff → #e6232335` |
| 顶部标题 | `12dp`，`marginTop = 16dp`，居中 |
| 核心计时/大指标 | `19dp` 粗体纯白，`marginTop = 34dp`（居中视觉重心） |
| 辅助信息行（计次/节点） | `11dp`，`marginTop = 61dp`，居中（无数据时 `INVISIBLE` 占位保持高度稳定） |
| 底部双胶囊操作按钮 | 两个并排按钮：各宽 `58dp × 高 38dp`，间距 `marginStart = 8dp`，`marginTop = 83dp`，圆角胶囊底 `#4dadadad` |

---

## 四、Stage 3：点击卡片后的详情页 UI 规范（对标 `IslandDetailActivity`）

综合反编译 `stopwatch_digital.xml`、`timer_list_running_timer_layout.xml`、`timer_timeview_hms.xml`、`fragment_record.xml`、`layout_time_info_standard.xml` 提取的 One UI 8 Watch 圆屏详情页共性规范：

1. **纯黑 AMOLED 画布**：根容器固定 `#000000`，消除硬边框卡片与默认灰色 Android 按钮的“割裂感”。
2. **圆屏黄金四区纵向布局（适配 450×450 圆形边界）**：
   - **顶部安全区（`top 12dp ~ 42dp`）**：系统当前时间 + 小尺寸 App 源标识（含 `18~24dp` 圆形源 Logo Badge + `#accent` 应用名），两侧收窄避让圆形顶部切角。
   - **标题与摘要区**：主状态大标题（`16~18sp` Weight 600 `#FFFFFF`）+ 短状态标签（如已取餐 / 距您 350m，带主题色微透明胶囊底）。
   - **中央视觉焦点区（Hero Zone）**：
     - 进度/外卖打车类：`10~12dp` 高粗圆角进度条（带 `#accent` 填充与高亮头部）+ **图形化节点轨**（带连线、已达圆点、当前脉冲光标与标签，替代当前简陋的纯文本 emoji/Unicode `buildNodeRail`）；
     - 计时/秒表/倒计时类：超大 `sec-num-fixed` 居中计时读数（`32~40sp`）+ 可选外圈/弧形进度环；
     - 录音/媒体类：主题色光晕 + 动态波形条 / 专辑封底 + 副文本说明。
   - **底部双胶囊操作栏（安全区内）**：采用原厂 `58dp × 38dp` 或对称胶囊按钮组（如 **「置顶刷新 / 同步关闭此实况」** + **「返回表盘 / 跳转原 App（预留）」**），底色半透明磨砂灰 `#33FFFFFF` / 主题警示红 `#38FF5252`，圆角 `19dp`（完全胶囊形）。

---

## 五、`SuperIsland2NowBar` 当前 UI 与目标原型对比

| 位置 | 当前实现（观察自 `watch/` 源码） | 目标重构原型（参考本 `ui_prototype`） |
| :--- | :--- | :--- |
| **通知/展开卡片**<br>`nowbar_progress_card.xml` | 默认紧凑直角列表项（padding `10dp/8dp`）、22dp 图标、6dp 细矩形 `ProgressBar`、底部单行小字 `11sp card_nodes`、无 `30dp/66dp` 胶囊渐变与描边 | 参照 `nowbar_expand_general_view` + `stopwatch_now_bar_expanded`：<br>1. `30dp`（或胶囊型）半透明渐变容器 + `0.5dp #1affffff` 高光描边<br>2. 左侧 `32~34dp` 带圆底衬托的 App 图标<br>3. `15~16sp` 粗体主标题 + `12sp #E1E1E1` 副文本 + 右侧强调色大徽章/倒计时<br>4. `8~10dp` 圆角着色 `ProgressBar` + 可视化节点分段圆点 + `38dp` 高胶囊操作区 |
| **点击进入的详情页**<br>`IslandDetailActivity.java` | `ScrollView` + 居中竖排文本、没有顶部当前时间、没有胶囊标签、14px 窄进度条、底部默认灰色系统 `Button("关闭此实况")` | 参照 One UI 8 Watch 圆屏详情页（支持双风格并存切换）：<br>1. 非滚动优先居中适配圆表安全内框（超长正文才局部滚动）<br>2. 顶部 `TextClock` + 源应用小胶囊徽章<br>3. **方案 A（经典卡片风）**：居中圆角 Hero 卡 + 加粗进度条 / 横向节点线 + 底部双胶囊按钮<br>4. **方案 B（官方环形圆表风）**：贴合 `450×450` 表盘边缘的 `264°` 外圈弧形进度与分布节点圆点 + 居中聚焦大字 + 底部 `58dp` 对称圆形操作按钮 |

---

## 六、两种 UI 风格并存设计说明（圆形环形 vs 经典卡片）与外部参考资料

在真实 Galaxy Watch 8（One UI 8 Watch）体验中：
1. **桌面态（Stage 1）并存**：系统原厂设置本身即提供 **「胶囊条（Pill，默认含图标+简短实时文本，多活动堆叠提示）」** 与 **「仅图标（圆形 Icon-only）」** 两种样式。
2. **点击展开态（Stage 2）**：轻点底部 Now Bar 或双指捏合，先展开实时活动滚动列表查看/切换多项后台任务（手表默认手势未像手机那样左滑切卡，以免冲突）。
3. **详情控制态（Stage 3）并存**：原厂自带功能（计时器、秒表、三星健康、媒体）多采用 **贴合圆形表盘的环形外圈弧线 + 圆形大按钮**，而第三方信息密度较高的外卖/打车节点场景也适合保留 **经典圆角卡片 + 节点时间线**。因此在 `nowbar_ui_prototype.html` 中已实现 **「桌面：胶囊条 / 仅圆形图标」** 与 **「详情：官方环形圆表 UI / 经典卡片 UI」** 双套样式实时切换并存，后续改造 `IslandDetailActivity.java` 时可直接作为「圆表设置 → 界面风格开关」保留给用户自选。

### 外部实测视频与官方设计参考
- [Galaxy Watch 8 Now Bar（Wearholic，14 秒短视频）](http://www.youtube.com/watch?v=xkb2CKJi1ho)：Watch 8 桌面底部 Now Bar 实机操作。
- [Samsung Galaxy Watch 8: How to Manage Now Bar Style（Games & Apps Tutorials，46 秒）](http://www.youtube.com/watch?v=byhV1C2i4NA)：演示切换胶囊条 vs 仅图标样式。
- [Samsung Galaxy Watch Ultra Now Has One UI 8 Watch!（Jimmy is Promo，12 分钟）](http://www.youtube.com/watch?v=kWBT6mdzOFY)：One UI 8 Watch 的 Now Bar 弹出与交互展示。
- [Samsung Members 韩国社区 — One UI Watch 8 实测贴](https://community.samsung.com/kr/conversations/%EC%9B%A8%EC%96%B4%EB%9F%AC%EB%B8%94-%EC%9B%8C%EC%B9%98-%EB%B2%84%EC%A6%88-%EA%B8%B0%ED%83%80/oneui-watch-8-%EC%9B%8C%EC%B9%987%EC%8B%9C%EB%A6%AC%EC%A6%88-oneui-watch-%EB%B2%A0%ED%83%80-%EC%82%B4%ED%8E%B4%EB%B3%B4%EA%B8%B0/r1_34032755)：底部 Now Bar、堆叠提示与设置项对比截图。
- [Android Central — One UI 8 Watch 解包与 Now Bar 预览图](https://www.androidcentral.com/wearables/samsung-galaxy-watch/it-looks-like-samsung-isnt-holding-anything-back-for-one-ui-8-watch-and-im-pumped)：固件提取的 Now Bar 预览图与支持能力说明。
- [Samsung Design — Galaxy Watch 8 系列官方设计解析](https://design.samsung.com/global/contents/galaxy-watch-8/index.html)：One UI 8 Watch 圆形语言与微动效官方设计原则。

---

## 七、全模式实况场景、跨端 UI 对比与 Logo/节点动效规范

1. **四端生态横向对比模式（`📱⌚ 四端生态对比`）**：
   - **小米澎湃 OS 3 超级岛（手机源端）**：挖孔居中包络胶囊（`bigIslandArea` 左右图文 / 定宽数字）+ 下拉展开焦点大卡（`multiProgressInfo` / `highlightInfo` / `chatInfo` / `timerInfo` / `animTextInfo`）；
   - **三星 One UI 7/8 Now Bar（手机对比）**：状态栏实况胶囊 + 锁屏/AOD 底部居中胶囊 + 点击展开半浮层卡；
   - **Android 16/17 原生 Live Updates（谷歌原生）**：状态栏 `shortCriticalText` 芯片 + 通知栏/锁屏默认展开的 `ProgressStyle`（分段 `Segment` + 里程碑 `Point` + 移动 Tracker）/ `CallStyle` / `BigTextStyle`；
   - **Galaxy Watch8 One UI 8 Watch（本项目落地）**：表盘胶囊 / 仅图标 + `ExpandView2` 展开卡 + 圆表全屏详情页（环形 / 经典卡片共存）。
2. **14 种完整实况场景覆盖**：外卖多节点、网约车接驾、实时导航、航班/高铁凭证、取餐/取件码、文件/系统下载（连续进度）、媒体播放控制、语音通话/会议、运动健康监测、倒计时器、秒表正计时（无环）、录音机伪随机波形（无环）、即时聊天 / AI 助手摘要、设备模式 / 120W 闪充。
3. **Logo 双模式切换**：支持 **「提取本地图标（模拟 `PackageManager` 原生图标提取）」** 与 **「强调色 + 首字」** 实时全局切换。
4. **节点对齐与当前状态光晕动效**：
   - 经典卡片节点轨改用等宽 `CSS Grid` 居中锁定圆点与进度轨中心；环形外圈圆点与顶部进度测试滑块实时同步；
   - 当前进行中状态的圆点（环形刻度点、卡片节点点、状态胶囊圆点 `.status-pulse-dot`）均采用 **主题强调色圆芯 + 半透明白外环 + 缓缓向外扩散的波纹光晕动效**（`dotRipple` / `svgDotRipple`）。
