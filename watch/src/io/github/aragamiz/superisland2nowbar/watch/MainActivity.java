package io.github.aragamiz.superisland2nowbar.watch;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.Notification;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int REQUEST_APP_PERMISSIONS = 0x5349;
    private static final int C_CARD = 0xFF131823;
    private static final int C_BORDER = 0xFF232C3F;
    private static final int C_SUB = 0xFF94A3B8;
    private static final int C_ACCENT = 0xFF3B82F6;

    private TextView statusInfo;
    private Button permBtn;
    private TextView styleCircBtn;
    private TextView styleCardBtn;
    private Button sleepPauseBtn;
    private Button sleepCritBtn;
    private TextView debugToggle;
    private LinearLayout debugBody;
    private boolean debugExpanded = false;

    private int selectedWebIdx = 0;
    private int webProgress = 75;
    private Button webPickBtn;
    private TextView webProgTv;
    private SeekBar webSeek;
    private long lastWatchSeekMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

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
        title.setText(R.string.app_name);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        headRow.addView(title);

        TextView ver = new TextView(this);
        ver.setText("v" + GitHubUpdater.getDisplayVersion(this));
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

        heroCard.addView(makeActionBtn(getString(R.string.btn_reconnect), true, () -> {
            if (!RfcommClientService.hasBluetoothPermission(this)) {
                requestAppPermissions();
                return;
            }
            RfcommClientService.startLink(this);
            toast(getString(R.string.toast_reconnecting));
        }));

        permBtn = makeActionBtn(getString(R.string.btn_grant_permissions), false, this::requestAppPermissions);
        permBtn.setBackground(roundBg(0xFF92400E, 0xFFF59E0B, dp(14)));
        permBtn.setTextColor(0xFFFEF3C7);
        LinearLayout.LayoutParams pblp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pblp.topMargin = dp(6);
        heroCard.addView(permBtn, pblp);

        root.addView(heroCard);

        // 2. Detail Style Settings Card
        LinearLayout uiCard = makeCard();
        uiCard.addView(sectionLabel(getString(R.string.sec_detail_style)));

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.setBackground(roundBg(0xFF0A0E17, C_BORDER, dp(99)));

        styleCircBtn = makeSegBtn(getString(R.string.style_circular), () -> {
            WatchSettings.setDetailStyle(this, WatchSettings.STYLE_CIRCULAR);
            refresh();
            toast(getString(R.string.toast_style_circular));
        });
        styleCardBtn = makeSegBtn(getString(R.string.style_card), () -> {
            WatchSettings.setDetailStyle(this, WatchSettings.STYLE_CARD);
            refresh();
            toast(getString(R.string.toast_style_card));
        });
        seg.addView(styleCircBtn, weightLp(0, dp(2)));
        seg.addView(styleCardBtn, weightLp(dp(2), 0));
        uiCard.addView(seg);
        root.addView(uiCard);

        // 2b. Sleep Quiet Sync Card
        LinearLayout sleepCard = makeCard();
        sleepCard.addView(sectionLabel(getString(R.string.sec_sleep_mode)));
        sleepPauseBtn = makeActionBtn("", false, () -> {
            boolean next = !WatchSettings.isSleepPauseEnabled(this);
            WatchSettings.setSleepPauseEnabled(this, next);
            RfcommClientService.sendSleepState(this);
            toast(getString(next ? R.string.toast_sleep_pause_on : R.string.toast_sleep_pause_off));
        });
        sleepCard.addView(sleepPauseBtn);

        sleepCritBtn = makeActionBtn("", false, () -> {
            boolean next = !WatchSettings.isSleepAllowCritical(this);
            WatchSettings.setSleepAllowCritical(this, next);
            RfcommClientService.sendSleepState(this);
            toast(getString(next ? R.string.toast_sleep_crit_on : R.string.toast_sleep_crit_off));
        });
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sclp.topMargin = dp(5);
        sleepCard.addView(sleepCritBtn, sclp);
        root.addView(sleepCard);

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

        addDebugBtn(debugBody, getString(R.string.btn_export_log), () -> {
            String path = FileLogger.exportToDownload(this);
            toast(path != null ? getString(R.string.toast_log_saved, path) : getString(R.string.toast_no_log));
        });
        addDebugBtn(debugBody, getString(R.string.btn_view_log), () -> new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dlg_log_title)
                .setMessage(FileLogger.readRecentLines(this, 35))
                .setPositiveButton(R.string.btn_close, null)
                .show());

        // Web Prototype Full 20-Scene Picker + Live Progress Slider
        debugBody.addView(sectionLabel(getString(R.string.dbg_web_demo_title)));
        webPickBtn = makeActionBtn("", false, this::showWebScenePicker);
        debugBody.addView(webPickBtn);

        webProgTv = new TextView(this);
        webProgTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        webProgTv.setTextColor(0xFFCBD5E1);
        webProgTv.setGravity(Gravity.CENTER);
        webProgTv.setPadding(0, dp(6), 0, dp(2));
        debugBody.addView(webProgTv);

        webSeek = new SeekBar(this);
        webSeek.setMax(100);
        webSeek.setProgress(webProgress);
        webSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                webProgress = progress;
                updateWebLabels();
                long now = System.currentTimeMillis();
                if (fromUser && (now - lastWatchSeekMs) >= 180L) {
                    lastWatchSeekMs = now;
                    WebSceneDemos.postScene(MainActivity.this, selectedWebIdx, webProgress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {
                WebSceneDemos.postScene(MainActivity.this, selectedWebIdx, webProgress);
            }
        });
        debugBody.addView(webSeek);
        addDebugBtn(debugBody, getString(R.string.dbg_push_web_demo), () ->
                WebSceneDemos.postScene(this, selectedWebIdx, webProgress));

        debugBody.addView(sectionLabel(getString(R.string.sec_demos)));
        addDebugBtn(debugBody, getString(R.string.demo_multinode), () -> triggerPreset("multi_node"));
        addDebugBtn(debugBody, getString(R.string.demo_stack3), () -> {
            triggerPreset("raw_stopwatch");
            triggerPreset("raw_progress");
            triggerPreset("raw_nav");
        });
        addDebugBtn(debugBody, getString(R.string.demo_text), () -> triggerPreset("raw_text"));
        addDebugBtn(debugBody, getString(R.string.demo_stopwatch), () -> triggerPreset("raw_stopwatch"));
        addDebugBtn(debugBody, getString(R.string.demo_timer), () -> triggerPreset("raw_timer"));
        addDebugBtn(debugBody, getString(R.string.demo_prog), () -> triggerPreset("raw_progress"));
        addDebugBtn(debugBody, getString(R.string.demo_indet), () -> triggerPreset("raw_indet"));
        addDebugBtn(debugBody, getString(R.string.demo_bigtext), () -> triggerPreset("raw_bigtext"));
        addDebugBtn(debugBody, getString(R.string.demo_nav), () -> triggerPreset("raw_nav"));
        addDebugBtn(debugBody, getString(R.string.demo_transport), () -> triggerPreset("raw_transport"));
        addDebugBtn(debugBody, getString(R.string.demo_call), () -> triggerPreset("raw_call"));
        addDebugBtn(debugBody, getString(R.string.demo_alarm), () -> triggerPreset("raw_alarm"));
        addDebugBtn(debugBody, getString(R.string.demo_clear), () -> {
            NowBarPublisher.clearAll(this);
            toast(getString(R.string.toast_cleared));
        });

        dbgCard.addView(debugBody);
        root.addView(dbgCard);
        updateDebugVisibility();
        updateWebLabels();

        // 4. Update Checker & About Card
        LinearLayout metaCard = makeCard();
        addDebugBtn(metaCard, getString(R.string.btn_check_update), this::runUpdateCheck);
        addDebugBtn(metaCard, getString(R.string.btn_about_fmt, GitHubUpdater.getDisplayVersion(this)), this::showAboutDialog);
        root.addView(metaCard);

        scroll.addView(root);
        setContentView(scroll);
        refresh();
    }

    private void showWebScenePicker() {
        CharSequence[] items = new CharSequence[WebSceneDemos.SCENES.length];
        for (int i = 0; i < WebSceneDemos.SCENES.length; i++) {
            items[i] = (i + 1) + ". " + WebSceneDemos.SCENES[i].label;
        }
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dbg_web_demo_title)
                .setSingleChoiceItems(items, selectedWebIdx, (d, which) -> {
                    selectedWebIdx = which;
                    WebSceneDemos.Scene s = WebSceneDemos.SCENES[which];
                    webProgress = s.defaultProgress >= 0 ? s.defaultProgress : 50;
                    webSeek.setProgress(webProgress);
                    updateWebLabels();
                    WebSceneDemos.postScene(this, selectedWebIdx, webProgress);
                    d.dismiss();
                })
                .show();
    }

    private void updateWebLabels() {
        WebSceneDemos.Scene s = WebSceneDemos.SCENES[selectedWebIdx];
        webPickBtn.setText(getString(R.string.dbg_pick_scene, s.label));
        boolean bounded = s.defaultProgress >= 0;
        webSeek.setEnabled(bounded);
        webProgTv.setText(bounded
                ? getString(R.string.dbg_progress_fmt, webProgress)
                : getString(R.string.dbg_progress_none));
    }

    private void updateDebugVisibility() {
        debugToggle.setText(debugExpanded ? R.string.debug_expanded : R.string.debug_collapsed);
        debugBody.setVisibility(debugExpanded ? View.VISIBLE : View.GONE);
    }

    private void runUpdateCheck() {
        toast(getString(R.string.toast_checking_update));
        GitHubUpdater.checkAsync(this, res -> {
            if (!res.ok) {
                new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                        .setTitle(R.string.dlg_update_fail)
                        .setMessage(res.error != null ? res.error : getString(R.string.err_watch_offline_update))
                        .setPositiveButton(R.string.btn_ok, null)
                        .show();
                return;
            }
            String extraNotes = (res.notes == null || res.notes.isEmpty()) ? "" : ("\n\n" + res.notes);
            new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                    .setTitle(res.hasUpdate
                            ? getString(R.string.dlg_update_new_fmt, res.latestVersion)
                            : getString(R.string.dlg_update_latest_fmt, res.currentVersion))
                    .setMessage(getString(R.string.dlg_update_msg_fmt, res.currentVersion, res.latestVersion, extraNotes))
                    .setPositiveButton(R.string.btn_ok, null)
                    .show();
        });
    }

    private void showAboutDialog() {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        }

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.BLACK);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(20), dp(22), dp(20), dp(24));

        TextView ttl = new TextView(this);
        ttl.setText(R.string.dlg_about_title);
        ttl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        ttl.setTextColor(Color.WHITE);
        ttl.setGravity(Gravity.CENTER);
        box.addView(ttl);

        TextView vChip = new TextView(this);
        vChip.setText("v" + GitHubUpdater.getDisplayVersion(this));
        vChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        vChip.setTypeface(Typeface.DEFAULT_BOLD);
        vChip.setTextColor(0xFF93C5FD);
        vChip.setPadding(dp(8), dp(2), dp(8), dp(2));
        vChip.setBackground(roundBg(0x283B82F6, 0x553B82F6, dp(99)));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(6);
        box.addView(vChip, vlp);

        TextView msg = new TextView(this);
        msg.setText(getString(R.string.dlg_about_msg_fmt,
                GitHubUpdater.getDisplayVersion(this), GitHubUpdater.REPO_URL));
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        msg.setLineSpacing(dp(2), 1.12f);
        msg.setTextColor(0xFFCBD5E1);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(0, dp(10), 0, dp(12));
        box.addView(msg);

        Button close = makeActionBtn(getString(R.string.btn_close), true, dlg::dismiss);
        box.addView(close, new LinearLayout.LayoutParams(dp(112), dp(34)));

        sv.addView(box);
        dlg.setContentView(sv);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setLayout(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT);
        }
        dlg.show();
    }

    private void triggerPreset(String preset) {
        firePreset(this, preset);
        toast(getString(R.string.toast_activated_fmt, preset));
    }

    public static void firePreset(Context ctx, String preset) {
        try {
            long now = System.currentTimeMillis();
            JSONObject j = new JSONObject();
            j.put("phoneNowMs", now);
            switch (preset) {
                case "raw_text":
                    j.put("key", "raw_text"); j.put("rawNative", true);
                    j.put("title", "Native TextPart"); j.put("shortText", "Live Text");
                    j.put("text", "OngoingActivity TextPart"); j.put("progressType", "none");
                    j.put("category", Notification.CATEGORY_EVENT); break;
                case "raw_stopwatch":
                    j.put("key", "raw_stopwatch"); j.put("rawNative", true);
                    j.put("title", "Native Stopwatch"); j.put("shortText", "Stopwatch");
                    j.put("text", "Status.StopwatchPart"); j.put("progressType", "none");
                    j.put("timerMode", 1); j.put("timerWallMs", now - 30_000L);
                    j.put("category", Notification.CATEGORY_STOPWATCH); break;
                case "raw_timer":
                    j.put("key", "raw_timer"); j.put("rawNative", true);
                    j.put("title", "Native Timer"); j.put("shortText", "Timer 5m");
                    j.put("text", "Status.TimerPart (5m)"); j.put("progressType", "none");
                    j.put("timerMode", -1); j.put("timerWallMs", now + 300_000L);
                    j.put("category", Notification.CATEGORY_STOPWATCH); break;
                case "raw_progress":
                    j.put("key", "raw_progress"); j.put("rawNative", true);
                    j.put("title", "Native setProgress"); j.put("shortText", "Progress 65%");
                    j.put("text", "Notification.Builder.setProgress(100, 65, false)");
                    j.put("progress", 65); j.put("progressMax", 100); j.put("progressType", "continuous");
                    j.put("category", Notification.CATEGORY_PROGRESS); break;
                case "raw_indet":
                    j.put("key", "raw_indet"); j.put("rawNative", true);
                    j.put("title", "Native Indeterminate"); j.put("shortText", "Loading");
                    j.put("text", "setProgress(100, 0, true)");
                    j.put("progress", 0); j.put("progressMax", 100); j.put("progressType", "indeterminate");
                    j.put("category", Notification.CATEGORY_PROGRESS); break;
                case "raw_bigtext":
                    j.put("key", "raw_bigtext"); j.put("rawNative", true); j.put("bigText", true);
                    j.put("title", "Native BigTextStyle"); j.put("shortText", "BigText");
                    j.put("text", "Notification.BigTextStyle detail text sample.");
                    j.put("progressType", "none"); j.put("category", Notification.CATEGORY_EVENT); break;
                case "raw_nav":
                    j.put("key", "raw_nav"); j.put("rawNative", true);
                    j.put("title", "Native Navigation"); j.put("shortText", "200m Turn");
                    j.put("text", "CATEGORY_NAVIGATION"); j.put("progressType", "none");
                    j.put("colorReach", "#00C853"); j.put("category", Notification.CATEGORY_NAVIGATION); break;
                case "raw_transport":
                    j.put("key", "raw_transport"); j.put("rawNative", true);
                    j.put("title", "Native Transport"); j.put("shortText", "Transport");
                    j.put("text", "CATEGORY_TRANSPORT"); j.put("progressType", "none");
                    j.put("category", Notification.CATEGORY_TRANSPORT); break;
                case "raw_call":
                    j.put("key", "raw_call"); j.put("rawNative", true);
                    j.put("title", "Native Call"); j.put("shortText", "In Call");
                    j.put("text", "CATEGORY_CALL"); j.put("progressType", "none");
                    j.put("colorReach", "#4CAF50"); j.put("category", Notification.CATEGORY_CALL); break;
                case "raw_alarm":
                    j.put("key", "raw_alarm"); j.put("rawNative", true);
                    j.put("title", "Native Alarm"); j.put("shortText", "Alarm");
                    j.put("text", "CATEGORY_ALARM"); j.put("progressType", "none");
                    j.put("category", Notification.CATEGORY_ALARM); break;
                case "multi_node":
                    j.put("key", "qa_multinode"); j.put("rawNative", false);
                    j.put("title", "Delivery (RV Card)"); j.put("shortText", "350m");
                    j.put("text", "Courier 350m away"); j.put("progress", 75); j.put("progressMax", 100);
                    j.put("progressPoints", 4); j.put("progressType", "multi_node");
                    j.put("colorReach", "#FFD100"); j.put("category", Notification.CATEGORY_EVENT); break;
                default:
                    return;
            }
            NowBarPublisher.post(ctx, j);
        } catch (Exception ignored) {}
    }

    @Override
    protected void onResume() {
        super.onResume();
        RfcommClientService.startLink(this);
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != REQUEST_APP_PERMISSIONS) return;
        RfcommClientService.startLink(this);
        refresh();
        if (missingRuntimePermissions().isEmpty()) {
            toast(getString(R.string.toast_perms_ready));
        }
    }

    private java.util.List<String> missingRuntimePermissions() {
        java.util.List<String> missing = new java.util.ArrayList<>();
        if (!RfcommClientService.hasBluetoothPermission(this)) {
            missing.add(Manifest.permission.BLUETOOTH_CONNECT);
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        return missing;
    }

    private void requestAppPermissions() {
        java.util.List<String> missing = missingRuntimePermissions();
        if (missing.isEmpty()) {
            toast(getString(R.string.toast_perms_ready));
            refresh();
            return;
        }
        requestPermissions(missing.toArray(new String[0]), REQUEST_APP_PERMISSIONS);
    }

    private void refresh() {
        boolean btOk = RfcommClientService.hasBluetoothPermission(this);
        String btState = btOk ? RfcommClientService.statusText : getString(R.string.state_bt_ungranted);
        if (SleepModeMonitor.isEffectiveSleeping(this)) {
            btState = btState + " · " + getString(R.string.state_sleep_paused);
        }
        statusInfo.setText(getString(R.string.status_fmt, btState, NowBarPublisher.lastShort));
        if (permBtn != null) {
            permBtn.setVisibility(missingRuntimePermissions().isEmpty() ? View.GONE : View.VISIBLE);
        }
        boolean circ = !WatchSettings.STYLE_CARD.equals(WatchSettings.getDetailStyle(this));
        styleCircBtn.setTextColor(circ ? Color.WHITE : C_SUB);
        styleCircBtn.setBackground(roundBg(circ ? C_ACCENT : Color.TRANSPARENT, 0, dp(99)));
        styleCardBtn.setTextColor(!circ ? Color.WHITE : C_SUB);
        styleCardBtn.setBackground(roundBg(!circ ? C_ACCENT : Color.TRANSPARENT, 0, dp(99)));

        if (sleepPauseBtn != null) {
            boolean pauseOn = WatchSettings.isSleepPauseEnabled(this);
            sleepPauseBtn.setText(getString(pauseOn ? R.string.sw_sleep_pause_on : R.string.sw_sleep_pause_off));
            sleepPauseBtn.setBackground(roundBg(pauseOn ? 0xFF1D4ED8 : 0xFF1D2536, pauseOn ? C_ACCENT : C_BORDER, dp(14)));
        }
        if (sleepCritBtn != null) {
            boolean pauseOn = WatchSettings.isSleepPauseEnabled(this);
            boolean critOn = WatchSettings.isSleepAllowCritical(this);
            sleepCritBtn.setVisibility(pauseOn ? View.VISIBLE : View.GONE);
            sleepCritBtn.setText(getString(critOn ? R.string.sw_sleep_crit_on : R.string.sw_sleep_crit_off));
            sleepCritBtn.setBackground(roundBg(critOn ? 0xFF164E63 : 0xFF1D2536, critOn ? 0xFF22D3EE : C_BORDER, dp(14)));
        }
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
