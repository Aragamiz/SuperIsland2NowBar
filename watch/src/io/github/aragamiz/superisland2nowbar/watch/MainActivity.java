package io.github.aragamiz.superisland2nowbar.watch;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private TextView info;
    private Button startForegroundButton;
    private Button stopForegroundButton;
    private final Runnable foregroundStatusChanged = this::refresh;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        RfcommClientService.startLink(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 38, 24, 56);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView header = new TextView(this);
        header.setText("Now Bar 原生类型 QA");
        header.setTextSize(14);
        header.setTextColor(Color.WHITE);
        header.setGravity(Gravity.CENTER);
        root.addView(header);

        info = new TextView(this);
        info.setTextSize(11);
        info.setTextColor(0xFFB0BEC5);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, 4, 0, 10);
        root.addView(info);

        addSection(root, "── 蓝牙接收（可选） ──");
        startForegroundButton =
                addDemoButton(root, "开启蓝牙前台服务", this::startLinkForeground);
        stopForegroundButton =
                addDemoButton(root, "退出前台模式（保留原有接收）", this::stopLinkForeground);

        addSection(root, "── 原生 Wear OS / 三星样式 (无转译) ──");
        addDemoButton(root, "原生: TextPart (EVENT)", () -> triggerPreset("raw_text"));
        addDemoButton(root, "原生: StopwatchPart (正计时)", () -> triggerPreset("raw_stopwatch"));
        addDemoButton(root, "原生: TimerPart (倒计时5m)", () -> triggerPreset("raw_timer"));
        addDemoButton(root, "原生: setProgress(65%) 无RV", () -> triggerPreset("raw_progress"));
        addDemoButton(root, "原生: setProgress(不定长)", () -> triggerPreset("raw_indet"));
        addDemoButton(root, "原生: BigTextStyle", () -> triggerPreset("raw_bigtext"));
        addDemoButton(root, "原生: CATEGORY_NAVIGATION", () -> triggerPreset("raw_nav"));
        addDemoButton(root, "原生: CATEGORY_TRANSPORT", () -> triggerPreset("raw_transport"));
        addDemoButton(root, "原生: CATEGORY_CALL", () -> triggerPreset("raw_call"));
        addDemoButton(root, "原生: CATEGORY_ALARM", () -> triggerPreset("raw_alarm"));

        addSection(root, "── 自定义 RemoteViews 对照 ──");
        addDemoButton(root, "对比: 自定义进度+4节点RV", () -> triggerPreset("multi_node"));
        addDemoButton(root, "多岛堆叠 (3个同时弹出)", () -> {
            triggerPreset("raw_stopwatch");
            triggerPreset("raw_progress");
            triggerPreset("raw_nav");
        });
        addDemoButton(root, "🧹 清除全部测试岛", () -> {
            NowBarPublisher.clearAll(this);
            Toast.makeText(this, "已清除全部 Now Bar", Toast.LENGTH_SHORT).show();
            refresh();
        });

        scroll.addView(root);
        setContentView(scroll);
        refresh();
    }

    private void startLinkForeground() {
        if (LinkForegroundService.state() == LinkForegroundService.State.STARTING
                || LinkForegroundService.state() == LinkForegroundService.State.RUNNING) return;
        if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED) {
            LinkForegroundService.setState(LinkForegroundService.State.ERROR);
            Toast.makeText(this, "请先在系统设置中允许附近设备", Toast.LENGTH_SHORT).show();
            return;
        }
        LinkForegroundService.setState(LinkForegroundService.State.STARTING);
        try {
            if (startForegroundService(new Intent(this, LinkForegroundService.class)) == null) {
                LinkForegroundService.setState(LinkForegroundService.State.ERROR);
            }
        } catch (IllegalStateException | SecurityException e) {
            Log.w(RfcommClientService.TAG, "Could not start foreground link", e);
            LinkForegroundService.setState(LinkForegroundService.State.ERROR);
        }
    }

    private void stopLinkForeground() {
        if (!stopService(new Intent(this, LinkForegroundService.class))) {
            LinkForegroundService.setState(LinkForegroundService.State.IDLE);
        }
    }

    private void addSection(LinearLayout parent, String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(10);
        tv.setTextColor(0xFF64B5F6);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, 10, 0, 4);
        parent.addView(tv);
    }

    private Button addDemoButton(LinearLayout parent, String label, Runnable action) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setTextSize(11);
        btn.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.topMargin = 5;
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> {
            action.run();
            refresh();
        });
        parent.addView(btn);
        return btn;
    }

    private void triggerPreset(String preset) {
        firePreset(this, preset);
        Toast.makeText(this, "已激活: " + preset, Toast.LENGTH_SHORT).show();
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
                    j.put("text", "这是标准 Notification.BigTextStyle 测试文本：第一行详情，第二行详情，用于观察三星展开卡片对长文本的排版表现。");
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
                    j.put("shortText", "3分钟送达");
                    j.put("text", "骑手距您 300m · 正在配送中");
                    j.put("progress", 68);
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
        LinkForegroundService.observe(foregroundStatusChanged);
        refresh();
    }

    @Override
    protected void onPause() {
        LinkForegroundService.unobserve(foregroundStatusChanged);
        super.onPause();
    }

    private void refresh() {
        LinkForegroundService.State state = LinkForegroundService.state();
        info.setText("BT: " + RfcommClientService.statusText + "\nLast: " + NowBarPublisher.lastShort
                + "\n蓝牙前台：" + state.label);
        startForegroundButton.setEnabled(state == LinkForegroundService.State.IDLE
                || state == LinkForegroundService.State.ERROR);
        stopForegroundButton.setEnabled(state == LinkForegroundService.State.RUNNING);
    }
}
