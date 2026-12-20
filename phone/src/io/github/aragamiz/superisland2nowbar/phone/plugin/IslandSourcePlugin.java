package io.github.aragamiz.superisland2nowbar.phone.plugin;

import android.service.notification.StatusBarNotification;
import org.json.JSONObject;

/**
 * Unified streaming plugin SPI for vendor-specific Live Update / Super Island / Fluid Cloud sources.
 * Implementations can be bundled or dynamically loaded/unloaded via InMemoryDexClassLoader.
 */
public interface IslandSourcePlugin {
    String getId();
    String getDisplayName();
    String getVersion();
    int getPriority();

    void onLoad(PluginHostContext host);
    void onUnload();

    boolean canHandle(StatusBarNotification sbn);
    JSONObject parse(StatusBarNotification sbn, String appLabel);
    default void onSourceRemoved(StatusBarNotification sbn) {}
}
