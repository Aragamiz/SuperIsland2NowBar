package io.github.aragamiz.superisland2nowbar.phone.plugin;

import android.app.Notification;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ColorOS / OxygenOS 15 & 16 Fluid Cloud adapter plugin (non-root).
 * Verified on OnePlus 12 (PJD110_16.0.2.400(CN01), Android 16 / SDK 36):
 *  - System apps (Clock timer/stopwatch, recorders, etc.) still deliver companion notifications
 *    with extras["op_fluid_serviceId"] even when fluid_replace_ntf=true (NOTE: isOngoing() can be false!).
 *  - Settings.System["fluid_seeding_notification"] is non-root readable and lists system fluid map.
 *  - LightOS / promoted notifications use oplus.livealert.* / android.requestPromotedOngoing.
 *  - Third-party navigation (e.g. Amap) provides a simplified ongoing navigation notification.
 */
public final class ColorOsFluidPlugin implements IslandSourcePlugin {
    public static final String ID = "coloros_fluid";
    private static final int FLAG_PROMOTED_ONGOING = 0x00010000;
    private static final Pattern HMS_PATTERN = Pattern.compile("\\b(?:(\\d{1,2}):)?(\\d{1,2}):(\\d{2})\\b");

    private static final Set<String> TIMER_SERVICE_IDS = new HashSet<>(Arrays.asList("268451854", "268451943"));
    private static final Set<String> STOPWATCH_SERVICE_IDS = new HashSet<>(Arrays.asList("268451930", "268451950"));

    private PluginHostContext host;
    private final Map<String, Set<Integer>> fluidMapNotifIds = new HashMap<>();
    private final Map<String, CachedTimer> cachedTimersByServiceId = new HashMap<>();

