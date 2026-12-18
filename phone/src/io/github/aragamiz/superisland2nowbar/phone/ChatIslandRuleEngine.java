package io.github.aragamiz.superisland2nowbar.phone;

import android.app.Notification;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Parcelable;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Non-root IM Chat Notification -> Watch Island rule engine.
 * Supports target IM app selection, "all" vs "keyword" mode, coexisting include/exclude rules,
 * and globalized multi-language time/schedule matching (defaults: "@", "ok", time expressions).
 */
public final class ChatIslandRuleEngine {
    public static final String PREFS = "si2nb_prefs";
    public static final String MODE_ALL = "all";
    public static final String MODE_KEYWORD = "keyword";

    private static final String KEY_LOGO_MODE = "logo_mode";
    private static final String KEY_MEDIA_ENABLED = "media_enabled";
    private static final String KEY_CHAT_ENABLED = "chat_enabled";
    private static final String KEY_CHAT_MODE = "chat_mode";
    private static final String KEY_INCLUDE_KW = "chat_include_kw";
    private static final String KEY_EXCLUDE_KW = "chat_exclude_kw";
    private static final String KEY_MATCH_TIME = "chat_match_time";
    private static final String KEY_TARGET_PKGS = "chat_target_pkgs";
    private static final String KEY_AUTO_EXPIRE_SEC = "chat_auto_expire_sec";
    private static final String KEY_CLEAR_PHONE_ON_DISMISS = "clear_phone_on_watch_dismiss";

    public static final String DEFAULT_INCLUDE_KEYWORDS = "@, ok";
    public static final String DEFAULT_EXCLUDE_KEYWORDS = "";

    public static final class AppPreset {
        public final String pkg;
        public final String label;
        public final String colorHex;

        AppPreset(String pkg, String label, String colorHex) {
            this.pkg = pkg;
            this.label = label;
            this.colorHex = colorHex;
        }
    }

    public static final List<AppPreset> BUILTIN_PRESETS = Arrays.asList(
            new AppPreset("com.tencent.mm", "微信 WeChat", "#07C160"),
            new AppPreset("com.tencent.mobileqq", "QQ", "#12B7F5"),
            new AppPreset("com.tencent.tim", "TIM", "#12B7F5"),
            new AppPreset("com.tencent.wework", "企业微信 WeCom", "#2979FF"),
            new AppPreset("com.ss.android.lark", "飞书 Feishu", "#3370FF"),
            new AppPreset("com.larksuite.suite", "Lark International", "#3370FF"),
            new AppPreset("com.alibaba.android.rimet", "钉钉 DingTalk", "#0089FF"),
            new AppPreset("com.whatsapp", "WhatsApp", "#25D366"),
            new AppPreset("com.whatsapp.w4b", "WhatsApp Business", "#25D366"),
            new AppPreset("org.telegram.messenger", "Telegram", "#26A5E4"),
            new AppPreset("org.telegram.messenger.web", "Telegram Web/Direct", "#26A5E4"),
            new AppPreset("org.thunderdog.challegram", "Telegram X", "#26A5E4"),
            new AppPreset("com.discord", "Discord", "#5865F2"),
            new AppPreset("com.Slack", "Slack", "#611F69"),
            new AppPreset("jp.naver.line.android", "LINE", "#06C755"),
            new AppPreset("com.microsoft.teams", "Microsoft Teams", "#5059C9"),
            new AppPreset("org.thoughtcrime.securesms", "Signal", "#3A76F0"),
            new AppPreset("com.google.android.apps.messaging", "Google Messages", "#1A73E8"),
            new AppPreset("com.android.mms", "系统短信", "#1A73E8")
    );

    private static final Map<String, String> PRESET_COLORS = new LinkedHashMap<>();
    static {
        for (AppPreset p : BUILTIN_PRESETS) {
            PRESET_COLORS.put(p.pkg, p.colorHex);
        }
    }

    // Globalized time/schedule detectors (24h/12h numeric clocks + CJK/EN/JA/KO time words)
    private static final Pattern TIME_COLON = Pattern.compile("(?<!\\d)(?:[01]?\\d|2[0-3])[:：][0-5]\\d(?!\\d)");
    private static final Pattern TIME_AMPM = Pattern.compile("(?i)\\b(?:1[0-2]|0?[1-9])(?::[0-5]\\d)?\\s?(?:am|pm|a\\.m\\.|p\\.m\\.)\\b");
    private static final Pattern TIME_CJK = Pattern.compile("(?:\\d{1,2}|[一二两三四五六七八九十]{1,2})\\s*[点時时](?:\\s*[半整刻]|\\s*\\d{1,2}\\s*分?)?");
    private static final Pattern TIME_CJK_WORDS = Pattern.compile("(?:今天|明天|后天|今晚|明晚|明早|早上|上午|中午|下午|晚上|凌晨|周[一二三四五六日天]|星期[一二三四五六日天])");
    private static final Pattern TIME_GLOBAL_WORDS = Pattern.compile("(?i)\\b(?:today|tonight|tomorrow|this morning|this afternoon|this evening|o'clock|noon|midnight)\\b|\\bin\\s+\\d+\\s*(?:m|min|mins|minute|minutes|h|hr|hrs|hour|hours)\\b");
    private static final Pattern TIME_JA_KO = Pattern.compile("(?:今日|明日|今夜|오늘|내일|\\d{1,2}시(?:\\s?\\d{1,2}분)?|\\d+\\s*(?:分钟后|小时后|分鐘後|小時後|분\\s*후|分後))");

