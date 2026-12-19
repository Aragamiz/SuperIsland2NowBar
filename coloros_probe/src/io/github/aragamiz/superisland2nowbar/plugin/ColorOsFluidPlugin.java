package io.github.aragamiz.superisland2nowbar.plugin;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import org.json.JSONObject;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * ColorOS / OxygenOS 15 & 16 Fluid Cloud adapter plugin.
 * Handles:
 *  1) LightOS / promoted Live Alert notifications (oplus.livealert.capsule / card / oplusLiveAlertAppConfig)
 *  2) Android 16+ requestPromotedOngoing / FLAG_PROMOTED_ONGOING / ProgressStyle
 *  3) Flagship companion notifications tagged with op_fluid_serviceId (excluding pure FGS keepalive)
 */
public final class ColorOsFluidPlugin implements IslandSourcePlugin {
    public static final String ID = "coloros_fluid";
    private static final int FLAG_PROMOTED_ONGOING = 0x00010000;

    private static final Set<String> SERVICE_ID_SCENES = new HashSet<>(Arrays.asList(
            "268451854", "268451943", // Timer (CN / EX)
            "268451930", "268451950"  // Stopwatch
    ));

    private PluginHostContext host;

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "ColorOS 15/16 流体云适配器";
    }

    @Override
    public String getVersion() {
        return "0.1.0";
    }

    @Override
    public int getPriority() {
        return 100;
    }

    @Override
    public void onLoad(PluginHostContext host) {
        this.host = host;
    }

    @Override
    public void onUnload() {
        this.host = null;
    }

    @Override
    public boolean canHandle(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return false;
        Notification n = sbn.getNotification();
        Bundle ex = n.extras;
        if (ex == null) return false;
        if (ex.containsKey("oplus.livealert.capsule")
                || ex.containsKey("oplus.livealert.card")
                || ex.containsKey("oplusLiveAlertAppConfig")) {
            return true;
        }
        if (ex.getBoolean("android.requestPromotedOngoing", false)) return true;
        if ((n.flags & FLAG_PROMOTED_ONGOING) != 0) return true;
        String tmpl = ex.getString(Notification.EXTRA_TEMPLATE);
        if (tmpl != null && tmpl.contains("ProgressStyle")) return true;
        String serviceId = ex.getString("op_fluid_serviceId");
        if (serviceId != null && !serviceId.isEmpty()) {
            // Filter out bare Clock foreground keepalive channel
            String ch = n.getChannelId();
            if ("clock_foreground_service_channel_id".equals(ch)) return false;
            return true;
        }
        return false;
    }

    @Override
    public JSONObject parse(StatusBarNotification sbn, String appLabel) {
        Notification n = sbn.getNotification();
        Bundle ex = n.extras != null ? n.extras : new Bundle();
        String pkg = sbn.getPackageName();
        String title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
        String text = str(ex.getCharSequence(Notification.EXTRA_TEXT));
        String subText = str(ex.getCharSequence(Notification.EXTRA_SUB_TEXT));
        String shortText = str(ex.getCharSequence("android.shortCriticalText"));
        String serviceId = str(ex.getString("op_fluid_serviceId"));
        String capsuleJson = str(ex.getString("oplus.livealert.capsule"));
        String cardJson = str(ex.getString("oplus.livealert.card"));
        String appConfigJson = str(ex.getString("oplusLiveAlertAppConfig"));
        boolean reqPromoted = ex.getBoolean("android.requestPromotedOngoing", false);
        boolean isPromoted = (n.flags & FLAG_PROMOTED_ONGOING) != 0;

        String path;
        if (!capsuleJson.isEmpty() || !cardJson.isEmpty()) {
            path = "coloros_light_livealert";
        } else if (reqPromoted || isPromoted) {
            path = "coloros_a16_promoted";
        } else if (!serviceId.isEmpty()) {
            path = "coloros_companion_service_id";
        } else {
            path = "coloros_progress";
        }

        String scene = "generic";
        if ("268451854".equals(serviceId) || "268451943".equals(serviceId)) {
            scene = "timer";
        } else if ("268451930".equals(serviceId) || "268451950".equals(serviceId)) {
            scene = "stopwatch";
        } else if (pkg.contains("screenrecorder")) {
            scene = "screenrecord";
        } else if (pkg.contains("soundrecorder")) {
            scene = "recorder";
        }

        try {
            JSONObject out = new JSONObject();
            out.put("source", path);
            out.put("scene", scene);
            out.put("pkg", pkg);
            out.put("app", appLabel);
            out.put("serviceId", serviceId);
            out.put("knownClockServiceId", SERVICE_ID_SCENES.contains(serviceId));
            out.put("title", title);
            out.put("text", text.isEmpty() ? subText : text);
            out.put("shortText", shortText.isEmpty() ? (text.isEmpty() ? title : text) : shortText);
            out.put("requestPromotedOngoing", reqPromoted);
            out.put("flagPromotedOngoing", isPromoted);
            out.put("hasCapsuleJson", !capsuleJson.isEmpty());
            out.put("hasCardJson", !cardJson.isEmpty());
            out.put("hasAppConfigJson", !appConfigJson.isEmpty());
            out.put("showChronometer", ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false));
            out.put("chronometerCountDown", ex.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false));
            out.put("when", n.when);
            return out;
        } catch (Exception e) {
            if (host != null) host.log(ID, "JSON build failed: " + e.getMessage());
            return null;
        }
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
