package io.github.aragamiz.superisland2nowbar.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int C_BG = 0xFF0A0E17;
    private static final int C_CARD = 0xFF131B29;
    private static final int C_CARD_BORDER = 0xFF223047;
    private static final int C_SUB = 0xFF94A3B8;
    private static final int C_ACCENT = 0xFF3B82F6;
    private static final int C_GREEN = 0xFF22C55E;
    private static final int C_AMBER = 0xFFF59E0B;
    private static final int C_SURFACE_ALT = 0xFF1B2537;

    private TextView statusTitleView;
    private TextView statusSubView;
    private View statusDot;
    private TextView nlsPermBtn;
    private TextView logoExtBtn;
    private TextView logoMonoBtn;
    private TextView chatSummaryView;
    private TextView chatModeKeywordBtn;
    private TextView chatModeAllBtn;
    private Switch chatTimeSwitch;
    private TextView debugHeaderToggle;
    private LinearLayout debugBody;
    private Switch pushWatchSwitch;
    private boolean debugExpanded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(C_BG);
        getWindow().setNavigationBarColor(C_BG);
        startForegroundService(new Intent(this, RfcommServerService.class));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(C_BG);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(22), dp(16), dp(36));

        buildHeader(root);
        buildConnectionCard(root);
        buildGeneralAndLogoCard(root);
        buildChatRuleCard(root);
        buildDebugCard(root);
        buildUpdateAndAboutCard(root);

        scroll.addView(root);
        setContentView(scroll);
        refresh();
    }

    private void buildHeader(LinearLayout root) {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(4), 0, dp(4), dp(14));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("SuperIsland2NowBar");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        titleRow.addView(title);

        TextView verBadge = new TextView(this);
        verBadge.setText("v" + GitHubUpdater.getCurrentVersion(this));
        verBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        verBadge.setTypeface(Typeface.DEFAULT_BOLD);
        verBadge.setTextColor(0xFF93C5FD);
        verBadge.setPadding(dp(8), dp(2), dp(8), dp(2));
        verBadge.setBackground(roundBg(0x283B82F6, 0x553B82F6, dp(99)));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.leftMargin = dp(8);
        verBadge.setLayoutParams(vlp);
        titleRow.addView(verBadge);
        left.addView(titleRow);

        TextView sub = new TextView(this);
        sub.setText("非 Root 超级岛 / 即时聊天规则 → Galaxy Watch8 Now Bar");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setTextColor(C_SUB);
        sub.setPadding(0, dp(3), 0, 0);
        left.addView(sub);
        top.addView(left);

        nlsPermBtn = new TextView(this);
        nlsPermBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        nlsPermBtn.setTypeface(Typeface.DEFAULT_BOLD);
        nlsPermBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        nlsPermBtn.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        top.addView(nlsPermBtn);

        root.addView(top);
    }

    private void buildConnectionCard(LinearLayout root) {
        LinearLayout card = makeCard();
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        statusDot = new View(this);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(10), dp(10));
        dlp.rightMargin = dp(8);
        statusDot.setLayoutParams(dlp);
        row.addView(statusDot);

        statusTitleView = new TextView(this);
        statusTitleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        statusTitleView.setTypeface(Typeface.DEFAULT_BOLD);
        statusTitleView.setTextColor(Color.WHITE);
        row.addView(statusTitleView);
        card.addView(row);

        statusSubView = new TextView(this);
        statusSubView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        statusSubView.setTextColor(C_SUB);
        statusSubView.setPadding(0, dp(6), 0, dp(12));
        card.addView(statusSubView);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(makeActionBtn("🔄 立即同步手表", true, () -> {
            SuperIslandListenerService.syncAllToWatch();
            toast("已触发同步到手表");
        }), rowWeightLp(0, dp(6)));

        btns.addView(makeActionBtn("📡 蓝牙 Ping", false, () -> {
            try {
                JSONObject obj = new JSONObject();
                obj.put("type", "ping");
                obj.put("ts", System.currentTimeMillis());
                RfcommServerService.sendJson(obj);
                toast("已发送 Ping");
            } catch (Exception ignored) {}
        }), rowWeightLp(dp(6), 0));

        card.addView(btns);
        root.addView(card);
    }

    private void buildGeneralAndLogoCard(LinearLayout root) {
        LinearLayout card = makeCard();
        card.addView(sectionHeader("基础转发与图标外观"));

        Switch autoSwitch = makeSwitchRow(card, "自动转发原厂超级岛 & Live Updates",
                "涵盖外卖、打车、导航、计时器、录音、Android 16/17 实况通知",
                SuperIslandListenerService.isAutoForwardEnabled(this), (btn, checked) -> {
                    SuperIslandListenerService.setAutoForwardEnabled(this, checked);
                    toast(checked ? "已开启自动转发" : "已暂停自动转发");
                    refresh();
                });
        autoSwitch.setEnabled(true);

        TextView logoLbl = new TextView(this);
        logoLbl.setText("手表端 App Logo 渲染方式");
        logoLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        logoLbl.setTextColor(0xFFE2E8F0);
        logoLbl.setPadding(0, dp(10), 0, dp(6));
        card.addView(logoLbl);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.setBackground(roundBg(0xFF0B101B, C_CARD_BORDER, dp(99)));

        logoExtBtn = makeSegBtn("🖼 提取本地图标", () -> {
            ChatIslandRuleEngine.setLogoMode(this, "extracted");
            toast("Logo 已切换为：提取本地图标");
            SuperIslandListenerService.syncAllToWatch();
            refresh();
        });
        logoMonoBtn = makeSegBtn("🅰 强调色 + 首字", () -> {
            ChatIslandRuleEngine.setLogoMode(this, "monogram");
            toast("Logo 已切换为：强调色 + 首字");
            SuperIslandListenerService.syncAllToWatch();
            refresh();
        });
        seg.addView(logoExtBtn, rowWeightLp(0, dp(2)));
        seg.addView(logoMonoBtn, rowWeightLp(dp(2), 0));
        card.addView(seg);

        root.addView(card);
    }

    private void buildChatRuleCard(LinearLayout root) {
        LinearLayout card = makeCard();
        card.addView(sectionHeader("即时聊天通知 → 手表实况岛 (免 Root)"));

        chatSummaryView = new TextView(this);
        chatSummaryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        chatSummaryView.setTextColor(0xFF7DD3FC);
        chatSummaryView.setPadding(0, 0, 0, dp(6));
        card.addView(chatSummaryView);

        makeSwitchRow(card, "启用聊天软件通知转手表岛",
                "非 Root 环境下截取指定 IM 通知并转为手表 Now Bar",
                ChatIslandRuleEngine.isChatEnabled(this), (btn, checked) -> {
                    ChatIslandRuleEngine.setChatEnabled(this, checked);
                    refresh();
                });

        TextView modeLbl = new TextView(this);
        modeLbl.setText("转换过滤模式（白名单与排除黑名单双策略共存）");
        modeLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        modeLbl.setTextColor(0xFFE2E8F0);
        modeLbl.setPadding(0, dp(10), 0, dp(6));
        card.addView(modeLbl);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.setBackground(roundBg(0xFF0B101B, C_CARD_BORDER, dp(99)));
        chatModeKeywordBtn = makeSegBtn("关键词 / 时间规则", () -> {
            ChatIslandRuleEngine.setChatMode(this, ChatIslandRuleEngine.MODE_KEYWORD);
            refresh();
        });
        chatModeAllBtn = makeSegBtn("全部消息转换", () -> {
            ChatIslandRuleEngine.setChatMode(this, ChatIslandRuleEngine.MODE_ALL);
            refresh();
        });
        seg.addView(chatModeKeywordBtn, rowWeightLp(0, dp(2)));
        seg.addView(chatModeAllBtn, rowWeightLp(dp(2), 0));
        card.addView(seg);

        chatTimeSwitch = makeSwitchRow(card, "🌐 全球化带时间消息自动转",
                "匹配 14:30 / 3pm / 8点半 / 今天 / 明天 / tomorrow / 明日 / 내일 等",
                ChatIslandRuleEngine.isMatchTimeEnabled(this), (btn, checked) -> {
                    ChatIslandRuleEngine.setMatchTimeEnabled(this, checked);
                    refresh();
                });

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setPadding(0, dp(10), 0, 0);
        row1.addView(makeActionBtn("✏️ 命中关键词", false, this::showKeywordConfigDialog), rowWeightLp(0, dp(6)));
        row1.addView(makeActionBtn("🚫 排除词(不转)", false, this::showExcludeConfigDialog), rowWeightLp(dp(6), 0));
        card.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(8), 0, 0);
        row2.addView(makeActionBtn("📱 目标聊天软件", false, this::showTargetAppsDialog), rowWeightLp(0, dp(6)));
        row2.addView(makeActionBtn("⏳ 自动消隐时长", false, this::showExpireDialog), rowWeightLp(dp(6), 0));
        card.addView(row2);

        root.addView(card);
    }

    private void buildDebugCard(LinearLayout root) {
        LinearLayout card = makeCard();
        debugHeaderToggle = new TextView(this);
        debugHeaderToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        debugHeaderToggle.setTypeface(Typeface.DEFAULT_BOLD);
        debugHeaderToggle.setTextColor(0xFFF8FAFC);
        debugHeaderToggle.setPadding(0, dp(2), 0, dp(2));
        debugHeaderToggle.setOnClickListener(v -> {
            debugExpanded = !debugExpanded;
            updateDebugVisibility();
        });
        card.addView(debugHeaderToggle);

        debugBody = new LinearLayout(this);
        debugBody.setOrientation(LinearLayout.VERTICAL);
        debugBody.setPadding(0, dp(10), 0, 0);

        pushWatchSwitch = makeSwitchRow(debugBody, "Demo 模拟同时推送到手表",
                "关闭则仅在手机端触发系统实时通知", true, null);

        addDebugDemoBtn(debugBody, "🍔 美团外卖 · 20s 模拟", () -> startSim("meituan"));
        addDebugDemoBtn(debugBody, "🚕 滴滴出行 · 20s 模拟", () -> startSim("didi"));
        addDebugDemoBtn(debugBody, "🧭 高德导航 · 20s 模拟", () -> startSim("amap"));
        addDebugDemoBtn(debugBody, "📦 京东快递 · 20s 模拟", () -> startSim("jd"));
        addDebugDemoBtn(debugBody, "📮 淘宝/菜鸟 · 20s 模拟", () -> startSim("taobao"));
        addDebugDemoBtn(debugBody, "⏱ 时钟倒计时 · 20s 原生跳秒", () -> startSim("countdown"));
        addDebugDemoBtn(debugBody, "💬 测试聊天规则匹配（弹窗输入一句话）", this::showChatRuleTesterDialog);

        addDebugDemoBtn(debugBody, "⏹ 停止模拟并清除测试岛", () -> {
            PhoneIslandDemo.stopAllAndClear(this, true);
            toast("已停止模拟并清除双端测试岛");
        });

        addDebugDemoBtn(debugBody, "📄 导出手机日志到 Download", () -> {
            String path = FileLogger.exportToDownload(this);
            toast(path != null ? ("日志已保存: " + path) : "暂无日志");
        });

        card.addView(debugBody);
        root.addView(card);
        updateDebugVisibility();
    }

    private void buildUpdateAndAboutCard(LinearLayout root) {
        LinearLayout card = makeCard();
        card.addView(sectionHeader("更新检测与关于"));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(makeActionBtn("⬆ 检查 GitHub 更新", true, this::runUpdateCheck), rowWeightLp(0, dp(6)));
        row.addView(makeActionBtn("ℹ 关于 · v" + GitHubUpdater.getCurrentVersion(this), false, this::showAboutDialog), rowWeightLp(dp(6), 0));
        card.addView(row);

        root.addView(card);
    }

    private void updateDebugVisibility() {
        debugHeaderToggle.setText(debugExpanded ? "🛠 调试与 Demo 测试（点击收起 ▲）" : "🛠 调试与 Demo 测试（日志导出 / 模拟测试 ▾）");
        debugBody.setVisibility(debugExpanded ? View.VISIBLE : View.GONE);
    }

    private void showKeywordConfigDialog() {
        EditText input = makeDialogEditText(ChatIslandRuleEngine.getIncludeKeywordsRaw(this),
                "例如: @, ok, 紧急, meeting");
        new AlertDialog.Builder(this)
                .setTitle("命中转换关键词（白名单）")
                .setMessage("用逗号或换行分隔（不区分大小写）。\n说明：当排除黑名单未命中，且消息包含任意命中词或全球化时间词时将转为手表岛。\n默认：@, ok + 带时间消息")
                .setView(wrapDialogPadding(input))
                .setPositiveButton("保存", (d, w) -> {
                    ChatIslandRuleEngine.setIncludeKeywordsRaw(this, input.getText().toString());
                    refresh();
                })
                .setNeutralButton("恢复默认", (d, w) -> {
                    ChatIslandRuleEngine.setIncludeKeywordsRaw(this, ChatIslandRuleEngine.DEFAULT_INCLUDE_KEYWORDS);
                    ChatIslandRuleEngine.setMatchTimeEnabled(this, true);
                    refresh();
                    toast("已恢复默认：@, ok + 时间识别");
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showExcludeConfigDialog() {
        EditText input = makeDialogEditText(ChatIslandRuleEngine.getExcludeKeywordsRaw(this),
                "例如: 广告, 退订, 红包, [语音]");
        new AlertDialog.Builder(this)
                .setTitle("排除关键词（黑名单 · 优先拦截）")
                .setMessage("与白名单/时间规则共存：无论处于“规则过滤”还是“全部消息转换”模式，只要消息命中任意排除词均不会转换上岛。")
                .setView(wrapDialogPadding(input))
                .setPositiveButton("保存", (d, w) -> {
                    ChatIslandRuleEngine.setExcludeKeywordsRaw(this, input.getText().toString());
                    refresh();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showTargetAppsDialog() {
        Set<String> selected = new LinkedHashSet<>(ChatIslandRuleEngine.getTargetPackages(this));
        List<String> labels = new ArrayList<>();
        List<String> pkgs = new ArrayList<>();
        PackageManager pm = getPackageManager();
        for (ChatIslandRuleEngine.AppPreset p : ChatIslandRuleEngine.BUILTIN_PRESETS) {
            boolean installed = isInstalled(pm, p.pkg);
            labels.add(p.label + (installed ? "（已安装）" : "") + "\n" + p.pkg);
            pkgs.add(p.pkg);
        }
        // Include any extra custom packages already saved
        for (String saved : selected) {
            if (!pkgs.contains(saved)) {
                labels.add("自定义应用\n" + saved);
                pkgs.add(saved);
            }
        }
        boolean[] checked = new boolean[pkgs.size()];
        for (int i = 0; i < pkgs.size(); i++) checked[i] = selected.contains(pkgs.get(i));

        new AlertDialog.Builder(this)
                .setTitle("选择要转换的即时通讯应用")
                .setMultiChoiceItems(labels.toArray(new CharSequence[0]), checked, (d, idx, isChecked) -> checked[idx] = isChecked)
                .setPositiveButton("保存", (d, w) -> {
                    Set<String> next = new LinkedHashSet<>();
                    for (int i = 0; i < pkgs.size(); i++) {
                        if (checked[i]) next.add(pkgs.get(i));
                    }
                    ChatIslandRuleEngine.setTargetPackages(this, next);
                    refresh();
                })
                .setNeutralButton("从已安装应用添加", (d, w) -> showInstalledAppPicker(selected))
                .setNegativeButton("取消", null)
                .show();
    }

    private void showInstalledAppPicker(Set<String> currentSelected) {
        PackageManager pm = getPackageManager();
        List<ApplicationInfo> apps = pm.getInstalledApplications(0);
        List<String> names = new ArrayList<>();
        List<String> pkgs = new ArrayList<>();
        Collections.sort(apps, (a, b) -> String.valueOf(pm.getApplicationLabel(a))
                .compareToIgnoreCase(String.valueOf(pm.getApplicationLabel(b))));
        for (ApplicationInfo ai : apps) {
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0 && !ai.packageName.contains("mms") && !ai.packageName.contains("messaging")) {
                continue;
            }
            names.add(pm.getApplicationLabel(ai) + " (" + ai.packageName + ")");
            pkgs.add(ai.packageName);
        }
        if (pkgs.isEmpty()) {
            toast("未扫描到第三方应用");
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("添加已安装应用到聊天监控")
                .setItems(names.toArray(new CharSequence[0]), (d, which) -> {
                    currentSelected.add(pkgs.get(which));
                    ChatIslandRuleEngine.setTargetPackages(this, currentSelected);
                    refresh();
                    toast("已添加: " + pkgs.get(which));
                })
                .show();
    }

    private void showExpireDialog() {
        String[] labels = {"60 秒后自动收起", "3 分钟后自动收起（默认）", "10 分钟后自动收起", "一直保持直到手机端清除"};
        int[] values = {60, 180, 600, 0};
        int cur = ChatIslandRuleEngine.getAutoExpireSec(this);
        int curIdx = 1;
        for (int i = 0; i < values.length; i++) if (values[i] == cur) curIdx = i;
        new AlertDialog.Builder(this)
                .setTitle("聊天转岛自动消隐时长")
                .setSingleChoiceItems(labels, curIdx, (d, which) -> {
                    ChatIslandRuleEngine.setAutoExpireSec(this, values[which]);
                    refresh();
                    d.dismiss();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showChatRuleTesterDialog() {
        EditText input = makeDialogEditText("明天下午 14:30 产品群对齐，看到回 ok", "输入模拟消息正文");
        new AlertDialog.Builder(this)
                .setTitle("聊天规则即时测试")
                .setMessage("测试当前启用的白名单 / 全球化时间 / 黑名单拦截效果，可选直接发往手表预览。")
                .setView(wrapDialogPadding(input))
                .setPositiveButton("检测并推送到手表", (d, w) -> {
                    String msg = input.getText().toString().trim();
                    android.app.Notification dummy = new android.app.Notification.Builder(this, "si2nb_link").build();
                    String pkg = "com.tencent.mm";
                    Set<String> t = ChatIslandRuleEngine.getTargetPackages(this);
                    if (!t.isEmpty()) pkg = t.iterator().next();
                    String reason = ChatIslandRuleEngine.matchReason(this, pkg, dummy, "测试联系人", msg);
                    if (reason == null) {
                        toast("未命中规则（或被排除词拦截 / 该测试包未勾选）");
                        return;
                    }
                    try {
                        JSONObject j = new JSONObject();
                        j.put("type", "island_post");
                        j.put("key", "debug_chat_test");
                        j.put("app", "微信测试");
                        j.put("title", "林敏");
                        j.put("text", msg + " · [" + reason + "]");
                        j.put("shortText", "林敏: " + (msg.length() > 8 ? msg.substring(0, 7) + "…" : msg));
                        j.put("progress", -1);
                        j.put("progressType", "none");
                        j.put("colorReach", "#07C160");
                        j.put("iconB64", LogoGenerator.resolveBadgeIconBase64(this, pkg, "微信", "#07C160", ChatIslandRuleEngine.getLogoMode(this)));
                        j.put("category", android.app.Notification.CATEGORY_MESSAGE);
                        RfcommServerService.sendJson(j);
                        toast("命中规则 [" + reason + "]，已发往手表！");
                    } catch (Exception ignored) {}
                })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void runUpdateCheck() {
        toast("正在检查 GitHub 更新...");
        GitHubUpdater.checkAsync(this, res -> {
            if (!res.ok) {
                new AlertDialog.Builder(this)
                        .setTitle("检查更新失败")
                        .setMessage(res.error != null ? res.error : "网络请求失败")
                        .setPositiveButton("确定", null)
                        .show();
                return;
            }
            AlertDialog.Builder ab = new AlertDialog.Builder(this);
            if (res.hasUpdate) {
                ab.setTitle("发现新版本 v" + res.latestVersion)
                        .setMessage("当前版本：v" + res.currentVersion + "\n最新版本：v" + res.latestVersion + "\n\n" + res.notes)
                        .setPositiveButton("前往下载 Release", (d, w) -> openUrl(res.htmlUrl))
                        .setNegativeButton("稍后", null);
            } else {
                ab.setTitle("已是最新版本 (v" + res.currentVersion + ")")
                        .setMessage("远端最新版本：v" + res.latestVersion + "\n\n" + (res.notes == null ? "" : res.notes))
                        .setPositiveButton("确定", null)
                        .setNeutralButton("查看仓库", (d, w) -> openUrl(GitHubUpdater.REPO_URL));
            }
            ab.show();
        });
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("关于 SuperIsland2NowBar")
                .setMessage("版本：v" + GitHubUpdater.getCurrentVersion(this)
                        + "\n\n核心能力：\n"
                        + "• 非 Root 抓取澎湃 HyperOS 超级岛与 Android 16/17 Promoted 实况通知\n"
                        + "• 蓝牙 RFCOMM 同步至 Galaxy Watch8 原生 Now Bar 胶囊与详情页\n"
                        + "• 内置全球化即时聊天筛选引擎（支持全部 / @ / OK / 多语言时间表达 + 排除词共存）\n\n"
                        + "项目主页：\n" + GitHubUpdater.REPO_URL)
                .setPositiveButton("打开 GitHub", (d, w) -> openUrl(GitHubUpdater.REPO_URL))
                .setNegativeButton("关闭", null)
                .show();
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast("无法打开浏览器: " + url);
        }
    }

    private boolean isInstalled(PackageManager pm, String pkg) {
        try {
            pm.getPackageInfo(pkg, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void startSim(String preset) {
        boolean pushWatch = pushWatchSwitch.isChecked();
        PhoneIslandDemo.startSimulation(this, preset, pushWatch);
        toast("已启动 20s 模拟 [" + preset + "]" + (pushWatch ? "（手机+手表同步）" : "（仅手机端）"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        boolean connected = RfcommServerService.isConnected();
        boolean nlsOk = SuperIslandListenerService.nlsConnected;

        statusDot.setBackground(roundBg(connected ? C_GREEN : (nlsOk ? C_AMBER : 0xFFEF4444), 0, dp(99)));
        statusTitleView.setText(connected ? "手表已连接 · " + RfcommServerService.statusText : RfcommServerService.statusText);
        statusSubView.setText("通知监听: " + (nlsOk ? "已授权" : "未授权")
                + "  |  蓝牙延迟: " + RfcommServerService.lastRttText
                + "\n累计转发: " + SuperIslandListenerService.forwardCount + " 次 · 最近: " + SuperIslandListenerService.lastForwardedSummary);

        nlsPermBtn.setText(nlsOk ? "监听已就绪 ✓" : "授权通知监听 ↗");
        nlsPermBtn.setTextColor(nlsOk ? 0xFF86EFAC : 0xFFFDE68A);
        nlsPermBtn.setBackground(roundBg(nlsOk ? 0x2222C55E : 0x28F59E0B, nlsOk ? 0x4422C55E : 0x55F59E0B, dp(99)));

        boolean extLogo = !"monogram".equals(ChatIslandRuleEngine.getLogoMode(this));
        styleSegBtn(logoExtBtn, extLogo);
        styleSegBtn(logoMonoBtn, !extLogo);

        boolean kwMode = !ChatIslandRuleEngine.MODE_ALL.equals(ChatIslandRuleEngine.getChatMode(this));
        styleSegBtn(chatModeKeywordBtn, kwMode);
        styleSegBtn(chatModeAllBtn, !kwMode);
        chatTimeSwitch.setEnabled(kwMode && ChatIslandRuleEngine.isChatEnabled(this));
        chatSummaryView.setText(ChatIslandRuleEngine.summaryLine(this));
    }

    // ==================== UI BUILDER HELPERS ====================
    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(15));
        card.setBackground(roundBg(C_CARD, C_CARD_BORDER, dp(18)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView sectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(0xFFF8FAFC);
        tv.setPadding(0, 0, 0, dp(8));
        return tv;
    }

    private Switch makeSwitchRow(LinearLayout parent, String title, String desc, boolean initial,
                                 android.widget.CompoundButton.OnCheckedChangeListener listener) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        t.setTextColor(Color.WHITE);
        texts.addView(t);

        if (desc != null && !desc.isEmpty()) {
            TextView d = new TextView(this);
            d.setText(desc);
            d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            d.setTextColor(C_SUB);
            d.setPadding(0, dp(2), dp(8), 0);
            texts.addView(d);
        }
        row.addView(texts);

        Switch sw = new Switch(this);
        sw.setChecked(initial);
        if (listener != null) sw.setOnCheckedChangeListener(listener);
        row.addView(sw);
        parent.addView(row);
        return sw;
    }

    private Button makeActionBtn(String label, boolean primary, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(10), dp(8), dp(10), dp(8));
        b.setMinimumHeight(dp(40));
        b.setBackground(roundBg(primary ? C_ACCENT : C_SURFACE_ALT, primary ? 0xFF60A5FA : C_CARD_BORDER, dp(12)));
        b.setOnClickListener(v -> {
            action.run();
            refresh();
        });
        return b;
    }

    private void addDebugDemoBtn(LinearLayout parent, String label, Runnable action) {
        Button b = makeActionBtn(label, false, action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        b.setLayoutParams(lp);
        parent.addView(b);
    }

    private TextView makeSegBtn(String label, Runnable onClick) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(8), dp(7), dp(8), dp(7));
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private void styleSegBtn(TextView tv, boolean active) {
        tv.setTextColor(active ? Color.WHITE : C_SUB);
        tv.setBackground(roundBg(active ? C_ACCENT : Color.TRANSPARENT, 0, dp(99)));
    }

    private EditText makeDialogEditText(String initial, String hint) {
        EditText et = new EditText(this);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setText(initial);
        et.setHint(hint);
        return et;
    }

    private View wrapDialogPadding(View v) {
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(20), dp(10), dp(20), dp(4));
        box.addView(v, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return box;
    }

    private LinearLayout.LayoutParams rowWeightLp(int left, int right) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = left;
        lp.rightMargin = right;
        return lp;
    }

    private GradientDrawable roundBg(int fill, int stroke, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusPx);
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
