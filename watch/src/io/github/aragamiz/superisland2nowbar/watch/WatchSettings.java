package io.github.aragamiz.superisland2nowbar.watch;

import android.content.Context;
import android.content.SharedPreferences;

public final class WatchSettings {
    private static final String PREFS = "si2nb_watch_prefs";
    private static final String KEY_DETAIL_STYLE = "detail_style";
    private static final String KEY_SLEEP_PAUSE = "sleep_pause_enabled";
    private static final String KEY_SLEEP_ALLOW_CRITICAL = "sleep_allow_critical";
    public static final String STYLE_CIRCULAR = "circular";
    public static final String STYLE_CARD = "card";

    private WatchSettings() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getDetailStyle(Context ctx) {
        String s = prefs(ctx).getString(KEY_DETAIL_STYLE, STYLE_CIRCULAR);
        return STYLE_CARD.equals(s) ? STYLE_CARD : STYLE_CIRCULAR;
    }

    public static void setDetailStyle(Context ctx, String style) {
        prefs(ctx).edit().putString(KEY_DETAIL_STYLE, STYLE_CARD.equals(style) ? STYLE_CARD : STYLE_CIRCULAR).apply();
    }

    public static boolean isSleepPauseEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_SLEEP_PAUSE, true);
    }

    public static void setSleepPauseEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_SLEEP_PAUSE, enabled).apply();
    }

    public static boolean isSleepAllowCritical(Context ctx) {
        return prefs(ctx).getBoolean(KEY_SLEEP_ALLOW_CRITICAL, true);
    }

    public static void setSleepAllowCritical(Context ctx, boolean allow) {
        prefs(ctx).edit().putBoolean(KEY_SLEEP_ALLOW_CRITICAL, allow).apply();
    }
}
