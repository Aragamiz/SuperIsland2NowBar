package io.github.aragamiz.superisland2nowbar.probe;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

import java.lang.reflect.Method;

/**
 * Safely checks non-root readability of ColorOS Fluid Cloud / Pantanal UMS Settings,
 * ContentProviders, OplusFeatureConfigManager flags, and target system package versions.
 */
public final class SystemProbe {
    private static final String TAG = "SYS_PROBE";

    private static final String[] FEATURES = {
            "oplus.software.support_fluid_entry",
            "oplus.software.fluid_replace_ntf",
            "oplus.software.support.mini_capsule",
            "oplus.software.support_lite_livealert",
            "oppo.sys.light.func",
            "oplus.software.product.oh_light"
    };

    private static final String[] PKGS = {
            "com.oplus.pantanal.ums",
            "com.coloros.alarmclock",
            "com.oplus.screenrecorder",
            "com.coloros.soundrecorder",
            "com.android.systemui"
    };

    private static final String[] AUTHORITIES = {
            "com.oplus.pantanal.ums.IntentProvider",
            "com.oplus.pantanal.ums.cardservice.provider.CardServiceServerProvider",
            "com.oplus.pantanal.ums.cardService.provider",
            "com.oplus.pantanal.ums.cardservice.provider.CardServiceClientProvider",
            "com.oplus.card.server.systemui.provider",
            "com.oplus.notificationintentprovider"
    };

    private SystemProbe() {}

    public static void runAll(Context ctx) {
        ProbeLogger.log(TAG, "=== DEVICE ===");
        ProbeLogger.log(TAG, "Brand=" + Build.BRAND + " Model=" + Build.MODEL
                + " Device=" + Build.DEVICE + " Android=" + Build.VERSION.RELEASE
                + " (SDK " + Build.VERSION.SDK_INT + ") Display=" + Build.DISPLAY);

        probePackages(ctx);
        probeFeatures(ctx);
        probeSettings(ctx);
        probeProviders(ctx);
        ProbeLogger.log(TAG, "=== PROBE DONE ===");
    }

    private static void probePackages(Context ctx) {
        ProbeLogger.log(TAG, "--- PACKAGES ---");
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : PKGS) {
            try {
                PackageInfo pi = pm.getPackageInfo(pkg, 0);
                ProbeLogger.log(TAG, pkg + " => v" + pi.versionName + " (" + pi.getLongVersionCode() + ")");
            } catch (Throwable t) {
                ProbeLogger.log(TAG, pkg + " => ERR: " + shortErr(t));
            }
        }
    }

    private static void probeFeatures(Context ctx) {
        ProbeLogger.log(TAG, "--- FEATURES ---");
        PackageManager pm = ctx.getPackageManager();
        Object oplusMgr = null;
        Method hasFeat = null;
        try {
            Class<?> cls = Class.forName("com.oplus.content.OplusFeatureConfigManager");
            Method getInst = cls.getMethod("getInstance");
            oplusMgr = getInst.invoke(null);
            hasFeat = cls.getMethod("hasFeature", String.class);
        } catch (Throwable t) {
            ProbeLogger.log(TAG, "OplusFeatureConfigManager unavailable: " + shortErr(t));
        }
        for (String feat : FEATURES) {
            boolean pmVal = false;
            try { pmVal = pm.hasSystemFeature(feat); } catch (Throwable ignored) {}
            String oplusVal = "n/a";
            if (oplusMgr != null && hasFeat != null) {
                try {
                    oplusVal = String.valueOf(hasFeat.invoke(oplusMgr, feat));
                } catch (Throwable t) {
                    oplusVal = "ERR:" + shortErr(t);
                }
            }
            ProbeLogger.log(TAG, feat + " => pm=" + pmVal + ", oplusCfg=" + oplusVal);
        }
    }

    private static void probeSettings(Context ctx) {
        ProbeLogger.log(TAG, "--- SETTINGS ---");
        ContentResolver cr = ctx.getContentResolver();
        safeGlobal(cr, "system_ui_seedling_card");
        safeGlobal(cr, "fluid_seeding_notification_default");
        safeSystem(cr, "fluid_seeding_notification");
        safeSystem(cr, "mini_capsule_switch");
        safeSystem(cr, "mini_capsule_timer_switch");
    }

    private static void safeGlobal(ContentResolver cr, String key) {
        try {
            String v = Settings.Global.getString(cr, key);
            ProbeLogger.log(TAG, "Global." + key + " => " + clip(v));
        } catch (Throwable t) {
            ProbeLogger.log(TAG, "Global." + key + " => ERR: " + shortErr(t));
        }
    }

    private static void safeSystem(ContentResolver cr, String key) {
        try {
            String v = Settings.System.getString(cr, key);
            ProbeLogger.log(TAG, "System." + key + " => " + clip(v));
        } catch (Throwable t) {
            ProbeLogger.log(TAG, "System." + key + " => ERR: " + shortErr(t));
        }
    }

    private static void probeProviders(Context ctx) {
        ProbeLogger.log(TAG, "--- PROVIDERS (non-root read test) ---");
        ContentResolver cr = ctx.getContentResolver();
        for (String auth : AUTHORITIES) {
            Uri uri = Uri.parse("content://" + auth);
            String qRes;
            try (Cursor c = cr.query(uri, null, null, null, null)) {
                qRes = (c == null) ? "null cursor" : ("rows=" + c.getCount() + " cols=" + c.getColumnCount());
            } catch (Throwable t) {
                qRes = "ERR: " + shortErr(t);
            }
            String cRes;
            try {
                Bundle b = cr.call(uri, "ping", null, null);
                cRes = (b == null) ? "null bundle" : ("keys=" + b.keySet());
            } catch (Throwable t) {
                cRes = "ERR: " + shortErr(t);
            }
            ProbeLogger.log(TAG, auth + " | query=[" + qRes + "] | call(ping)=[" + cRes + "]");
        }
    }

    private static String clip(String s) {
        if (s == null) return "<null>";
        if (s.length() > 300) return s.substring(0, 300) + "...(len=" + s.length() + ")";
        return s;
    }

    private static String shortErr(Throwable t) {
        String m = t.getMessage();
        return t.getClass().getSimpleName() + (m == null ? "" : (": " + m));
    }
}
