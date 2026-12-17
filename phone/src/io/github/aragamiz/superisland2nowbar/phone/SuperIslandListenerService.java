package io.github.aragamiz.superisland2nowbar.phone;

import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import org.json.JSONObject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class SuperIslandListenerService extends NotificationListenerService {
    public static final String TAG = "SI2NB_NLS";
    private static final String PREFS = "si2nb_prefs";
    private static final String KEY_AUTO_FORWARD = "auto_forward";
    private static volatile SuperIslandListenerService instance;
    public static volatile boolean nlsConnected = false;
    public static volatile int forwardCount = 0;
    public static volatile String lastForwardedSummary = "-";

    private final Map<String, String> lastSignatureByKey = new ConcurrentHashMap<>();
    private final Map<String, Long> lastSentAtByKey = new ConcurrentHashMap<>();
    private final Map<String, JSONObject> activeIslands = new ConcurrentHashMap<>();
    private static final long MIN_UPDATE_INTERVAL_MS = 1500L;

    public static boolean isAutoForwardEnabled(android.content.Context ctx) {
        return ctx.getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_AUTO_FORWARD, true);
    }

    public static void setAutoForwardEnabled(android.content.Context ctx, boolean enabled) {
        ctx.getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(KEY_AUTO_FORWARD, enabled).apply();
        FileLogger.init(ctx);
        FileLogger.i(TAG, "Auto-forward set to " + enabled);
        if (enabled) syncAllToWatch();
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        FileLogger.init(this);
        instance = this;
        nlsConnected = true;
        FileLogger.i(TAG, "NotificationListener connected");
        try {
            startForegroundService(new Intent(this, RfcommServerService.class));
        } catch (Exception e) {
            Log.w(TAG, "Could not start RfcommServerService from NLS: " + e.getMessage());
        }
        scanAndSyncActive(true);
    }

    @Override
    public void onListenerDisconnected() {
        if (instance == this) instance = null;
        nlsConnected = false;
        Log.i(TAG, "NotificationListener disconnected");
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || getPackageName().equals(sbn.getPackageName())) return;
        processPosted(sbn, false);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn == null) return;
        String key = sbn.getKey();
        lastSignatureByKey.remove(key);
        if (activeIslands.remove(key) != null) {
            Log.i(TAG, "Island REMOVED: " + key);
            try {
                JSONObject rm = new JSONObject();
                rm.put("type", "island_remove");
                rm.put("key", key);
                RfcommServerService.sendJson(rm);
            } catch (Exception ignored) {}
        }
    }

    public static void syncAllToWatch() {
        SuperIslandListenerService svc = instance;
        if (svc == null) {
            Log.w(TAG, "syncAllToWatch: NLS not connected");
            return;
        }
        svc.scanAndSyncActive(true);
    }

    private void scanAndSyncActive(boolean forceSend) {
        try {
            StatusBarNotification[] list = getActiveNotifications();
            if (list == null) return;
            Log.i(TAG, "Scanning " + list.length + " active notifications (force=" + forceSend + ")");
            for (StatusBarNotification sbn : list) {
                if (sbn != null && !getPackageName().equals(sbn.getPackageName())) {
                    processPosted(sbn, forceSend);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "scanAndSyncActive error: " + e.getMessage());
        }
    }

    private void processPosted(StatusBarNotification sbn, boolean forceSend) {
        if (!SuperIslandParser.isSuperIslandOrLive(sbn)) return;
        if (!forceSend && !isAutoForwardEnabled(this)) return;

        // Log raw focus param for protocol research
        String rawFocus = sbn.getNotification().extras != null
                ? sbn.getNotification().extras.getString("miui.focus.param") : null;
        if (rawFocus != null) {
            FileLogger.i(TAG, "RAW_FOCUS [" + sbn.getPackageName() + "]: " + rawFocus);
        }

        String appLabel = getAppLabel(sbn.getPackageName());
        JSONObject payload = SuperIslandParser.parse(sbn, appLabel);
        if (payload == null) return;
        try {
            String iconB64 = LogoGenerator.appIconToBase64(this, sbn.getPackageName());
            if (!iconB64.isEmpty()) payload.put("iconB64", iconB64);
        } catch (Exception ignored) {}

        String key = sbn.getKey();
        // Exclude volatile phoneNowMs from deduplication signature
        String sig = payload.optString("title") + "|" + payload.optString("text") + "|"
                + payload.optString("shortText") + "|" + payload.optInt("progress") + "|"
                + payload.optInt("progressMax") + "|" + payload.optInt("progressPoints") + "|"
                + payload.optString("progressType") + "|" + payload.optInt("timerMode") + "|"
                + payload.optLong("timerWallMs");
        String prev = lastSignatureByKey.get(key);
        activeIslands.put(key, payload);
        if (!forceSend && sig.equals(prev)) {
            return;
        }
        long now = System.currentTimeMillis();
        Long lastSent = lastSentAtByKey.get(key);
        if (!forceSend && lastSent != null && (now - lastSent) < MIN_UPDATE_INTERVAL_MS) {
            return;
        }
        lastSignatureByKey.put(key, sig);
        lastSentAtByKey.put(key, now);
        forwardCount++;
        lastForwardedSummary = appLabel + " · " + payload.optString("shortText");
        FileLogger.i(TAG, "Forwarding island [" + sbn.getPackageName() + "] short=" + payload.optString("shortText")
                + " prog=" + payload.optInt("progress") + " type=" + payload.optString("progressType"));
        RfcommServerService.sendJson(payload);
    }

    private String getAppLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence l = pm.getApplicationLabel(ai);
            return l == null ? pkg : l.toString();
        } catch (Exception e) {
            return pkg;
        }
    }
}
