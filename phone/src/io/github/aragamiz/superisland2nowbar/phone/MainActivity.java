package io.github.aragamiz.superisland2nowbar.phone;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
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
    private static final int REQUEST_APP_PERMISSIONS = 0x5349;
    private static final String KEY_ONBOARDING_SHOWN = "onboarding_shown";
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
    private Button permReqBtn;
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

    private int selectedWebSceneIdx = 0;
    private int webDemoProgress = 75;
    private Button webPickBtn;
    private TextView webProgLabel;
    private SeekBar webProgSeek;
    private long lastSeekPushMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setStatusBarColor(C_BG);
        getWindow().setNavigationBarColor(C_BG);
        startBluetoothServiceIfPermitted();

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
        maybeShowOnboarding();
    }

    private void buildHeader(LinearLayout root) {
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(4), 0, dp(4), dp(14));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.WHITE);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        left.addView(title);

        TextView verBadge = new TextView(this);
        verBadge.setText("v" + GitHubUpdater.getDisplayVersion(this));
        verBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        verBadge.setTypeface(Typeface.DEFAULT_BOLD);
        verBadge.setTextColor(0xFF93C5FD);
        verBadge.setSingleLine(true);
        verBadge.setPadding(dp(8), dp(2), dp(8), dp(2));
        verBadge.setBackground(roundBg(0x283B82F6, 0x553B82F6, dp(99)));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(4);
        verBadge.setLayoutParams(vlp);
        left.addView(verBadge);

        TextView sub = new TextView(this);
        sub.setText(R.string.subtitle_hero);
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sub.setTextColor(C_SUB);
        sub.setPadding(0, dp(3), 0, 0);
        left.addView(sub);
        top.addView(left);

        nlsPermBtn = new TextView(this);
        nlsPermBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        nlsPermBtn.setTypeface(Typeface.DEFAULT_BOLD);
        nlsPermBtn.setPadding(dp(10), dp(6), dp(10), dp(6));
        nlsPermBtn.setOnClickListener(v -> openNotificationAccessSettings());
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
        btns.addView(makeActionBtn(getString(R.string.btn_sync_now), true, () -> {
            SuperIslandListenerService.syncAllToWatch();
            toast(getString(R.string.toast_sync_triggered));
        }), rowWeightLp(0, dp(6)));

        btns.addView(makeActionBtn(getString(R.string.btn_bt_ping), false, () -> {
            try {
                JSONObject obj = new JSONObject();
                obj.put("type", "ping");
                obj.put("ts", System.currentTimeMillis());
                RfcommServerService.sendJson(obj);
                toast(getString(R.string.toast_ping_sent));
            } catch (Exception ignored) {}
        }), rowWeightLp(dp(6), 0));

        card.addView(btns);

        permReqBtn = makeActionBtn(getString(R.string.btn_grant_permissions), true, this::requestAppPermissions);
        permReqBtn.setBackground(roundBg(0xFF92400E, 0xFFF59E0B, dp(12)));
        permReqBtn.setTextColor(0xFFFEF3C7);
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        prlp.topMargin = dp(8);
        card.addView(permReqBtn, prlp);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(8), 0, 0);

        Button clearWatchBtn = makeActionBtn(getString(R.string.btn_clear_watch), false, this::clearAllWithFeedback);
        clearWatchBtn.setTextColor(0xFFFCA5A5);
        row2.addView(clearWatchBtn, rowWeightLp(0, dp(6)));

        Button guideBtn = makeActionBtn(getString(R.string.btn_watch_setup_guide), false, () -> showOnboardingDialog(true));
        guideBtn.setTextColor(0xFF7DD3FC);
        row2.addView(guideBtn, rowWeightLp(dp(6), 0));

        card.addView(row2);

        root.addView(card);
    }

    private void clearAllWithFeedback() {
        boolean sentNow = PhoneIslandDemo.stopAllAndClear(this, true);
        toast(getString(sentNow ? R.string.toast_stopped_clear : R.string.toast_stopped_queued));
        refresh();
    }

    private void buildGeneralAndLogoCard(LinearLayout root) {
        LinearLayout card = makeCard();
        card.addView(sectionHeader(getString(R.string.sec_general_logo)));

        makeSwitchRow(card, getString(R.string.sw_auto_forward),
                getString(R.string.sw_auto_forward_desc),
                SuperIslandListenerService.isAutoForwardEnabled(this), (btn, checked) -> {
                    SuperIslandListenerService.setAutoForwardEnabled(this, checked);
                    toast(getString(checked ? R.string.toast_auto_on : R.string.toast_auto_off));
                    refresh();
                });

        makeSwitchRow(card, getString(R.string.sw_media_island),
                getString(R.string.sw_media_island_desc),
                ChatIslandRuleEngine.isMediaEnabled(this), (btn, checked) -> {
                    ChatIslandRuleEngine.setMediaEnabled(this, checked);
                    MediaIslandBridge.refreshNow(true);
                    toast(getString(checked ? R.string.toast_media_on : R.string.toast_media_off));
                    refresh();
                });

        makeSwitchRow(card, getString(R.string.sw_clear_phone),
                getString(R.string.sw_clear_phone_desc),
                ChatIslandRuleEngine.isClearPhoneOnWatchDismiss(this), (btn, checked) -> {
                    ChatIslandRuleEngine.setClearPhoneOnWatchDismiss(this, checked);
                    refresh();
                });

        TextView logoLbl = new TextView(this);
        logoLbl.setText(R.string.lbl_logo_mode);
        logoLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        logoLbl.setTextColor(0xFFE2E8F0);
        logoLbl.setPadding(0, dp(10), 0, dp(6));
        card.addView(logoLbl);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.setBackground(roundBg(0xFF0B101B, C_CARD_BORDER, dp(99)));

        logoExtBtn = makeSegBtn(getString(R.string.btn_logo_extracted), () -> {
            ChatIslandRuleEngine.setLogoMode(this, "extracted");
            toast(getString(R.string.toast_logo_extracted));
            SuperIslandListenerService.syncAllToWatch();
            refresh();
        });
        logoMonoBtn = makeSegBtn(getString(R.string.btn_logo_monogram), () -> {
            ChatIslandRuleEngine.setLogoMode(this, "monogram");
            toast(getString(R.string.toast_logo_monogram));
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
        card.addView(sectionHeader(getString(R.string.sec_chat_rule)));

        chatSummaryView = new TextView(this);
        chatSummaryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        chatSummaryView.setTextColor(0xFF7DD3FC);
        chatSummaryView.setPadding(0, 0, 0, dp(6));
        card.addView(chatSummaryView);

        makeSwitchRow(card, getString(R.string.sw_chat_enable),
                getString(R.string.sw_chat_enable_desc),
                ChatIslandRuleEngine.isChatEnabled(this), (btn, checked) -> {
                    ChatIslandRuleEngine.setChatEnabled(this, checked);
                    refresh();
                });

        TextView modeLbl = new TextView(this);
        modeLbl.setText(R.string.lbl_chat_mode);
        modeLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        modeLbl.setTextColor(0xFFE2E8F0);
        modeLbl.setPadding(0, dp(10), 0, dp(6));
        card.addView(modeLbl);

        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        seg.setPadding(dp(3), dp(3), dp(3), dp(3));
        seg.setBackground(roundBg(0xFF0B101B, C_CARD_BORDER, dp(99)));
        chatModeKeywordBtn = makeSegBtn(getString(R.string.btn_chat_kw), () -> {
            ChatIslandRuleEngine.setChatMode(this, ChatIslandRuleEngine.MODE_KEYWORD);
            refresh();
        });
        chatModeAllBtn = makeSegBtn(getString(R.string.btn_chat_all), () -> {
            ChatIslandRuleEngine.setChatMode(this, ChatIslandRuleEngine.MODE_ALL);
            refresh();
        });
        seg.addView(chatModeKeywordBtn, rowWeightLp(0, dp(2)));
        seg.addView(chatModeAllBtn, rowWeightLp(dp(2), 0));
        card.addView(seg);

        chatTimeSwitch = makeSwitchRow(card, getString(R.string.sw_chat_time),
                getString(R.string.sw_chat_time_desc),
                ChatIslandRuleEngine.isMatchTimeEnabled(this), (btn, checked) -> {
                    ChatIslandRuleEngine.setMatchTimeEnabled(this, checked);
                    refresh();
                });

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setPadding(0, dp(10), 0, 0);
        row1.addView(makeActionBtn(getString(R.string.btn_kw_allow), false, this::showKeywordConfigDialog), rowWeightLp(0, dp(6)));
        row1.addView(makeActionBtn(getString(R.string.btn_kw_block), false, this::showExcludeConfigDialog), rowWeightLp(dp(6), 0));
        card.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setPadding(0, dp(8), 0, 0);
        row2.addView(makeActionBtn(getString(R.string.btn_target_apps), false, this::showTargetAppsDialog), rowWeightLp(0, dp(6)));
        row2.addView(makeActionBtn(getString(R.string.btn_auto_expire), false, this::showExpireDialog), rowWeightLp(dp(6), 0));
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

        pushWatchSwitch = makeSwitchRow(debugBody, getString(R.string.sw_demo_push),
                getString(R.string.sw_demo_push_desc), true, null);

        // Full 20-Scenario Web Prototype Demo Picker + Live SeekBar Progress Tuner
        LinearLayout webBox = new LinearLayout(this);
        webBox.setOrientation(LinearLayout.VERTICAL);
        webBox.setPadding(dp(12), dp(10), dp(12), dp(10));
        webBox.setBackground(roundBg(0xFF0E1522, 0xFF283854, dp(14)));
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = dp(8);
        webBox.setLayoutParams(wlp);

        TextView webHdr = new TextView(this);
        webHdr.setText(R.string.dbg_web_demo_title);
        webHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        webHdr.setTypeface(Typeface.DEFAULT_BOLD);
        webHdr.setTextColor(0xFF93C5FD);
        webHdr.setPadding(0, 0, 0, dp(6));
        webBox.addView(webHdr);

        webPickBtn = makeActionBtn("", false, this::showWebScenePicker);
        webBox.addView(webPickBtn);

        webProgLabel = new TextView(this);
        webProgLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        webProgLabel.setTextColor(0xFFCBD5E1);
        webProgLabel.setPadding(0, dp(8), 0, dp(2));
        webBox.addView(webProgLabel);

        webProgSeek = new SeekBar(this);
        webProgSeek.setMax(100);
        webProgSeek.setProgress(webDemoProgress);
        webProgSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                webDemoProgress = progress;
                updateWebDemoLabels();
                long now = System.currentTimeMillis();
                if (fromUser && (now - lastSeekPushMs) >= 180L) {
                    lastSeekPushMs = now;
                    WebSceneDemos.pushScene(MainActivity.this, selectedWebSceneIdx, webDemoProgress, pushWatchSwitch.isChecked());
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {}

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                WebSceneDemos.pushScene(MainActivity.this, selectedWebSceneIdx, webDemoProgress, pushWatchSwitch.isChecked());
            }
        });
        webBox.addView(webProgSeek);

        Button pushWebBtn = makeActionBtn(getString(R.string.dbg_push_web_demo), true, () ->
                WebSceneDemos.pushScene(this, selectedWebSceneIdx, webDemoProgress, pushWatchSwitch.isChecked()));
        LinearLayout.LayoutParams pwlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        pwlp.topMargin = dp(6);
        webBox.addView(pushWebBtn, pwlp);
        debugBody.addView(webBox);

        addDebugDemoBtn(debugBody, getString(R.string.demo_meituan), () -> startSim("meituan"));
        addDebugDemoBtn(debugBody, getString(R.string.demo_didi), () -> startSim("didi"));
        addDebugDemoBtn(debugBody, getString(R.string.demo_amap), () -> startSim("amap"));
        addDebugDemoBtn(debugBody, getString(R.string.demo_jd), () -> startSim("jd"));
        addDebugDemoBtn(debugBody, getString(R.string.demo_taobao), () -> startSim("taobao"));
        addDebugDemoBtn(debugBody, getString(R.string.demo_countdown), () -> startSim("countdown"));
        addDebugDemoBtn(debugBody, getString(R.string.demo_chat_test), this::showChatRuleTesterDialog);

        addDebugDemoBtn(debugBody, getString(R.string.demo_stop_all), this::clearAllWithFeedback);

        addDebugDemoBtn(debugBody, getString(R.string.demo_export_log), () -> {
            String path = FileLogger.exportToDownload(this);
            toast(path != null ? getString(R.string.toast_log_saved, path) : getString(R.string.toast_no_log));
        });

        card.addView(debugBody);
        root.addView(card);
        updateDebugVisibility();
        updateWebDemoLabels();
    }

    private void showWebScenePicker() {
        CharSequence[] items = new CharSequence[WebSceneDemos.SCENES.length];
        for (int i = 0; i < WebSceneDemos.SCENES.length; i++) {
            WebSceneDemos.Scene s = WebSceneDemos.SCENES[i];
            items[i] = (i + 1) + ". " + s.label;
        }
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dbg_web_demo_title)
                .setSingleChoiceItems(items, selectedWebSceneIdx, (d, which) -> {
                    selectedWebSceneIdx = which;
                    WebSceneDemos.Scene s = WebSceneDemos.SCENES[which];
                    webDemoProgress = s.defaultProgress >= 0 ? s.defaultProgress : 50;
                    webProgSeek.setProgress(webDemoProgress);
                    updateWebDemoLabels();
                    WebSceneDemos.pushScene(this, selectedWebSceneIdx, webDemoProgress, pushWatchSwitch.isChecked());
                    d.dismiss();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void updateWebDemoLabels() {
        WebSceneDemos.Scene s = WebSceneDemos.SCENES[selectedWebSceneIdx];
        webPickBtn.setText(getString(R.string.dbg_pick_scene, s.label));
        boolean bounded = s.defaultProgress >= 0;
        webProgSeek.setEnabled(bounded);
        webProgLabel.setText(bounded
                ? getString(R.string.dbg_progress_fmt, webDemoProgress)
                : getString(R.string.dbg_progress_none));
    }

    private void buildUpdateAndAboutCard(LinearLayout root) {
        LinearLayout card = makeCard();
        card.addView(sectionHeader(getString(R.string.sec_update_about)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(makeActionBtn(getString(R.string.btn_check_update), true, this::runUpdateCheck), rowWeightLp(0, dp(6)));
        row.addView(makeActionBtn(getString(R.string.btn_about_fmt, GitHubUpdater.getDisplayVersion(this)),
                false, this::showAboutDialog), rowWeightLp(dp(6), 0));
        card.addView(row);

        root.addView(card);
    }

    private void updateDebugVisibility() {
        debugHeaderToggle.setText(debugExpanded ? R.string.debug_expanded : R.string.debug_collapsed);
        debugBody.setVisibility(debugExpanded ? View.VISIBLE : View.GONE);
    }

    private void showKeywordConfigDialog() {
        EditText input = makeDialogEditText(ChatIslandRuleEngine.getIncludeKeywordsRaw(this),
                getString(R.string.dlg_allow_hint));
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dlg_allow_title)
                .setMessage(R.string.dlg_allow_msg)
                .setView(wrapDialogPadding(input))
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    ChatIslandRuleEngine.setIncludeKeywordsRaw(this, input.getText().toString());
                    refresh();
                })
                .setNeutralButton(R.string.btn_reset_default, (d, w) -> {
                    ChatIslandRuleEngine.setIncludeKeywordsRaw(this, ChatIslandRuleEngine.DEFAULT_INCLUDE_KEYWORDS);
                    ChatIslandRuleEngine.setMatchTimeEnabled(this, true);
                    refresh();
                    toast(getString(R.string.toast_reset_default));
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void showExcludeConfigDialog() {
        EditText input = makeDialogEditText(ChatIslandRuleEngine.getExcludeKeywordsRaw(this),
                getString(R.string.dlg_block_hint));
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dlg_block_title)
                .setMessage(R.string.dlg_block_msg)
                .setView(wrapDialogPadding(input))
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    ChatIslandRuleEngine.setExcludeKeywordsRaw(this, input.getText().toString());
                    refresh();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void showTargetAppsDialog() {
        Set<String> selected = new LinkedHashSet<>(ChatIslandRuleEngine.getTargetPackages(this));
        List<String> labels = new ArrayList<>();
        List<String> pkgs = new ArrayList<>();
        PackageManager pm = getPackageManager();
        for (ChatIslandRuleEngine.AppPreset p : ChatIslandRuleEngine.BUILTIN_PRESETS) {
            boolean installed = isInstalled(pm, p.pkg);
            labels.add(p.label + (installed ? getString(R.string.tag_installed) : "") + "\n" + p.pkg);
            pkgs.add(p.pkg);
        }
        for (String saved : selected) {
            if (!pkgs.contains(saved)) {
                labels.add(getString(R.string.tag_custom_app) + "\n" + saved);
                pkgs.add(saved);
            }
        }
        boolean[] checked = new boolean[pkgs.size()];
        for (int i = 0; i < pkgs.size(); i++) checked[i] = selected.contains(pkgs.get(i));

        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dlg_apps_title)
                .setMultiChoiceItems(labels.toArray(new CharSequence[0]), checked, (d, idx, isChecked) -> checked[idx] = isChecked)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    Set<String> next = new LinkedHashSet<>();
                    for (int i = 0; i < pkgs.size(); i++) {
                        if (checked[i]) next.add(pkgs.get(i));
                    }
                    ChatIslandRuleEngine.setTargetPackages(this, next);
                    refresh();
                })
                .setNeutralButton(R.string.btn_add_installed, (d, w) -> showInstalledAppPicker(selected))
                .setNegativeButton(R.string.btn_cancel, null)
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
            toast(getString(R.string.toast_no_apps));
            return;
        }
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dlg_pick_app)
                .setItems(names.toArray(new CharSequence[0]), (d, which) -> {
                    currentSelected.add(pkgs.get(which));
                    ChatIslandRuleEngine.setTargetPackages(this, currentSelected);
                    refresh();
                    toast(getString(R.string.toast_added_app, pkgs.get(which)));
                })
                .show();
    }

    private void showExpireDialog() {
        String[] labels = {
                getString(R.string.expire_60),
                getString(R.string.expire_180),
                getString(R.string.expire_600),
                getString(R.string.expire_0)
        };
        int[] values = {60, 180, 600, 0};
        int cur = ChatIslandRuleEngine.getAutoExpireSec(this);
        int curIdx = 1;
        for (int i = 0; i < values.length; i++) if (values[i] == cur) curIdx = i;
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dlg_expire_title)
                .setSingleChoiceItems(labels, curIdx, (d, which) -> {
                    ChatIslandRuleEngine.setAutoExpireSec(this, values[which]);
                    refresh();
                    d.dismiss();
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    private void showChatRuleTesterDialog() {
        EditText input = makeDialogEditText(getString(R.string.dlg_chat_test_sample), "");
        new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                .setTitle(R.string.dlg_chat_test_title)
                .setMessage(R.string.dlg_chat_test_msg)
                .setView(wrapDialogPadding(input))
                .setPositiveButton(R.string.btn_test_and_push, (d, w) -> {
                    String msg = input.getText().toString().trim();
                    android.app.Notification dummy = new android.app.Notification.Builder(this, "si2nb_link").build();
                    String pkg = "com.tencent.mm";
                    Set<String> t = ChatIslandRuleEngine.getTargetPackages(this);
                    if (!t.isEmpty()) pkg = t.iterator().next();
                    String reason = ChatIslandRuleEngine.matchReason(this, pkg, dummy, "Test", msg);
                    if (reason == null) {
                        toast(getString(R.string.toast_rule_no_match));
                        return;
                    }
                    try {
                        JSONObject j = new JSONObject();
                        j.put("type", "island_post");
                        j.put("key", "debug_chat_test");
                        j.put("app", "IM Test");
                        j.put("title", "Lin Min");
                        j.put("text", msg + " · [" + reason + "]");
                        j.put("shortText", msg.length() > 12 ? msg.substring(0, 11) + "…" : msg);
                        j.put("progress", -1);
                        j.put("progressType", "none");
                        j.put("colorReach", "#07C160");
                        j.put("iconB64", LogoGenerator.resolveBadgeIconBase64(this, pkg, "Chat", "#07C160", ChatIslandRuleEngine.getLogoMode(this)));
                        j.put("category", android.app.Notification.CATEGORY_MESSAGE);
                        RfcommServerService.sendJson(j);
                        toast(getString(R.string.toast_rule_matched, reason));
                    } catch (Exception ignored) {}
                })
                .setNegativeButton(R.string.btn_close, null)
                .show();
    }

    private void runUpdateCheck() {
        toast(getString(R.string.toast_checking_update));
        GitHubUpdater.checkAsync(this, res -> {
            if (!res.ok) {
                new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK)
                        .setTitle(R.string.dlg_update_fail)
                        .setMessage(res.error != null ? res.error : getString(R.string.dlg_update_fail_net))
                        .setPositiveButton(R.string.btn_ok, null)
                        .show();
                return;
            }
            AlertDialog.Builder ab = new AlertDialog.Builder(this, AlertDialog.THEME_DEVICE_DEFAULT_DARK);
            String notes = res.notes == null ? "" : res.notes;
            if (res.hasUpdate) {
                ab.setTitle(getString(R.string.dlg_update_new_fmt, res.latestVersion))
                        .setMessage(getString(R.string.dlg_update_msg_fmt, res.currentVersion, res.latestVersion, notes))
                        .setPositiveButton(R.string.btn_download_release, (d, w) -> openUrl(res.htmlUrl))
                        .setNegativeButton(R.string.btn_later, null);
            } else {
                ab.setTitle(getString(R.string.dlg_update_latest_fmt, res.currentVersion))
                        .setMessage(getString(R.string.dlg_update_msg_fmt, res.currentVersion, res.latestVersion, notes))
                        .setPositiveButton(R.string.btn_ok, null)
                        .setNeutralButton(R.string.btn_view_repo, (d, w) -> openUrl(GitHubUpdater.REPO_URL));
            }
            ab.show();
        });
    }

    private void showAboutDialog() {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(16));
        box.setBackground(roundBg(C_CARD, C_CARD_BORDER, dp(22)));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView ttl = new TextView(this);
        ttl.setText(R.string.dlg_about_title);
        ttl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        ttl.setTextColor(Color.WHITE);
        ttl.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(ttl);

        TextView vChip = new TextView(this);
        vChip.setText("v" + GitHubUpdater.getDisplayVersion(this));
        vChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        vChip.setTypeface(Typeface.DEFAULT_BOLD);
        vChip.setTextColor(0xFF93C5FD);
        vChip.setPadding(dp(8), dp(2), dp(8), dp(2));
        vChip.setBackground(roundBg(0x283B82F6, 0x553B82F6, dp(99)));
        head.addView(vChip);
        box.addView(head);

        TextView msg = new TextView(this);
        msg.setText(getString(R.string.dlg_about_body_fmt,
                GitHubUpdater.getDisplayVersion(this), GitHubUpdater.REPO_URL));
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        msg.setLineSpacing(dp(2), 1.15f);
        msg.setTextColor(0xFFCBD5E1);
        msg.setPadding(0, dp(14), 0, dp(16));
        box.addView(msg);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.addView(makeActionBtn(getString(R.string.btn_open_github), true, () -> {
            dlg.dismiss();
            openUrl(GitHubUpdater.REPO_URL);
        }), rowWeightLp(0, dp(6)));
        btnRow.addView(makeActionBtn(getString(R.string.btn_close), false, dlg::dismiss), rowWeightLp(dp(6), 0));
        box.addView(btnRow);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        dlg.setContentView(sv);
        if (dlg.getWindow() != null) {
            int maxW = Math.round(getResources().getDisplayMetrics().widthPixels * 0.90f);
            dlg.getWindow().setLayout(maxW, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dlg.show();
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast(getString(R.string.err_open_browser, url));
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
        String scope = getString(pushWatch ? R.string.sim_scope_both : R.string.sim_scope_phone);
        toast(getString(R.string.toast_sim_started, preset, scope));
    }

    @Override
    protected void onResume() {
        super.onResume();
        startBluetoothServiceIfPermitted();
        refresh();
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request != REQUEST_APP_PERMISSIONS) return;
        startBluetoothServiceIfPermitted();
        refresh();
        if (missingRuntimePermissions().isEmpty()) {
            toast(getString(R.string.toast_perms_ready));
        }
    }

    private void startBluetoothServiceIfPermitted() {
        try {
            RfcommServerService.startIfPermitted(this);
        } catch (IllegalStateException | SecurityException e) {
            Log.w(RfcommServerService.TAG, "Could not start Bluetooth service", e);
        }
    }

    private List<String> missingRuntimePermissions() {
        List<String> missing = new ArrayList<>();
        if (!RfcommServerService.hasBluetoothPermission(this)) {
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
        List<String> missing = missingRuntimePermissions();
        if (missing.isEmpty()) {
            toast(getString(R.string.toast_perms_ready));
            refresh();
            return;
        }
        requestPermissions(missing.toArray(new String[0]), REQUEST_APP_PERMISSIONS);
    }

    private void openNotificationAccessSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.toast_open_nls_fallback));
        }
    }

    private boolean isNlsSystemGranted() {
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm == null) return false;
            return nm.isNotificationListenerAccessGranted(new ComponentName(this, SuperIslandListenerService.class));
        } catch (Throwable t) {
            return false;
        }
    }

    private void maybeShowOnboarding() {
        android.content.SharedPreferences sp = getSharedPreferences(ChatIslandRuleEngine.PREFS, MODE_PRIVATE);
        if (!sp.getBoolean(KEY_ONBOARDING_SHOWN, false)) {
            sp.edit().putBoolean(KEY_ONBOARDING_SHOWN, true).apply();
            showOnboardingDialog(false);
        }
    }

    private void showOnboardingDialog(boolean manualOpen) {
        final Dialog dlg = new Dialog(this);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dlg.getWindow() != null) {
            dlg.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(18));
        box.setBackground(roundBg(C_CARD, C_CARD_BORDER, dp(22)));

        TextView ttl = new TextView(this);
        ttl.setText(R.string.dlg_onboard_title);
        ttl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        ttl.setTypeface(Typeface.DEFAULT_BOLD);
        ttl.setTextColor(Color.WHITE);
        box.addView(ttl);

        TextView body = new TextView(this);
        body.setText(getString(R.string.dlg_onboard_body_fmt, GitHubUpdater.REPO_URL + "/releases"));
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        body.setLineSpacing(dp(3), 1.16f);
        body.setTextColor(0xFFCBD5E1);
        body.setPadding(0, dp(10), 0, dp(14));
        box.addView(body);

        boolean needsRuntime = !missingRuntimePermissions().isEmpty();
        boolean needsNls = !isNlsSystemGranted();
        if (needsRuntime) {
            Button grantBtn = makeActionBtn(getString(R.string.btn_onboard_grant), true, () -> {
                dlg.dismiss();
                requestAppPermissions();
            });
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            glp.bottomMargin = dp(8);
            box.addView(grantBtn, glp);
        } else if (needsNls) {
            Button nlsBtn = makeActionBtn(getString(R.string.btn_onboard_nls), true, () -> {
                dlg.dismiss();
                openNotificationAccessSettings();
            });
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nlp.bottomMargin = dp(8);
            box.addView(nlsBtn, nlp);
        }

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        btnRow.addView(makeActionBtn(getString(R.string.btn_download_watch_apk), false, () -> {
            dlg.dismiss();
            openUrl(GitHubUpdater.REPO_URL + "/releases/latest");
        }), rowWeightLp(0, dp(6)));
        btnRow.addView(makeActionBtn(getString(manualOpen ? R.string.btn_close : R.string.btn_got_it),
                !needsRuntime && !needsNls, dlg::dismiss), rowWeightLp(dp(6), 0));
        box.addView(btnRow);

        ScrollView sv = new ScrollView(this);
        sv.addView(box);
        dlg.setContentView(sv);
        if (dlg.getWindow() != null) {
            int maxW = Math.round(getResources().getDisplayMetrics().widthPixels * 0.92f);
            dlg.getWindow().setLayout(maxW, LinearLayout.LayoutParams.WRAP_CONTENT);
        }
        dlg.show();
    }

    private void refresh() {
        boolean btOk = RfcommServerService.hasBluetoothPermission(this);
        boolean connected = btOk && RfcommServerService.isConnected();
        boolean nlsGranted = isNlsSystemGranted();
        boolean nlsConnected = SuperIslandListenerService.nlsConnected;

        if (permReqBtn != null) {
            permReqBtn.setVisibility(missingRuntimePermissions().isEmpty() ? View.GONE : View.VISIBLE);
        }

        statusDot.setBackground(roundBg(connected ? C_GREEN : (btOk && nlsGranted ? C_AMBER : 0xFFEF4444), 0, dp(99)));
        String btTitle = !btOk
                ? getString(R.string.state_bt_ungranted)
                : (connected ? getString(R.string.status_connected_fmt, RfcommServerService.statusText) : RfcommServerService.statusText);
        if (connected && RfcommServerService.isWatchSleeping()) {
            btTitle = btTitle + getString(R.string.status_sleep_paused);
        }
        statusTitleView.setText(btTitle);

        String permText;
        if (!nlsGranted) {
            permText = getString(R.string.state_ungranted);
        } else if (nlsConnected) {
            permText = getString(R.string.state_granted);
        } else {
            permText = getString(R.string.state_granted_connecting);
        }
        statusSubView.setText(getString(R.string.status_sub_fmt,
                permText, RfcommServerService.lastRttText,
                SuperIslandListenerService.forwardCount, SuperIslandListenerService.lastForwardedSummary));

        if (!nlsGranted) {
            nlsPermBtn.setText(R.string.perm_grant);
            nlsPermBtn.setTextColor(0xFFFDE68A);
            nlsPermBtn.setBackground(roundBg(0x28F59E0B, 0x55F59E0B, dp(99)));
        } else if (nlsConnected) {
            nlsPermBtn.setText(R.string.perm_ready);
            nlsPermBtn.setTextColor(0xFF86EFAC);
            nlsPermBtn.setBackground(roundBg(0x2222C55E, 0x4422C55E, dp(99)));
        } else {
            nlsPermBtn.setText(R.string.perm_granted_wait);
            nlsPermBtn.setTextColor(0xFF93C5FD);
            nlsPermBtn.setBackground(roundBg(0x283B82F6, 0x553B82F6, dp(99)));
        }

        boolean extLogo = !"monogram".equals(ChatIslandRuleEngine.getLogoMode(this));
        styleSegBtn(logoExtBtn, extLogo);
        styleSegBtn(logoMonoBtn, !extLogo);

        boolean kwMode = !ChatIslandRuleEngine.MODE_ALL.equals(ChatIslandRuleEngine.getChatMode(this));
        styleSegBtn(chatModeKeywordBtn, kwMode);
        styleSegBtn(chatModeAllBtn, !kwMode);
        chatTimeSwitch.setEnabled(kwMode && ChatIslandRuleEngine.isChatEnabled(this));
        chatSummaryView.setText(ChatIslandRuleEngine.summaryLine(this));
    }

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
        android.view.ContextThemeWrapper darkCtx = new android.view.ContextThemeWrapper(
                this, android.R.style.Theme_DeviceDefault_Dialog);
        EditText et = new EditText(darkCtx);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setTextColor(Color.WHITE);
        et.setHintTextColor(0xFF94A3B8);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        et.setBackground(roundBg(0xFF0E1522, C_CARD_BORDER, dp(10)));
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
