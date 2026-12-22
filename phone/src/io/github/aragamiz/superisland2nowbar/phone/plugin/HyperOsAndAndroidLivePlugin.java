package io.github.aragamiz.superisland2nowbar.phone.plugin;

import android.service.notification.StatusBarNotification;
import io.github.aragamiz.superisland2nowbar.phone.SuperIslandParser;
import org.json.JSONObject;

/**
 * Built-in plugin wrapping HyperOS Super Island (miui.focus.*) and Android 16/17 native
 * Promoted Ongoing / ProgressStyle notifications.
 */
public final class HyperOsAndAndroidLivePlugin implements IslandSourcePlugin {
    public static final String ID = "hyperos_and_android_live";

    @Override
    public String getId() {
        return ID;
    }

    @Override
    public String getDisplayName() {
        return "HyperOS Super Island & Android Live Updates";
    }

    @Override
    public String getVersion() {
        return "1.0.0";
    }

    @Override
    public int getPriority() {
        return 120;
    }

    @Override
    public void onLoad(PluginHostContext host) {}

    @Override
    public void onUnload() {}

    @Override
    public boolean canHandle(StatusBarNotification sbn) {
        return SuperIslandParser.isSuperIslandOrLive(sbn);
    }

    @Override
    public JSONObject parse(StatusBarNotification sbn, String appLabel) {
        return SuperIslandParser.parse(sbn, appLabel);
    }
}
