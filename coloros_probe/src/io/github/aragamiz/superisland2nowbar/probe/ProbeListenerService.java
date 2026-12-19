package io.github.aragamiz.superisland2nowbar.probe;

import android.app.Notification;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import io.github.aragamiz.superisland2nowbar.plugin.ColorOsFluidPlugin;
import io.github.aragamiz.superisland2nowbar.plugin.PluginHostContext;
import io.github.aragamiz.superisland2nowbar.plugin.PluginRegistry;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Diagnostic NotificationListenerService for ColorOS 15/16 Fluid Cloud testing.
 * Captures posted/removed/active notifications and runs them through PluginRegistry.
 */
public class ProbeListenerService extends NotificationListenerService {
    private static final String TAG = "NLS";
    private static volatile ProbeListenerService instance;
    public static volatile boolean connected = false;
    public static volatile boolean captureAll = false;

    private static PluginRegistry registry;

    private static final Set<String> WATCH_PKGS = new HashSet<>(Arrays.asList(
            "com.coloros.alarmclock",
            "com.oplus.screenrecorder",
            "com.coloros.soundrecorder",
            "com.android.incallui",
            "com.heytap.health",
            "com.sankuai.meituan",
            "com.sdu.didi.psnger",
            "com.autonavi.minimap",
            "com.taobao.taobao",
            "com.jingdong.app.mall",
            "com.cainiao.wireless"
    ));

    public static synchronized PluginRegistry ensureRegistry(Context ctx) {
        if (registry == null) {
            final Context appCtx = ctx.getApplicationContext();
            PluginHostContext host = new PluginHostContext() {
                @Override
                public Context getAppContext() {
                    return appCtx;
                }

                @Override
                public void log(String pluginId, String message) {
                    ProbeLogger.log("PLUGIN:" + pluginId, message);
                }
            };
            registry = new PluginRegistry(host);
            registry.loadPlugin(new ColorOsFluidPlugin());
        }
        return registry;
    }

    public static boolean toggleColorOsPlugin(Context ctx) {
        PluginRegistry reg = ensureRegistry(ctx);
        if (reg.isLoaded(ColorOsFluidPlugin.ID)) {
            reg.unloadPlugin(ColorOsFluidPlugin.ID);
            return false;
        } else {
            reg.loadPlugin(new ColorOsFluidPlugin());
            return true;
        }
    }

    public static void snapshotActive() {
        ProbeListenerService svc = instance;
        if (svc == null) {
            ProbeLogger.log(TAG, "Cannot snapshot: NLS not connected yet.");
            return;
        }
        try {
            StatusBarNotification[] list = svc.getActiveNotifications();
            if (list == null) {
                ProbeLogger.log(TAG, "getActiveNotifications() returned null");
                return;
            }
            ProbeLogger.log(TAG, "=== SNAPSHOT ACTIVE (" + list.length + " total, captureAll=" + captureAll + ") ===");
            int shown = 0;
            for (StatusBarNotification sbn : list) {
                if (sbn == null) continue;
                if (captureAll || svc.isInteresting(sbn)) {
                    svc.dumpSbn("ACTIVE", sbn);
                    shown++;
                }
            }
            ProbeLogger.log(TAG, "=== SNAPSHOT DONE (dumped " + shown + "/" + list.length + ") ===");
        } catch (Throwable t) {
            ProbeLogger.log(TAG, "snapshot error: " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        connected = true;
        ensureRegistry(this);
        ProbeLogger.log(TAG, "NotificationListener CONNECTED");
        snapshotActive();
    }

    @Override
    public void onListenerDisconnected() {
        if (instance == this) instance = null;
        connected = false;
        ProbeLogger.log(TAG, "NotificationListener DISCONNECTED");
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || getPackageName().equals(sbn.getPackageName())) return;
        if (captureAll || isInteresting(sbn)) {
            dumpSbn("POST", sbn);
        }
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn == null || getPackageName().equals(sbn.getPackageName())) return;
        if (captureAll || isInteresting(sbn)) {
            ProbeLogger.log("REMOVE", sbn.getPackageName()
                    + " id=" + sbn.getId() + " tag=" + sbn.getTag() + " key=" + sbn.getKey());
        }
    }

    private boolean isInteresting(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (WATCH_PKGS.contains(pkg)) return true;
        Notification n = sbn.getNotification();
        if (n == null) return false;
        if ((n.flags & Notification.FLAG_ONGOING_EVENT) != 0) return true;
        if ((n.flags & 0x00010000) != 0) return true; // FLAG_PROMOTED_ONGOING
        Bundle ex = n.extras;
        if (ex == null) return false;
        for (String k : ex.keySet()) {
            String kl = k.toLowerCase();
            if (kl.contains("fluid") || kl.contains("livealert") || kl.contains("live_alert")
                    || kl.contains("seedling") || kl.contains("capsule") || kl.contains("promoted")
                    || kl.contains("focus") || kl.contains("progress")) {
                return true;
            }
        }
        return false;
    }

    private void dumpSbn(String event, StatusBarNotification sbn) {
        Notification n = sbn.getNotification();
        Bundle ex = n.extras;
        String pkg = sbn.getPackageName();
        String appLabel = getAppLabel(pkg);
        StringBuilder sb = new StringBuilder();
        sb.append(pkg).append(" (").append(appLabel).append(")")
                .append(" id=").append(sbn.getId())
                .append(" tag=").append(sbn.getTag())
                .append(" ch=").append(n.getChannelId())
                .append(" cat=").append(n.category)
                .append(" flags=0x").append(Integer.toHexString(n.flags))
                .append(" ongoing=").append(sbn.isOngoing())
                .append(" when=").append(n.when);

        PluginRegistry reg = ensureRegistry(this);
        JSONObject parsed = reg.dispatchParse(sbn, appLabel);
        if (parsed != null) {
            sb.append("\n  >> PLUGIN_MATCH: ").append(parsed.toString());
        } else {
            sb.append("\n  >> PLUGIN_MATCH: <none>");
        }

        if (ex != null) {
            sb.append("\n  >> EXTRAS (").append(ex.size()).append(" keys):");
            for (String k : ex.keySet()) {
                Object val;
                try {
                    val = ex.get(k);
                } catch (Throwable t) {
                    val = "<err:" + t.getClass().getSimpleName() + ">";
                }
                sb.append("\n     ").append(k).append(" = ").append(formatVal(val));
            }
        }
        ProbeLogger.log(event, sb.toString());
    }

    private String formatVal(Object v) {
        if (v == null) return "null";
        String s;
        if (v instanceof CharSequence || v instanceof Number || v instanceof Boolean) {
            s = String.valueOf(v);
        } else {
            s = "(" + v.getClass().getSimpleName() + ") " + String.valueOf(v);
        }
        if (s.length() > 400) {
            return s.substring(0, 400) + "...(len=" + s.length() + ")";
        }
        return s.replace('\n', ' ');
    }

    private String getAppLabel(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence l = pm.getApplicationLabel(ai);
            return l == null ? pkg : l.toString();
        } catch (Throwable t) {
            return pkg;
        }
    }
}
