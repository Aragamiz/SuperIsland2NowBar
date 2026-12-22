package io.github.aragamiz.superisland2nowbar.phone;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;
import io.github.aragamiz.superisland2nowbar.phone.plugin.ColorOsFluidPlugin;
import io.github.aragamiz.superisland2nowbar.phone.plugin.HyperOsAndAndroidLivePlugin;
import io.github.aragamiz.superisland2nowbar.phone.plugin.PluginHostContext;
import io.github.aragamiz.superisland2nowbar.phone.plugin.PluginRegistry;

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
    private final Map<String, Long> lastTimerWallByKey = new ConcurrentHashMap<>();
    private final Map<String, Long> lastSentAtByKey = new ConcurrentHashMap<>();
    private final Map<String, JSONObject> activeIslands = new ConcurrentHashMap<>();
    private final Map<String, String> dismissedSigByKey = new ConcurrentHashMap<>();
    private final Map<String, String> sbnKeyToIslandKey = new ConcurrentHashMap<>();
    private final Map<String, Runnable> expiryTasksByKey = new ConcurrentHashMap<>();
    private final java.util.Set<String> expiredRemovedKeys = ConcurrentHashMap.newKeySet();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private static final long MIN_UPDATE_INTERVAL_MS = 1500L;
    private static final long TIMER_WALL_JITTER_MS = 3500L;
    private static volatile PluginRegistry pluginRegistry;

    public static synchronized PluginRegistry ensurePluginRegistry(android.content.Context ctx) {
        if (pluginRegistry == null) {
            final android.content.Context appCtx = ctx.getApplicationContext();
            PluginHostContext host = new PluginHostContext() {
                @Override
                public android.content.Context getAppContext() {
                    return appCtx;
                }

                @Override
                public void log(String pluginId, String message) {
                    FileLogger.i("SI2NB_Plugin:" + pluginId, message);
                }
            };
            pluginRegistry = new PluginRegistry(host);
            pluginRegistry.loadPlugin(new HyperOsAndAndroidLivePlugin());
            pluginRegistry.loadPlugin(new ColorOsFluidPlugin());
        }
        return pluginRegistry;
    }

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
        ensurePluginRegistry(this);
        instance = this;
        nlsConnected = true;
        FileLogger.i(TAG, "NotificationListener connected");
        MediaIslandBridge.start(this, new android.content.ComponentName(this, SuperIslandListenerService.class));
        try {
            RfcommServerService.startIfPermitted(this);
        } catch (Exception e) {
            Log.w(TAG, "Could not start RfcommServerService from NLS: " + e.getMessage());
        }
        scanAndSyncActive(true);
    }

    @Override
    public void onListenerDisconnected() {
        if (instance == this) instance = null;
        nlsConnected = false;
        MediaIslandBridge.stop();
        for (Runnable r : expiryTasksByKey.values()) {
            mainHandler.removeCallbacks(r);
        }
        expiryTasksByKey.clear();
        Log.i(TAG, "NotificationListener disconnected");
        super.onListenerDisconnected();
    }

    private static boolean isIgnoredSelfOrWearPkg(String pkg) {
        if (pkg == null) return true;
        return pkg.startsWith("com.samsung.wearable.")
                || pkg.startsWith("com.samsung.android.app.watchmanager")
                || pkg.equals("com.samsung.android.gearoplugin")
                || pkg.startsWith("io.github.aragamiz.superisland2nowbar.");
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || isIgnoredSelfOrWearPkg(sbn.getPackageName())) return;
        processPosted(sbn, false, false);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn == null) return;
        ensurePluginRegistry(this).notifySourceRemoved(sbn);
        String rawKey = sbn.getKey();
        String mappedKey = sbnKeyToIslandKey.remove(rawKey);
        String key = (mappedKey != null && !mappedKey.isEmpty()) ? mappedKey : rawKey;
        if (mappedKey != null && sbnKeyToIslandKey.containsValue(key)) {
            Log.i(TAG, "Companion notification removed (" + rawKey + "), canonical island kept: " + key);
            return;
        }
        dismissedSigByKey.remove(key);
        expiredRemovedKeys.remove(key);
        lastSignatureByKey.remove(key);
        lastTimerWallByKey.remove(key);
        cancelExpiryTask(key);
        if (activeIslands.remove(key) != null) {
            Log.i(TAG, "Island REMOVED: " + key);
            if (!RfcommServerService.isWatchSleeping()) {
                sendRemoveToWatch(key);
            }
        }
    }

    public static void syncAllToWatch() {
        syncAllToWatch(true);
    }

    public static void syncOnReconnect() {
        syncAllToWatch(false);
    }

    private static void syncAllToWatch(boolean fromUser) {
        SuperIslandListenerService svc = instance;
        if (svc == null) {
            Log.w(TAG, "syncAllToWatch: NLS not connected");
            return;
        }
        if (!fromUser && !isAutoForwardEnabled(svc)) {
            return;
        }
        svc.scanAndSyncActive(true, fromUser);
        MediaIslandBridge.refreshNow(fromUser);
    }

    public static void onWatchDismissed(String key) {
        onWatchDismissed(key, false);
    }

    public static void onWatchDismissed(String key, boolean cancelPhoneNotif) {
        if (key == null || key.isEmpty()) return;
        SuperIslandListenerService svc = instance;
        if (svc == null) return;
        String sig = svc.lastSignatureByKey.get(key);
        svc.dismissedSigByKey.put(key, sig != null ? sig : "");
        svc.cancelExpiryTask(key);
        svc.activeIslands.remove(key);
        if (cancelPhoneNotif) {
            try {
                svc.cancelNotification(key);
            } catch (Throwable ignored) {}
            for (Map.Entry<String, String> e : new java.util.ArrayList<>(svc.sbnKeyToIslandKey.entrySet())) {
                if (key.equals(e.getValue())) {
                    try { svc.cancelNotification(e.getKey()); } catch (Throwable ignored) {}
                }
            }
        }
        FileLogger.i(TAG, "Suppressed dismissed island key=" + key + " cancelPhone=" + cancelPhoneNotif);
    }

    private void scanAndSyncActive(boolean forceSend) {
        scanAndSyncActive(forceSend, false);
    }

    private void scanAndSyncActive(boolean forceSend, boolean clearDismissed) {
        try {
            StatusBarNotification[] list = getActiveNotifications();
            if (list == null) return;
            Log.i(TAG, "Scanning " + list.length + " active notifications (force=" + forceSend + ")");
            for (StatusBarNotification sbn : list) {
                if (sbn != null && !isIgnoredSelfOrWearPkg(sbn.getPackageName())) {
                    processPosted(sbn, forceSend, clearDismissed);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "scanAndSyncActive error: " + e.getMessage());
        }
    }

    private void processPosted(StatusBarNotification sbn, boolean forceSend, boolean clearDismissed) {
        String pkg = sbn.getPackageName();
        String appLabel = getAppLabel(pkg);
        JSONObject payload = null;
        PluginRegistry reg = ensurePluginRegistry(this);
        if (reg.canAnyHandle(sbn)) {
            if (!forceSend && !isAutoForwardEnabled(this)) return;
            payload = reg.dispatchParse(sbn, appLabel);
        } else {
            payload = ChatIslandRuleEngine.tryParseChat(this, sbn, appLabel);
        }
        if (payload == null) return;

        String rawKey = sbn.getKey();
        String key = payload.optString("key", rawKey);
        if (key.isEmpty()) key = rawKey;
        sbnKeyToIslandKey.put(rawKey, key);
        long now = System.currentTimeMillis();
        boolean updatable = payload.optBoolean("updatable", true);
        int timeoutSec = payload.optInt("islandTimeoutSec", 0);
        boolean hasAutoExpire = !updatable && timeoutSec > 0 && timeoutSec <= 3600;
        long expireAtMs = hasAutoExpire ? (sbn.getPostTime() + timeoutSec * 1000L) : 0L;
        if (hasAutoExpire && now >= expireAtMs) {
            cancelExpiryTask(key);
            lastSignatureByKey.remove(key);
            boolean wasActive = activeIslands.remove(key) != null;
            if ((wasActive || (forceSend && RfcommServerService.isConnected())) && expiredRemovedKeys.add(key)) {
                FileLogger.i(TAG, "Skipping/removing expired island [" + sbn.getPackageName() + "] timeoutSec=" + timeoutSec);
                sendRemoveToWatch(key);
            }
            return;
        }
        expiredRemovedKeys.remove(key);

        // Exclude volatile phoneNowMs and smooth ±3.5s timerWallMs jitter from deduplication signature
        int tm = payload.optInt("timerMode");
        long curWall = (tm == 0) ? 0L : payload.optLong("timerWallMs");
        Long prevWall = lastTimerWallByKey.get(key);
        long sigWall = curWall;
        if (tm != 0 && prevWall != null && Math.abs(curWall - prevWall) < TIMER_WALL_JITTER_MS) {
            sigWall = prevWall;
        }
        String sig = payload.optString("title") + "|" + payload.optString("text") + "|"
                + payload.optString("shortText") + "|" + payload.optInt("progress") + "|"
                + payload.optInt("progressMax") + "|" + payload.optInt("progressPoints") + "|"
                + payload.optString("progressType") + "|" + tm + "|" + sigWall;

        if (clearDismissed) {
            dismissedSigByKey.remove(key);
        } else {
            String dismissedSig = dismissedSigByKey.get(key);
            if (dismissedSig != null && (dismissedSig.isEmpty() || dismissedSig.equals(sig))) {
                return;
            }
            if (dismissedSig != null) {
                dismissedSigByKey.remove(key);
            }
        }

        String rawFocus = sbn.getNotification().extras != null
                ? sbn.getNotification().extras.getString("miui.focus.param") : null;
        if (rawFocus != null && !sig.equals(lastSignatureByKey.get(key))) {
            FileLogger.i(TAG, "RAW_FOCUS [" + sbn.getPackageName() + "]: " + rawFocus);
        }

        String prev = lastSignatureByKey.get(key);
        activeIslands.put(key, payload);
        if (hasAutoExpire) {
            scheduleExpiryTask(key, sbn.getPostTime(), sig, expireAtMs - now);
        } else {
            cancelExpiryTask(key);
        }
        String scene = payload.optString("scene", "");
        String category = payload.optString("category", "");
        if (RfcommServerService.shouldSuppressForSleep(scene, category)) {
            lastSignatureByKey.remove(key);
            return;
        }
        if (!forceSend && sig.equals(prev)) {
            return;
        }
        Long lastSent = lastSentAtByKey.get(key);
        if (!forceSend && lastSent != null && (now - lastSent) < MIN_UPDATE_INTERVAL_MS) {
            return;
        }
        try {
            String logoMode = ChatIslandRuleEngine.getLogoMode(this);
            String iconB64 = LogoGenerator.resolveBadgeIconBase64(
                    this, sbn.getPackageName(), appLabel, payload.optString("colorReach", ""), logoMode);
            if (!iconB64.isEmpty()) payload.put("iconB64", iconB64);
        } catch (Exception ignored) {}
        lastSignatureByKey.put(key, sig);
        if (tm != 0 && sigWall > 0L) {
            lastTimerWallByKey.put(key, sigWall);
        } else {
            lastTimerWallByKey.remove(key);
        }
        lastSentAtByKey.put(key, now);
        forwardCount++;
        lastForwardedSummary = appLabel + " · " + payload.optString("shortText");
        FileLogger.i(TAG, "Forwarding island [" + sbn.getPackageName() + "] short=" + payload.optString("shortText")
                + " prog=" + payload.optInt("progress") + " type=" + payload.optString("progressType"));
        RfcommServerService.sendJson(payload);
    }

    private void scheduleExpiryTask(String key, long postTime, String sig, long delayMs) {
        cancelExpiryTask(key);
        long safeDelay = Math.max(1000L, delayMs);
        Runnable task = () -> {
            expiryTasksByKey.remove(key);
            if (!sig.equals(lastSignatureByKey.get(key))) return;
            dismissedSigByKey.put(key, sig);
            if (activeIslands.remove(key) != null) {
                FileLogger.i(TAG, "Auto-expired island key=" + key + " (postTime=" + postTime + ")");
                sendRemoveToWatch(key);
            }
        };
        expiryTasksByKey.put(key, task);
        mainHandler.postDelayed(task, safeDelay);
    }

    private void cancelExpiryTask(String key) {
        Runnable old = expiryTasksByKey.remove(key);
        if (old != null) mainHandler.removeCallbacks(old);
    }

    private static void sendRemoveToWatch(String key) {
        try {
            JSONObject rm = new JSONObject();
            rm.put("type", "island_remove");
            rm.put("key", key);
            RfcommServerService.sendJson(rm);
        } catch (Exception ignored) {}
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