    private ChatIslandRuleEngine() {}

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getLogoMode(Context ctx) {
        return prefs(ctx).getString(KEY_LOGO_MODE, "extracted");
    }

    public static void setLogoMode(Context ctx, String mode) {
        prefs(ctx).edit().putString(KEY_LOGO_MODE, "monogram".equals(mode) ? "monogram" : "extracted").apply();
    }

    public static boolean isMediaEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_MEDIA_ENABLED, true);
    }

    public static void setMediaEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_MEDIA_ENABLED, enabled).apply();
    }

    public static boolean isClearPhoneOnWatchDismiss(Context ctx) {
        return prefs(ctx).getBoolean(KEY_CLEAR_PHONE_ON_DISMISS, false);
    }

    public static void setClearPhoneOnWatchDismiss(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_CLEAR_PHONE_ON_DISMISS, enabled).apply();
    }

    public static boolean isChatEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_CHAT_ENABLED, true);
    }

    public static void setChatEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_CHAT_ENABLED, enabled).apply();
    }

    public static String getChatMode(Context ctx) {
        String m = prefs(ctx).getString(KEY_CHAT_MODE, MODE_KEYWORD);
        return MODE_ALL.equals(m) ? MODE_ALL : MODE_KEYWORD;
    }

    public static void setChatMode(Context ctx, String mode) {
        prefs(ctx).edit().putString(KEY_CHAT_MODE, MODE_ALL.equals(mode) ? MODE_ALL : MODE_KEYWORD).apply();
    }

    public static boolean isMatchTimeEnabled(Context ctx) {
        return prefs(ctx).getBoolean(KEY_MATCH_TIME, true);
    }

    public static void setMatchTimeEnabled(Context ctx, boolean enabled) {
        prefs(ctx).edit().putBoolean(KEY_MATCH_TIME, enabled).apply();
    }

    public static String getIncludeKeywordsRaw(Context ctx) {
        return prefs(ctx).getString(KEY_INCLUDE_KW, DEFAULT_INCLUDE_KEYWORDS);
    }

    public static void setIncludeKeywordsRaw(Context ctx, String raw) {
        prefs(ctx).edit().putString(KEY_INCLUDE_KW, raw == null ? "" : raw.trim()).apply();
    }

    public static String getExcludeKeywordsRaw(Context ctx) {
        return prefs(ctx).getString(KEY_EXCLUDE_KW, DEFAULT_EXCLUDE_KEYWORDS);
    }

    public static void setExcludeKeywordsRaw(Context ctx, String raw) {
        prefs(ctx).edit().putString(KEY_EXCLUDE_KW, raw == null ? "" : raw.trim()).apply();
    }

    public static int getAutoExpireSec(Context ctx) {
        return prefs(ctx).getInt(KEY_AUTO_EXPIRE_SEC, 180);
    }

    public static void setAutoExpireSec(Context ctx, int sec) {
        prefs(ctx).edit().putInt(KEY_AUTO_EXPIRE_SEC, Math.max(0, sec)).apply();
    }

    public static Set<String> getTargetPackages(Context ctx) {
        String raw = prefs(ctx).getString(KEY_TARGET_PKGS, null);
        Set<String> out = new LinkedHashSet<>();
        if (raw == null) {
            for (AppPreset p : BUILTIN_PRESETS) out.add(p.pkg);
            return out;
        }
        for (String s : raw.split("[,;\\n\\r]+")) {
            String t = s.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    public static void setTargetPackages(Context ctx, Set<String> pkgs) {
        String joined = pkgs == null ? "" : TextUtils.join(",", pkgs);
        prefs(ctx).edit().putString(KEY_TARGET_PKGS, joined).apply();
    }

    public static List<String> parseKeywordList(String raw) {
        List<String> list = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return list;
        for (String part : raw.split("[,，;；\\n\\r]+")) {
            String k = part.trim();
            if (!k.isEmpty()) list.add(k);
        }
        return list;
    }

    public static boolean containsTimeExpression(String text) {
        if (text == null || text.isEmpty()) return false;
        return TIME_COLON.matcher(text).find()
                || TIME_AMPM.matcher(text).find()
                || TIME_CJK.matcher(text).find()
                || TIME_CJK_WORDS.matcher(text).find()
                || TIME_GLOBAL_WORDS.matcher(text).find()
                || TIME_JA_KO.matcher(text).find();
    }

    private static boolean matchesKeywordToken(String haystack, String token) {
        if (token.isEmpty()) return false;
        // For short pure ASCII word tokens like "ok", guard against substrings inside unrelated English words ("book")
        if (token.matches("[A-Za-z0-9_]{2,}")) {
            Pattern p = Pattern.compile("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(token) + "(?![A-Za-z0-9_])");
            return p.matcher(haystack).find();
        }
        return haystack.toLowerCase(Locale.ROOT).contains(token.toLowerCase(Locale.ROOT));
    }

    public static String matchReason(Context ctx, String pkg, Notification n, String title, String text) {
        if (n == null || !isChatEnabled(ctx)) return null;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return null;
        if (!getTargetPackages(ctx).contains(pkg)) return null;

        String combined = ((title != null ? title : "") + " " + (text != null ? text : "")).trim();
        if (combined.isEmpty()) return null;

        // Coexisting blocklist ALWAYS takes precedence even in MODE_ALL
        for (String ex : parseKeywordList(getExcludeKeywordsRaw(ctx))) {
            if (matchesKeywordToken(combined, ex)) {
                return null;
            }
        }

        if (MODE_ALL.equals(getChatMode(ctx))) {
            return ctx.getString(R.string.reason_all);
        }

        for (String inc : parseKeywordList(getIncludeKeywordsRaw(ctx))) {
            if (matchesKeywordToken(combined, inc)) {
                return ctx.getString(R.string.reason_kw_fmt, inc);
            }
        }
        if (isMatchTimeEnabled(ctx) && containsTimeExpression(combined)) {
            return ctx.getString(R.string.reason_time);
        }
        return null;
    }

    public static JSONObject tryParseChat(Context ctx, StatusBarNotification sbn, String appLabel) {
        if (sbn == null || sbn.getNotification() == null) return null;
        Notification n = sbn.getNotification();
        Bundle ex = n.extras != null ? n.extras : new Bundle();
        String title = safeStr(ex.getCharSequence(Notification.EXTRA_TITLE));
        String text = extractLatestChatText(ex);
        if (title.isEmpty()) title = appLabel;

        String pkg = sbn.getPackageName();
        String reason = matchReason(ctx, pkg, n, title, text);
        if (reason == null) return null;

        String colorHex = PRESET_COLORS.getOrDefault(pkg, "#07C160");
        String shortBody = text.isEmpty() ? title : text;
        String shortText = (!title.equals(appLabel) && !title.isEmpty())
                ? (compact(title, 6) + ": " + compact(shortBody, 11))
                : compact(shortBody, 16);

        int expireSec = getAutoExpireSec(ctx);
        try {
            JSONObject out = new JSONObject();
            out.put("type", "island_post");
            out.put("key", sbn.getKey());
            out.put("pkg", pkg);
            out.put("app", appLabel);
            out.put("source", "chat_rule");
            out.put("scene", "chat");
            out.put("title", title);
            out.put("text", text.isEmpty() ? title : (text + " · [" + reason + "]"));
            out.put("shortText", shortText);
            out.put("progress", -1);
            out.put("progressMax", 100);
            out.put("progressPoints", -1);
            out.put("progressType", "none");
            out.put("colorReach", colorHex);
            out.put("timerMode", 0);
            out.put("timerWallMs", 0L);
            out.put("phoneNowMs", System.currentTimeMillis());
            out.put("updatable", false);
            out.put("islandTimeoutSec", expireSec);
            out.put("category", Notification.CATEGORY_MESSAGE);
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    private static String extractLatestChatText(Bundle ex) {
        try {
            Parcelable[] msgs = ex.getParcelableArray(Notification.EXTRA_MESSAGES);
            if (msgs != null && msgs.length > 0) {
                Parcelable last = msgs[msgs.length - 1];
                if (last instanceof Bundle) {
                    Bundle b = (Bundle) last;
                    String msgTxt = safeStr(b.getCharSequence("text"));
                    String sender = safeStr(b.getCharSequence("sender"));
                    if (!msgTxt.isEmpty()) {
                        return sender.isEmpty() ? msgTxt : (sender + ": " + msgTxt);
                    }
                }
            }
        } catch (Throwable ignored) {}
        String big = safeStr(ex.getCharSequence(Notification.EXTRA_BIG_TEXT));
        String plain = safeStr(ex.getCharSequence(Notification.EXTRA_TEXT));
        return big.length() > plain.length() ? big : plain;
    }

    public static String summaryLine(Context ctx) {
        if (!isChatEnabled(ctx)) return ctx.getString(R.string.chat_summary_off);
        String modeStr = ctx.getString(MODE_ALL.equals(getChatMode(ctx))
                ? R.string.chat_mode_all_short : R.string.chat_mode_rule_short);
        String timeStr = isMatchTimeEnabled(ctx) ? ctx.getString(R.string.chat_time_short) : "";
        String exRaw = getExcludeKeywordsRaw(ctx);
        String exStr = exRaw.isEmpty() ? "" : ctx.getString(R.string.chat_summary_exclude_fmt, exRaw);
        return ctx.getString(R.string.chat_summary_on_fmt, modeStr, timeStr, getTargetPackages(ctx).size(), exStr);
    }

    private static String compact(String s, int maxLen) {
        if (s == null) return "";
        String t = s.replace('\n', ' ').trim();
        return t.length() <= maxLen ? t : (t.substring(0, Math.max(1, maxLen - 1)) + "…");
    }

    private static String safeStr(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
