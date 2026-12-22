package io.github.aragamiz.superisland2nowbar.phone.plugin;

import android.service.notification.StatusBarNotification;
import org.json.JSONObject;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dalvik.system.InMemoryDexClassLoader;

/**
 * Thread-safe registry supporting streaming load (built-in or in-memory DEX byte[])
 * and hot unload without restarting the host process.
 */
public final class PluginRegistry {
    private static final class Entry {
        final IslandSourcePlugin plugin;
        final ClassLoader loader;
        final boolean dynamic;

        Entry(IslandSourcePlugin plugin, ClassLoader loader, boolean dynamic) {
            this.plugin = plugin;
            this.loader = loader;
            this.dynamic = dynamic;
        }
    }

    private final PluginHostContext host;
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public PluginRegistry(PluginHostContext host) {
        this.host = host;
    }

    public synchronized void loadPlugin(IslandSourcePlugin plugin) {
        if (plugin == null) return;
        String id = plugin.getId();
        unloadPlugin(id);
        plugin.onLoad(host);
        entries.put(id, new Entry(plugin, plugin.getClass().getClassLoader(), false));
        host.log(id, "Loaded plugin v" + plugin.getVersion() + " (" + plugin.getDisplayName() + ")");
    }

    public synchronized String loadFromDexBytes(byte[] dexBytes, String entryClassName) throws Exception {
        if (dexBytes == null || dexBytes.length == 0) {
            throw new IllegalArgumentException("Empty DEX bytes");
        }
        ClassLoader parent = PluginRegistry.class.getClassLoader();
        InMemoryDexClassLoader loader = new InMemoryDexClassLoader(ByteBuffer.wrap(dexBytes), parent);
        Class<?> cls = loader.loadClass(entryClassName);
        Object obj = cls.getDeclaredConstructor().newInstance();
        if (!(obj instanceof IslandSourcePlugin)) {
            throw new IllegalArgumentException("Entry does not implement IslandSourcePlugin: " + entryClassName);
        }
        IslandSourcePlugin plugin = (IslandSourcePlugin) obj;
        String id = plugin.getId();
        unloadPlugin(id);
        plugin.onLoad(host);
        entries.put(id, new Entry(plugin, loader, true));
        host.log(id, "Stream-loaded dynamic plugin v" + plugin.getVersion() + " (" + dexBytes.length + "B DEX)");
        return id;
    }

    public synchronized boolean unloadPlugin(String id) {
        Entry old = entries.remove(id);
        if (old == null) return false;
        try {
            old.plugin.onUnload();
        } catch (Throwable t) {
            host.log(id, "onUnload error: " + t.getMessage());
        }
        host.log(id, "Unloaded plugin" + (old.dynamic ? " (dynamic loader released)" : ""));
        return true;
    }

    public synchronized boolean isLoaded(String id) {
        return entries.containsKey(id);
    }

    public synchronized List<IslandSourcePlugin> getActivePlugins() {
        List<IslandSourcePlugin> list = new ArrayList<>();
        for (Entry e : entries.values()) {
            list.add(e.plugin);
        }
        Collections.sort(list, Comparator.comparingInt(IslandSourcePlugin::getPriority).reversed());
        return list;
    }

    public synchronized boolean canAnyHandle(StatusBarNotification sbn) {
        for (IslandSourcePlugin p : getActivePlugins()) {
            try {
                if (p.canHandle(sbn)) return true;
            } catch (Throwable t) {
                host.log(p.getId(), "canHandle error: " + t.getMessage());
            }
        }
        return false;
    }

    public synchronized JSONObject dispatchParse(StatusBarNotification sbn, String appLabel) {
        for (IslandSourcePlugin p : getActivePlugins()) {
            try {
                if (p.canHandle(sbn)) {
                    JSONObject parsed = p.parse(sbn, appLabel);
                    if (parsed != null) return parsed;
                }
            } catch (Throwable t) {
                host.log(p.getId(), "parse error: " + t.getMessage());
            }
        }
        return null;
    }

    public synchronized void notifySourceRemoved(StatusBarNotification sbn) {
        for (IslandSourcePlugin p : getActivePlugins()) {
            try {
                p.onSourceRemoved(sbn);
            } catch (Throwable ignored) {}
        }
    }
}
