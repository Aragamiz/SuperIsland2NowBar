package io.github.aragamiz.superisland2nowbar.watch;

import android.app.Notification;
import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

/**
 * Observes Watch Sleep/Bedtime Mode system settings zero-polling via ContentObserver
 * so the phone stops sending non-critical island updates over Bluetooth while sleeping.
 */
public final class SleepModeMonitor {
    private static final String TAG = "SI2NB_Watch";
    private static final String KEY_SAMSUNG_BEDTIME = "setting_bedtime_mode_running_state";
    private static final String KEY_WEAR_BEDTIME = "bedtime_mode";

    private static volatile boolean started = false;
    private static ContentObserver observer;

    private SleepModeMonitor() {}

    public static synchronized void start(Context ctx) {
        if (started || ctx == null) return;
        Context appCtx = ctx.getApplicationContext();
        ContentResolver cr = appCtx.getContentResolver();
        observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                boolean active = isEffectiveSleeping(appCtx);
                Log.i(TAG, "Bedtime setting changed (" + uri + "), sleeping=" + active);
                RfcommClientService.sendSleepState(appCtx);
            }
        };
        registerQuietly(cr, Settings.Global.getUriFor(KEY_SAMSUNG_BEDTIME));
        registerQuietly(cr, Settings.Global.getUriFor(KEY_WEAR_BEDTIME));
        started = true;
    }

    private static void registerQuietly(ContentResolver cr, Uri uri) {
        if (uri == null || observer == null) return;
        try {
            cr.registerContentObserver(uri, false, observer);
        } catch (Throwable t) {
            Log.w(TAG, "registerContentObserver failed for " + uri + ": " + t.getMessage());
        }
    }

    public static boolean isBedtimeActive(Context ctx) {
        if (ctx == null) return false;
        ContentResolver cr = ctx.getContentResolver();
        return getGlobalInt(cr, KEY_SAMSUNG_BEDTIME) == 1
                || getGlobalInt(cr, KEY_WEAR_BEDTIME) == 1;
    }

    public static boolean isEffectiveSleeping(Context ctx) {
        return ctx != null && WatchSettings.isSleepPauseEnabled(ctx) && isBedtimeActive(ctx);
    }

    public static String getReason(Context ctx) {
        if (ctx == null) return "none";
        ContentResolver cr = ctx.getContentResolver();
        if (getGlobalInt(cr, KEY_SAMSUNG_BEDTIME) == 1) return "samsung_bedtime";
        if (getGlobalInt(cr, KEY_WEAR_BEDTIME) == 1) return "wear_bedtime";
        return "none";
    }

    public static boolean isCritical(String scene, String category) {
        if ("alarm".equals(scene) || "call".equals(scene)) return true;
        return Notification.CATEGORY_ALARM.equals(category)
                || Notification.CATEGORY_CALL.equals(category);
    }

    public static boolean shouldDropIncoming(Context ctx, String scene, String category) {
        if (!isEffectiveSleeping(ctx)) return false;
        if (WatchSettings.isSleepAllowCritical(ctx) && isCritical(scene, category)) return false;
        return true;
    }

    private static int getGlobalInt(ContentResolver cr, String key) {
        try {
            return Settings.Global.getInt(cr, key, 0);
        } catch (Throwable ignored) {
            return 0;
        }
    }
}
