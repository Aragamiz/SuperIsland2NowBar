package io.github.aragamiz.superisland2nowbar.phone.plugin;

import android.content.Context;

/**
 * Minimal controlled API surface exposed by the host app to source plugins.
 */
public interface PluginHostContext {
    Context getAppContext();
    void log(String pluginId, String message);
}
