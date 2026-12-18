package io.github.aragamiz.superisland2nowbar.watch;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int C_CARD = 0xFF131823;
    private static final int C_BORDER = 0xFF232C3F;
    private static final int C_SUB = 0xFF94A3B8;
    private static final int C_ACCENT = 0xFF3B82F6;

    private TextView statusInfo;
    private TextView styleCircBtn;
    private TextView styleCardBtn;
    private TextView debugToggle;
    private LinearLayout debugBody;
    private boolean debugExpanded = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        RfcommClientService.startLink(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(46));
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        // 1. Header Hero Status Card
        LinearLayout heroCard = makeCard();
        LinearLayout headRow = new LinearLayout(this);
        headRow.setOrientation(LinearLayout.HORIZONTAL);
        headRow.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText("SI2NowBar");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        headRow.addView(title);

        TextView ver = new TextView(this);
        ver.setText("v" + GitHubUpdater.getCurrentVersion(this));
        ver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        ver.setTypeface(Typeface.DEFAULT_BOLD);
        ver.setTextColor(0xFF93C5FD);
        ver.setPadding(dp(6), dp(1), dp(6), dp(1));
        ver.setBackground(roundBg(0x283B82F6, 0x553B82F6, dp(99)));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.leftMargin = dp(6);
        ver.setLayoutParams(vlp);
        headRow.addView(ver);
        heroCard.addView(headRow);

        statusInfo = new TextView(this);
        statusInfo.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        statusInfo.setTextColor(C_SUB);
        statusInfo.setGravity(Gravity.CENTER);
        statusInfo.setPadding(0, dp(5), 0, dp(8));
        heroCard.addView(statusInfo);

        heroCard.addView(makeActionBtn("🔄 重连手机蓝牙链路", true, () -> {
            RfcommClientService.startLink(this);
            toast("正在尝试重连手机");
        }));
        root.addView(heroCard);

        // 2. Detail Style Settings Card
        LinearLayout uiCard = makeCard();
        uiCard.addView(sectionLabel("详情页布局风格"));

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.setBackground(roundBg(0xFF0A0E17, C_BORDER, dp(99)));

        styleCircBtn = makeSegBtn("◎ 环形圆表", () -> {
            WatchSettings.setDetailStyle(this, WatchSettings.STYLE_CIRCULAR);
            refresh();
            toast("已设为：官方环形圆表风");
        });
        styleCardBtn = makeSegBtn("▭ 经典卡片", () -> {
            WatchSettings.setDetailStyle(this, WatchSettings.STYLE_CARD);
            refresh();
            toast("已设为：经典卡片风");
        });
        seg.addView(styleCircBtn, weightLp(0, dp(2)));
        seg.addView(styleCardBtn, weightLp(dp(2), 0));
        uiCard.addView(seg);
        root.addView(uiCard);

        // 3. Collapsible Debug & QA Card
        LinearLayout dbgCard = makeCard();
        debugToggle = new TextView(this);
        debugToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        debugToggle.setTypeface(Typeface.DEFAULT_BOLD);
        debugToggle.setTextColor(Color.WHITE);
        debugToggle.setGravity(Gravity.CENTER);
        debugToggle.setPadding(0, dp(2), 0, dp(2));
        debugToggle.setOnClickListener(v -> {
            debugExpanded = !debugExpanded;
            updateDebugVisibility();
        });
        dbgCard.addView(debugToggle);

        debugBody = new LinearLayout(this);
        debugBody.setOrientation(LinearLayout.VERTICAL);
        debugBody.setPadding(0, dp(8), 0, 0);

        addDebugBtn(debugBody, "📄 导出手表日志", () -> {
            String path = FileLogger.exportToDownload(this);
            toast(path != null ? ("已导出: " + path) : "暂无日志文件");
        });
        addDebugBtn(debugBody, "👁 查看最近日志", () -> new AlertDialog.Builder(this)
                .setTitle("手表端日志 (最近 35 行)")
                .setMessage(FileLogger.readRecentLines(this, 35))
                .setPositiveButton("关闭", null)
                .show());

        debugBody.addView(sectionLabel("Demo 与原生类型测试"));
        addDebugBtn(debugBody, "对比: 多节点进度 RV 卡片", () -> triggerPreset("multi_node"));
        addDebugBtn(debugBody, "多岛堆叠 (3个同时弹出)", () -> {
            triggerPreset("raw_stopwatch");
            triggerPreset("raw_progress");
            triggerPreset("raw_nav");
        });
        addDebugBtn(debugBody, "原生: TextPart (纯文本)", () -> triggerPreset("raw_text"));
        addDebugBtn(debugBody, "原生: StopwatchPart (秒表)", () -> triggerPreset("raw_stopwatch"));
        addDebugBtn(debugBody, "原生: TimerPart (倒计时5m)", () -> triggerPreset("raw_timer"));
        addDebugBtn(debugBody, "原生: setProgress(65%)", () -> triggerPreset("raw_progress"));
        addDebugBtn(debugBody, "原生: setProgress(不定长)", () -> triggerPreset("raw_indet"));
        addDebugBtn(debugBody, "原生: BigTextStyle", () -> triggerPreset("raw_bigtext"));
        addDebugBtn(debugBody, "原生: NAVIGATION (导航)", () -> triggerPreset("raw_nav"));
        addDebugBtn(debugBody, "原生: TRANSPORT (出行)", () -> triggerPreset("raw_transport"));
        addDebugBtn(debugBody, "原生: CALL (语音通话)", () -> triggerPreset("raw_call"));
        addDebugBtn(debugBody, "原生: ALARM (闹钟类)", () -> triggerPreset("raw_alarm"));
        addDebugBtn(debugBody, "🧹 清除全部测试岛", () -> {
            NowBarPublisher.clearAll(this);
            toast("已清除全部 Now Bar");
        });

        dbgCard.addView(debugBody);
        root.addView(dbgCard);
        updateDebugVisibility();

        // 4. Update Checker & About Card
        LinearLayout metaCard = makeCard();
        addDebugBtn(metaCard, "⬆ 检查 GitHub 更新", this::runUpdateCheck);
        addDebugBtn(metaCard, "ℹ 关于 SI2NowBar · v" + GitHubUpdater.getCurrentVersion(this), this::showAboutDialog);
        root.addView(metaCard);

        scroll.addView(root);
        setContentView(scroll);
        refresh();
    }

    private void updateDebugVisibility() {
        debugToggle.setText(debugExpanded ? "🛠 调试与 Demo（收起 ▲）" : "🛠 调试与 Demo（日志/测试 ▾）");
        debugBody.setVisibility(debugExpanded ? View.VISIBLE : View.GONE);
    }

    private void runUpdateCheck() {
        toast("正在检查更新...");
        GitHubUpdater.checkAsync(this, res -> {
            if (!res.ok) {
                new AlertDialog.Builder(this)
                        .setTitle("检查失败")
                        .setMessage(res.error != null ? res.error : "无法访问 GitHub")
                        .setPositiveButton("确定", null)
                        .show();
                return;
            }
            new AlertDialog.Builder(this)
                    .setTitle(res.hasUpdate ? ("发现新版本 v" + res.latestVersion) : ("已最新 v" + res.currentVersion))
                    .setMessage("当前：v" + res.currentVersion + "\n最新：v" + res.latestVersion
                            + (res.notes == null || res.notes.isEmpty() ? "" : ("\n\n" + res.notes)))
                    .setPositiveButton("确定", null)
                    .show();
        });
    }

    private void showAboutDialog() {
        new AlertDialog.Builder(this)
                .setTitle("关于 SI2NowBar")
                .setMessage("版本：v" + GitHubUpdater.getCurrentVersion(this)
                        + "\n适配：Galaxy Watch8 (One UI 8 Watch)\n\n"
                        + "请在手表「设置 → Now Bar」开启并选择「胶囊与文本」样式以显示完整实况内容。\n\n"
                        + GitHubUpdater.REPO_URL)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void triggerPreset(String preset) {
        firePreset(this, preset);
        toast("已激活: " + preset);
    }

    public static void firePreset(Context ctx, String preset) {
        try {
            long now = System.currentTimeMillis();
            JSONObject j = new JSONObject();
            j.put("phoneNowMs", now);
            switch (preset) {
                case "raw_text":
                    j.put("key", "raw_text");
                    j.put("rawNative", true);
                    j.put("title", "Native TextPart");
                    j.put("shortText", "纯文本胶囊");
                    j.put("text", "标准 OngoingActivity TextPart，无 RemoteViews");
                    j.put("progressType", "none");
                    j.put("category", Notification.CATEGORY_EVENT);
                    break;
                case "raw_stopwatch":
                    j.put("key", "raw_stopwatch");
                    j.put("rawNative", true);
                    j.put("title", "Native Stopwatch");
                    j.put("shortText", "秒表");
                    j.put("text", "标准 Status.StopwatchPart");
                    j.put("progressType", "none");
                    j.put("timerMode", 1);
                    j.put("timerWallMs", now - 30_000L);
                    j.put("category", Notification.CATEGORY_STOPWATCH);
                    break;
                case "raw_timer":
                    j.put("key", "raw_timer");
                    j.put("rawNative", true);
                    j.put("title", "Native Timer");
                    j.put("shortText", "倒计时");
                    j.put("text", "标准 Status.TimerPart (5分钟)");
                    j.put("progressType", "none");
                    j.put("timerMode", -1);
                    j.put("timerWallMs", now + 300_000L);
                    j.put("category", Notification.CATEGORY_STOPWATCH);
                    break;
                case "raw_progress":
                    j.put("key", "raw_progress");
                    j.put("rawNative", true);
                    j.put("title", "Native setProgress");
                    j.put("shortText", "系统进度");
                    j.put("text", "仅调用 Notification.Builder.setProgress(100, 65, false)");
                    j.put("progress", 65);
                    j.put("progressMax", 100);
                    j.put("progressType", "continuous");
                    j.put("category", Notification.CATEGORY_PROGRESS);
                    break;
                case "raw_indet":
                    j.put("key", "raw_indet");
                    j.put("rawNative", true);
                    j.put("title", "Native Indeterminate");
                    j.put("shortText", "不定长进度");
                    j.put("text", "仅调用 setProgress(100, 0, true)");
                    j.put("progress", 0);
                    j.put("progressMax", 100);
                    j.put("progressType", "indeterminate");
                    j.put("category", Notification.CATEGORY_PROGRESS);
                    break;
                case "raw_bigtext":
                    j.put("key", "raw_bigtext");
                    j.put("rawNative", true);
                    j.put("bigText", true);
                    j.put("title", "Native BigTextStyle");
                    j.put("shortText", "长文本样式");
                    j.put("text", "标准 Notification.BigTextStyle 长文本测试：观察卡片与详情页排版效果。");
                    j.put("progressType", "none");
                    j.put("category", Notification.CATEGORY_EVENT);
                    break;
                case "raw_nav":
                    j.put("key", "raw_nav");
                    j.put("rawNative", true);
                    j.put("title", "Native Navigation");
                    j.put("shortText", "200m右转");
                    j.put("text", "CATEGORY_NAVIGATION 原生优先级与样式测试");
                    j.put("progressType", "none");
                    j.put("colorReach", "#00C853");
                    j.put("category", Notification.CATEGORY_NAVIGATION);
                    break;
                case "raw_transport":
                    j.put("key", "raw_transport");
                    j.put("rawNative", true);
                    j.put("title", "Native Transport");
                    j.put("shortText", "媒体/出行");
                    j.put("text", "CATEGORY_TRANSPORT 原生样式测试");
                    j.put("progressType", "none");
                    j.put("category", Notification.CATEGORY_TRANSPORT);
                    break;
                case "raw_call":
                    j.put("key", "raw_call");
                    j.put("rawNative", true);
                    j.put("title", "Native Call Category");
                    j.put("shortText", "通话中");
                    j.put("text", "CATEGORY_CALL 原生最高优先级测试");
                    j.put("progressType", "none");
                    j.put("colorReach", "#4CAF50");
                    j.put("category", Notification.CATEGORY_CALL);
                    break;
                case "raw_alarm":
                    j.put("key", "raw_alarm");
                    j.put("rawNative", true);
                    j.put("title", "Native Alarm Category");
                    j.put("shortText", "闹钟类");
                    j.put("text", "CATEGORY_ALARM 原生样式测试");
                    j.put("progressType", "none");
                    j.put("category", Notification.CATEGORY_ALARM);
                    break;
                case "multi_node":
                    j.put("key", "qa_multinode");
                    j.put("rawNative", false);
                    j.put("title", "美团外卖 (RV对照)");
                    j.put("shortText", "距 350m");
                    j.put("text", "骑手距您 350m · 正在配送中");
                    j.put("progress", 75);
                    j.put("progressMax", 100);
                    j.put("progressPoints", 4);
                    j.put("progressType", "multi_node");
                    j.put("colorReach", "#FFD100");
                    j.put("category", Notification.CATEGORY_EVENT);
                    break;
                default:
                    return;
            }
            NowBarPublisher.post(ctx, j);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        statusInfo.setText("BT: " + RfcommClientService.statusText + "\n最近实况: " + NowBarPublisher.lastShort);
        boolean circ = !WatchSettings.STYLE_CARD.equals(WatchSettings.getDetailStyle(this));
        styleCircBtn.setTextColor(circ ? Color.WHITE : C_SUB);
        styleCircBtn.setBackground(roundBg(circ ? C_ACCENT : Color.TRANSPARENT, 0, dp(99)));
        styleCardBtn.setTextColor(!circ ? Color.WHITE : C_SUB);
        styleCardBtn.setBackground(roundBg(!circ ? C_ACCENT : Color.TRANSPARENT, 0, dp(99)));
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(11), dp(10), dp(11), dp(11));
        card.setBackground(roundBg(C_CARD, C_BORDER, dp(20)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView sectionLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        tv.setTextColor(0xFF60A5FA);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(4), 0, dp(5));
        return tv;
    }

    private Button makeActionBtn(String label, boolean primary, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setMinimumHeight(dp(34));
        b.setPadding(dp(10), dp(6), dp(10), dp(6));
        b.setBackground(roundBg(primary ? C_ACCENT : 0xFF1D2536, primary ? 0xFF60A5FA : C_BORDER, dp(14)));
        b.setOnClickListener(v -> {
            action.run();
            refresh();
        });
        return b;
    }

    private void addDebugBtn(LinearLayout parent, String label, Runnable action) {
        Button b = makeActionBtn(label, false, action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(5);
        b.setLayoutParams(lp);
        parent.addView(b);
    }

    private TextView makeSegBtn(String label, Runnable onClick) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(4), dp(6), dp(4), dp(6));
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private LinearLayout.LayoutParams weightLp(int l, int r) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = l;
        lp.rightMargin = r;
        return lp;
    }

    private GradientDrawable roundBg(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radius);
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