    private static final class CachedTimer {
        final long endWallMs;
        final String title;
        CachedTimer(long endWallMs, String title) {
            this.endWallMs = endWallMs;
            this.title = title;
        }
    }

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "ColorOS 15/16 流体云插件";
    }

    @Override
    public String getVersion() {
        return "0.2.2-beta";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public void onLoad(PluginHostContext host) {
        this.host = host;
        loadFluidMapFromSettings();
    }

    @Override
    public void onUnload() {
        fluidMapNotifIds.clear();
        cachedTimersByServiceId.clear();
        this.host = null;
    }

    private void loadFluidMapFromSettings() {
        fluidMapNotifIds.clear();
        if (host == null || host.getAppContext() == null) return;
        try {
            String raw = Settings.System.getString(
                    host.getAppContext().getContentResolver(), "fluid_seeding_notification");
            if (raw == null || raw.isEmpty()) return;
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String pkg = o.optString("pkg", "");
                JSONArray ids = o.optJSONArray("notificationIds");
                if (pkg.isEmpty() || ids == null) continue;
                Set<Integer> set = fluidMapNotifIds.get(pkg);
                if (set == null) {
                    set = new HashSet<>();
                    fluidMapNotifIds.put(pkg, set);
                }
                for (int j = 0; j < ids.length(); j++) {
                    set.add(ids.optInt(j));
                }
            }
            host.log(ID, "Loaded fluid_seeding_notification map for " + fluidMapNotifIds.size() + " pkgs");
        } catch (Throwable t) {
            host.log(ID, "fluid_seeding_notification unreadable: " + t.getMessage());
        }
    }

    @Override
    public boolean canHandle(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return false;
        Notification n = sbn.getNotification();
        Bundle ex = n.extras;
        if (ex == null) return false;

        String pkg = sbn.getPackageName();
        if (pkg != null && (pkg.startsWith("com.samsung.") || pkg.startsWith("io.github.aragamiz."))) {
            return false;
        }

        // 1. LightOS / LiveAlert explicit payloads
        if (ex.containsKey("oplus.livealert.capsule")
                || ex.containsKey("oplus.livealert.card")
                || ex.containsKey("oplusLiveAlertAppConfig")) {
            return true;
        }
        if (ex.getBoolean("android.requestPromotedOngoing", false)) {
            return true;
        }

        String ch = n.getChannelId();
        String serviceId = ex.getString("op_fluid_serviceId");
        // Skip bare Stopwatch FGS keepalive (-1016 "Clock is running."),
        // but ALLOW Timer FGS keepalive (-1014, serviceId 268451854/268451943) because ColorOS cancels -1127 when Pantanal takes over!
        if ("clock_foreground_service_channel_id".equals(ch)) {
            return serviceId != null && TIMER_SERVICE_IDS.contains(serviceId);
        }

        // 2. Skip group summary notifications (e.g. Aggregate_AlertingSection)
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return false;

        // 3. Companion notifications tagged with op_fluid_serviceId (even when sbn.isOngoing() is false!)
        if (serviceId != null && !serviceId.isEmpty()) {
            return true;
        }

        // 4. Matched via non-root Settings.System["fluid_seeding_notification"]
        Set<Integer> mappedIds = fluidMapNotifIds.get(sbn.getPackageName());
        if (mappedIds != null && mappedIds.contains(sbn.getId())) {
            return true;
        }

        // 5. Simplified navigation fallback (e.g. Amap ongoing navigation)
        if (sbn.isOngoing() && Notification.CATEGORY_NAVIGATION.equals(n.category)) {
            return true;
        }
        if (sbn.isOngoing() && "com.autonavi.minimap".equals(sbn.getPackageName())
                && ex.getBoolean("com.autonavi.minimap.navigating", false)) {
            return true;
        }

        return false;
    }

    @Override
    public void onSourceRemoved(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return;
        Notification n = sbn.getNotification();
        if (!"com.coloros.alarmclock".equals(sbn.getPackageName())) return;
        if ("clock_foreground_service_channel_id".equals(n.getChannelId())) {
            Bundle ex = n.extras;
            String serviceId = ex != null ? str(ex.getString("op_fluid_serviceId")) : "";
            if (!serviceId.isEmpty()) {
                cachedTimersByServiceId.remove(serviceId);
            } else {
                cachedTimersByServiceId.clear();
            }
        }
    }

    @Override
    public JSONObject parse(StatusBarNotification sbn, String appLabel) {
        Notification n = sbn.getNotification();
        Bundle ex = n.extras != null ? n.extras : new Bundle();
        String pkg = sbn.getPackageName();
        String ch = n.getChannelId() == null ? "" : n.getChannelId();
        String serviceId = str(ex.getString("op_fluid_serviceId"));
        String title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
        String text = str(ex.getCharSequence(Notification.EXTRA_TEXT));
        String bigText = str(ex.getCharSequence(Notification.EXTRA_BIG_TEXT));
        String subText = str(ex.getCharSequence(Notification.EXTRA_SUB_TEXT));
        String shortText = str(ex.getCharSequence("android.shortCriticalText"));

        String scene = "generic";
        String source = "coloros_fluid";
        String colorReach = "#3B82F6";
        String category = n.category != null && !n.category.isEmpty() ? n.category : Notification.CATEGORY_EVENT;
        int timerMode = 0; // 1 = up, -1 = down
        long timerWallMs = 0L;
        long now = System.currentTimeMillis();

        boolean isTimer = TIMER_SERVICE_IDS.contains(serviceId) || ch.contains("timer_notification");
        boolean isTimerKeepalive = "clock_foreground_service_channel_id".equals(ch) && isTimer;
        boolean isStopwatch = STOPWATCH_SERVICE_IDS.contains(serviceId) || ch.contains("stopwatch_notification");
        boolean isNav = Notification.CATEGORY_NAVIGATION.equals(n.category)
                || ("com.autonavi.minimap".equals(pkg) && ex.getBoolean("com.autonavi.minimap.navigating", false));
        boolean isScreenRec = pkg.contains("screenrecorder");
        boolean isSoundRec = pkg.contains("soundrecorder");

        if (ex.containsKey("oplus.livealert.capsule") || ex.containsKey("oplus.livealert.card")) {
            source = "coloros_light_livealert";
        } else if (!serviceId.isEmpty()) {
            source = "coloros_companion_service_id";
        } else if (isNav) {
            source = "coloros_nav_fallback";
        }

        // Standard Android chronometer fallback
        if (ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) && n.when > 0) {
            boolean countDown = ex.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false);
            timerMode = countDown ? -1 : 1;
            timerWallMs = n.when;
        }

        if (isTimer) {
            scene = "timer";
            category = Notification.CATEGORY_STOPWATCH;
            colorReach = "#3B82F6";
            String timerCacheKey = serviceId.isEmpty() ? "268451854" : serviceId;
            if (isTimerKeepalive) {
                CachedTimer ct = cachedTimersByServiceId.get(timerCacheKey);
                if (ct != null && ct.endWallMs > now) {
                    timerMode = -1;
                    timerWallMs = ct.endWallMs;
                    title = nonEmpty(ct.title, "计时器");
                    text = title;
                    shortText = title;
                } else {
                    if (ct != null && ct.endWallMs <= now) {
                        cachedTimersByServiceId.remove(timerCacheKey);
                    }
                    title = "计时器";
                    text = "计时运行中（新开计时器可同步倒计时）";
                    shortText = "计时中";
                    if (host != null) {
                        host.log(ID, "Timer keepalive without cached countdown: serviceId=" + timerCacheKey);
                    }
                }
            } else {
                if (title.isEmpty()) title = nonEmpty(appLabel, "Timer");
                long durMs = parseDurationMs(text);
                if (durMs <= 0L) durMs = parseDurationMs(bigText);
                if (durMs <= 0L) durMs = parseDurationMs(subText);
                if (durMs <= 0L) durMs = parseDurationMs(title);
                if (timerWallMs == 0L && durMs > 0L) {
                    timerMode = -1;
                    timerWallMs = now + durMs;
                }
                if (timerMode == -1 && timerWallMs > now) {
                    cachedTimersByServiceId.put(timerCacheKey, new CachedTimer(timerWallMs, title));
                    if (host != null) {
                        host.log(ID, "Cached timer serviceId=" + timerCacheKey + " remMs=" + (timerWallMs - now));
                    }
                }
                // Keep shortText stable so watch Chronometer ticks locally without 1Hz BT spam
                if (shortText.isEmpty()) shortText = title;
                if (timerMode != 0 || text.isEmpty()) text = title;
            }
        } else if (isStopwatch) {
            scene = "stopwatch";
            category = Notification.CATEGORY_STOPWATCH;
            colorReach = "#F59E0B";
            if (title.isEmpty()) title = nonEmpty(appLabel, "Stopwatch");
            long elapsedMs = parseDurationMs(text);
            if (timerWallMs == 0L && elapsedMs >= 0L && text.matches(".*\\d+:\\d+.*")) {
                timerMode = 1;
                timerWallMs = now - elapsedMs;
            }
            if (shortText.isEmpty()) shortText = title;
            if (timerMode != 0 || text.isEmpty()) text = title;
        } else if (isScreenRec) {
            scene = "recorder";
            colorReach = "#EF4444";
            long elapsedMs = parseDurationMs(text);
            if (timerWallMs == 0L && elapsedMs >= 0L && text.matches(".*\\d+:\\d+.*")) {
                timerMode = 1;
                timerWallMs = now - elapsedMs;
            }
            if (shortText.isEmpty()) shortText = nonEmpty(title, nonEmpty(appLabel, "录屏中"));
        } else if (isSoundRec) {
            scene = "recorder";
            colorReach = "#EF4444";
            long elapsedMs = parseDurationMs(text);
            if (timerWallMs == 0L && elapsedMs >= 0L && text.matches(".*\\d+:\\d+.*")) {
                timerMode = 1;
                timerWallMs = now - elapsedMs;
            }
            if (shortText.isEmpty()) shortText = nonEmpty(title, nonEmpty(appLabel, "录音中"));
        } else if (isNav) {
            scene = "navigation";
            category = Notification.CATEGORY_TRANSPORT;
            colorReach = "#22C55E";
            if (title.isEmpty()) title = nonEmpty(appLabel, "导航");
            if (shortText.isEmpty()) shortText = nonEmpty(text, title);
        }

        if (title.isEmpty()) title = nonEmpty(appLabel, pkg);
        if (text.isEmpty()) text = nonEmpty(subText, title);
        if (shortText.isEmpty()) shortText = nonEmpty(title, text);
        if (shortText.length() > 24) {
            shortText = shortText.substring(0, 23) + "…";
        }

        int progress = ex.getInt(Notification.EXTRA_PROGRESS, -1);
        int progressMax = ex.getInt(Notification.EXTRA_PROGRESS_MAX, 100);
        boolean progressIndet = ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false);
        String progressType = (progress >= 0 && progressMax > 0)
                ? (progressIndet ? "indeterminate" : "continuous") : "none";

        try {
            JSONObject out = new JSONObject();
            String islandKey = isTimer
                    ? ("coloros_timer::" + pkg + "::" + (serviceId.isEmpty() ? "268451854" : serviceId))
                    : sbn.getKey();
            out.put("type", "island_post");
            out.put("key", islandKey);
            out.put("pkg", pkg);
            out.put("app", nonEmpty(appLabel, pkg));
            out.put("source", source);
            out.put("scene", scene);
            out.put("title", title);
            out.put("text", text);
            out.put("shortText", shortText);
            out.put("progress", progress);
            out.put("progressMax", progressMax);
            out.put("progressPoints", -1);
            out.put("progressType", progressType);
            out.put("colorReach", colorReach);
            out.put("timerMode", timerMode);
            out.put("timerWallMs", timerWallMs);
            out.put("phoneNowMs", now);
            out.put("updatable", true);
            out.put("islandTimeoutSec", 0);
            out.put("category", category);
            return out;
        } catch (Exception e) {
            if (host != null) host.log(ID, "parse JSON error: " + e.getMessage());
            return null;
        }
    }

    private static long parseDurationMs(String text) {
        if (text == null || text.isEmpty()) return -1L;
        Matcher m = HMS_PATTERN.matcher(text);
        if (!m.find()) return -1L;
        try {
            long h = m.group(1) != null ? Long.parseLong(m.group(1)) : 0L;
            long min = Long.parseLong(m.group(2));
            long sec = Long.parseLong(m.group(3));
            return ((h * 3600L) + (min * 60L) + sec) * 1000L;
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    private static String nonEmpty(String a, String b) {
        return (a != null && !a.trim().isEmpty()) ? a.trim() : (b == null ? "" : b.trim());
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
