package io.github.aragamiz.superisland2nowbar.probe;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import io.github.aragamiz.superisland2nowbar.plugin.ColorOsFluidPlugin;

/**
 * Simple dark diagnostic UI for testing ColorOS 15/16 Fluid Cloud / Live Updates readability
 * without Root, and testing hot load/unload of ColorOsFluidPlugin.
 */
public class MainActivity extends Activity {
    private static final int C_BG = 0xFF0A0E17;
    private static final int C_CARD = 0xFF131B29;
    private static final int C_BORDER = 0xFF223047;
    private static final int C_ACCENT = 0xFF3B82F6;

    private TextView statusView;
    private TextView logView;
    private ScrollView logScroll;
    private Button pluginBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(C_BG);
        getWindow().setNavigationBarColor(C_BG);

        ProbeListenerService.ensureRegistry(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        root.setPadding(dp(14), dp(18), dp(14), dp(16));

        TextView title = new TextView(this);
        title.setText("SI2NB ColorOS 流体云探针");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        root.addView(title);

        TextView badge = new TextView(this);
        badge.setText("v0.1.0-probe · 免 Root / 插件热插拔验证");
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        badge.setTextColor(0xFF93C5FD);
        badge.setSingleLine(true);
        badge.setPadding(dp(8), dp(2), dp(8), dp(2));
        badge.setBackground(roundBg(0x283B82F6, 0x553B82F6, dp(99)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(4);
        blp.bottomMargin = dp(10);
        root.addView(badge, blp);

        statusView = new TextView(this);
        statusView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        statusView.setTextColor(0xFFCBD5E1);
        statusView.setPadding(dp(12), dp(10), dp(12), dp(10));
        statusView.setBackground(roundBg(C_CARD, C_BORDER, dp(12)));
        root.addView(statusView);

        // Row 1: Permissions & Snapshot
        LinearLayout r1 = makeRow();
        r1.addView(makeBtn("1. 授权通知监听", true, () -> {
            try {
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            } catch (Exception e) {
                toast("打开设置失败: " + e.getMessage());
            }
        }), wlp(0, dp(4)));
        r1.addView(makeBtn("2. 抓取当前通知", false, ProbeListenerService::snapshotActive), wlp(dp(4), 0));
        root.addView(r1);

        // Row 2: System probe & Plugin toggle
        LinearLayout r2 = makeRow();
        r2.addView(makeBtn("3. 探测 UMS/特征", false, () -> {
            new Thread(() -> SystemProbe.runAll(getApplicationContext()), "si2nb-sys-probe").start();
            toast("正在探测 UMS / Settings / 特征...");
        }), wlp(0, dp(4)));
        pluginBtn = makeBtn("", false, () -> {
            boolean loaded = ProbeListenerService.toggleColorOsPlugin(this);
            refresh();
            toast(loaded ? "已加载 ColorOS 插件" : "已卸载 ColorOS 插件");
        });
        r2.addView(pluginBtn, wlp(dp(4), 0));
        root.addView(r2);

        // Capture all toggle
        LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setGravity(Gravity.CENTER_VERTICAL);
        swRow.setPadding(dp(4), dp(6), dp(4), dp(6));
        TextView swLbl = new TextView(this);
        swLbl.setText("捕获全部通知（默认仅记录持续通知/流体云相关）");
        swLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        swLbl.setTextColor(0xFF94A3B8);
        swLbl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        swRow.addView(swLbl);
        Switch sw = new Switch(this);
        sw.setChecked(ProbeListenerService.captureAll);
        sw.setOnCheckedChangeListener((b, c) -> {
            ProbeListenerService.captureAll = c;
            ProbeLogger.log("UI", "captureAll = " + c);
        });
        swRow.addView(sw);
        root.addView(swRow);

        // Row 3: Export / Copy / Clear
        LinearLayout r3 = makeRow();
        r3.addView(makeBtn("导出 Download", true, () -> {
            try {
                String path = ProbeLogger.exportToDownloads(this);
                ProbeLogger.log("EXPORT", "Saved -> " + path);
                toast("已导出: " + path);
            } catch (Exception e) {
                toast("导出失败: " + e.getMessage());
            }
        }), wlp(0, dp(3)));
        r3.addView(makeBtn("复制日志", false, () -> {
            ClipboardManager cm = getSystemService(ClipboardManager.class);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("si2nb_probe", ProbeLogger.dumpText()));
                toast("已复制到剪贴板");
            }
        }), wlp(dp(3), dp(3)));
        r3.addView(makeBtn("清空", false, ProbeLogger::clear), wlp(dp(3), 0));
        root.addView(r3);

        // Log area
        logScroll = new ScrollView(this);
        logScroll.setBackground(roundBg(0xFF060910, C_BORDER, dp(12)));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        llp.topMargin = dp(10);
        logView = new TextView(this);
        logView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextColor(0xFFE2E8F0);
        logView.setPadding(dp(10), dp(10), dp(10), dp(10));
        logView.setTextIsSelectable(true);
        logScroll.addView(logView);
        root.addView(logScroll, llp);

        setContentView(root);

        ProbeLogger.setOnChange(() -> runOnUiThread(this::refresh));
        if (ProbeLogger.lineCount() == 0) {
            ProbeLogger.log("INIT", "请先开启时钟计时器/录音/外卖实况，再点「2. 抓取当前通知」与「3. 探测 UMS/特征」，最后点「导出 Download」。");
        }
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    protected void onDestroy() {
        ProbeLogger.setOnChange(null);
        super.onDestroy();
    }

    private void refresh() {
        boolean granted = isNlsGranted();
        boolean conn = ProbeListenerService.connected;
        boolean loaded = ProbeListenerService.ensureRegistry(this).isLoaded(ColorOsFluidPlugin.ID);

        statusView.setText("通知监听: " + (granted ? (conn ? "已授权 · 已连接 ✓" : "已授权 · 等待连接 ⏳") : "未授权 ✕")
                + "\nColorOS 插件: " + (loaded ? "已加载 (hot)" : "已卸载")
                + "  |  日志条数: " + ProbeLogger.lineCount());
        pluginBtn.setText(loaded ? "卸载 ColorOS 插件" : "加载 ColorOS 插件");

        String txt = ProbeLogger.dumpText();
        logView.setText(txt);
    }

    private boolean isNlsGranted() {
        try {
            String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
            if (flat == null) return false;
            ComponentName cn = new ComponentName(this, ProbeListenerService.class);
            return flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString());
        } catch (Throwable t) {
            return false;
        }
    }

    private LinearLayout makeRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        row.setLayoutParams(lp);
        return row;
    }

    private Button makeBtn(String label, boolean primary, Runnable onClick) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(Color.WHITE);
        b.setSingleLine(true);
        b.setPadding(dp(8), dp(8), dp(8), dp(8));
        b.setMinimumHeight(dp(38));
        b.setBackground(roundBg(primary ? C_ACCENT : 0xFF1B2537, primary ? 0xFF60A5FA : C_BORDER, dp(10)));
        b.setOnClickListener(v -> onClick.run());
        return b;
    }

    private LinearLayout.LayoutParams wlp(int ml, int mr) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.leftMargin = ml;
        lp.rightMargin = mr;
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
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
