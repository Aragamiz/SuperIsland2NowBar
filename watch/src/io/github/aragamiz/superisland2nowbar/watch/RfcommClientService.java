package io.github.aragamiz.superisland2nowbar.watch;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothSocket;
import android.companion.AssociationInfo;
import android.companion.CompanionDeviceManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import org.json.JSONObject;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Outward RFCOMM client to the paired phone. Runs as an in-process daemon thread kept alive
 * silently by Wear OS CompanionDeviceService (LinkPresenceService) — ZERO ongoing notification.
 */
public final class RfcommClientService {
    public static final String TAG = "SI2NB_Watch";
    public static final UUID UUID_SECURE = UUID.fromString("a7b3c1d0-5e2f-4a8b-9c1d-2e3f4a5b6c7d");
    public static final UUID UUID_INSECURE = UUID.fromString("a7b3c1d0-5e2f-4a8b-9c1d-2e3f4a5b6c7e");

    public static volatile String statusText = "idle";

    private static volatile boolean running;
    private static Thread worker;
    private static volatile BluetoothSocket activeSocket;
    private static volatile DataOutputStream activeOut;
    private static final Object writeLock = new Object();
    private static final Object retryGate = new Object();
    private static final ExecutorService sendPool = Executors.newSingleThreadExecutor();
    private static Context appCtx;
    private static final String PREFS = "si2nb_watch_prefs";
    private static final String KEY_LAST_PHONE_MAC = "last_phone_mac";
    private static volatile boolean preferInsecureFirst = false;
    private static volatile boolean cdmObservedOnce = false;

    private RfcommClientService() {}

    static boolean hasBluetoothPermission(Context ctx) {
        return ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static synchronized void startLink(Context ctx) {
        if (!hasBluetoothPermission(ctx)) return;
        appCtx = ctx.getApplicationContext();
        FileLogger.init(appCtx);
        NowBarPublisher.ensureChannel(appCtx);
        if (!cdmObservedOnce) {
            cdmObservedOnce = true;
            ensureCompanionPresence(appCtx);
        }
        if (running && worker != null && worker.isAlive()) {
            SleepModeMonitor.start(appCtx);
            synchronized (retryGate) { retryGate.notifyAll(); }
            return;
        }
        SleepModeMonitor.start(appCtx);
        running = true;
        worker = new Thread(RfcommClientService::clientLoop, "si2nb-rfcomm-client");
        worker.setDaemon(true);
        worker.start();
    }

    private static void ensureCompanionPresence(Context ctx) {
        try {
            CompanionDeviceManager cdm = ctx.getSystemService(CompanionDeviceManager.class);
            if (cdm == null) return;
            for (AssociationInfo info : cdm.getMyAssociations()) {
                if (info.getDeviceMacAddress() != null) {
                    String mac = info.getDeviceMacAddress().toString();
                    cdm.startObservingDevicePresence(mac);
                    FileLogger.i(TAG, "CDM startObservingDevicePresence: " + mac);
                }
            }
        } catch (Throwable t) {
            FileLogger.w(TAG, "CDM observe failed: " + t.getMessage());
        }
    }

    private static void updateStatus(String s) {
        statusText = s;
        FileLogger.i(TAG, "status: " + s);
    }

    private static void clientLoop() {
        long backoff = 2000;
        while (running) {
            try {
                BluetoothManager bm = appCtx.getSystemService(BluetoothManager.class);
                BluetoothAdapter adapter = bm == null ? null : bm.getAdapter();
                if (adapter == null || !adapter.isEnabled()) {
                    updateStatus("Bluetooth off");
                    Thread.sleep(backoff);
                    backoff = Math.min(backoff * 2, 15000);
                    continue;
                }
                Set<BluetoothDevice> bonded = adapter.getBondedDevices();
                if (bonded == null || bonded.isEmpty()) {
                    updateStatus("No bonded phone");
                    waitBackoff(backoff);
                    backoff = Math.min(backoff * 2, 60000);
                    continue;
                }
                Set<String> targetMacs = getAssociatedMacs(appCtx);
                String lastMac = getLastConnectedMac(appCtx);
                List<BluetoothDevice> candidates = new ArrayList<>();
                for (BluetoothDevice dev : bonded) {
                    if (isCandidatePhone(dev, targetMacs, lastMac)) {
                        candidates.add(dev);
                    }
                }
                candidates.sort((a, b) -> Integer.compare(
                        candidatePriority(b, targetMacs, lastMac),
                        candidatePriority(a, targetMacs, lastMac)));
                boolean served = false;
                for (BluetoothDevice dev : candidates) {
                    if (!running) break;
                    BluetoothSocket sock = tryConnect(adapter, dev);
                    if (sock != null) {
                        backoff = 2000;
                        served = true;
                        saveLastConnectedMac(appCtx, dev.getAddress());
                        serveSession(sock, safeName(dev));
                        break;
                    }
                }
                if (!served) {
                    updateStatus("Retrying RFCOMM...");
                    waitBackoff(backoff);
                    backoff = Math.min(backoff * 2, 60000);
                }
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                Log.w(TAG, "clientLoop error: " + e.getMessage());
                try { waitBackoff(backoff); } catch (InterruptedException ignored) { break; }
            }
        }
    }

    private static void waitBackoff(long ms) throws InterruptedException {
        synchronized (retryGate) {
            retryGate.wait(ms);
        }
    }

    private static Set<String> getAssociatedMacs(Context ctx) {
        Set<String> out = new HashSet<>();
        try {
            CompanionDeviceManager cdm = ctx.getSystemService(CompanionDeviceManager.class);
            if (cdm != null) {
                for (AssociationInfo info : cdm.getMyAssociations()) {
                    if (info.getDeviceMacAddress() != null) {
                        out.add(info.getDeviceMacAddress().toString().toUpperCase());
                    }
                }
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static String getLastConnectedMac(Context ctx) {
        if (ctx == null) return "";
        String m = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LAST_PHONE_MAC, "");
        return m == null ? "" : m.toUpperCase();
    }

    private static void saveLastConnectedMac(Context ctx, String addr) {
        if (ctx == null || addr == null || addr.isEmpty()) return;
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY_LAST_PHONE_MAC, addr.toUpperCase()).apply();
    }

    private static int candidatePriority(BluetoothDevice dev, Set<String> targetMacs, String lastMac) {
        if (dev == null) return 0;
        String addr = dev.getAddress() == null ? "" : dev.getAddress().toUpperCase();
        if (!lastMac.isEmpty() && lastMac.equals(addr)) return 3;
        if (targetMacs.contains(addr)) return 2;
        try {
            BluetoothClass bc = dev.getBluetoothClass();
            if (bc != null && bc.getMajorDeviceClass() == BluetoothClass.Device.Major.PHONE) return 1;
        } catch (SecurityException ignored) {}
        return 0;
    }

    private static boolean isCandidatePhone(BluetoothDevice dev, Set<String> targetMacs, String lastMac) {
        if (dev == null) return false;
        String addr = dev.getAddress() == null ? "" : dev.getAddress().toUpperCase();
        if (!lastMac.isEmpty() && lastMac.equals(addr)) return true;
        try {
            BluetoothClass bc = dev.getBluetoothClass();
            if (bc != null) {
                int major = bc.getMajorDeviceClass();
                if (major == BluetoothClass.Device.Major.AUDIO_VIDEO
                        || major == BluetoothClass.Device.Major.COMPUTER
                        || major == BluetoothClass.Device.Major.PERIPHERAL
                        || major == BluetoothClass.Device.Major.IMAGING
                        || major == BluetoothClass.Device.Major.WEARABLE) {
                    return false;
                }
                if (major == BluetoothClass.Device.Major.PHONE) return true;
            }
        } catch (SecurityException ignored) {}
        return !targetMacs.isEmpty() && targetMacs.contains(addr);
    }

    private static BluetoothSocket tryConnect(BluetoothAdapter adapter, BluetoothDevice dev) {
        String name = safeName(dev);
        BluetoothSocket s = tryDialSingle(adapter, dev, name, preferInsecureFirst);
        if (s != null) return s;
        s = tryDialSingle(adapter, dev, name, !preferInsecureFirst);
        if (s != null) {
            preferInsecureFirst = !preferInsecureFirst;
        }
        return s;
    }

    private static BluetoothSocket tryDialSingle(BluetoothAdapter adapter, BluetoothDevice dev, String name, boolean insecure) {
        try {
            updateStatus("Dialing " + name + (insecure ? " (insecure)" : " (secure)"));
            BluetoothSocket s = insecure
                    ? dev.createInsecureRfcommSocketToServiceRecord(UUID_INSECURE)
                    : dev.createRfcommSocketToServiceRecord(UUID_SECURE);
            try { adapter.cancelDiscovery(); } catch (Exception ignored) {}
            s.connect();
            Log.i(TAG, "Connected " + (insecure ? "insecure" : "secure") + " RFCOMM to " + name);
            return s;
        } catch (Exception e) {
            Log.i(TAG, (insecure ? "Insecure" : "Secure") + " RFCOMM failed (" + name + "): " + e.getMessage());
            return null;
        }
    }

    private static void serveSession(BluetoothSocket sock, String devName) {
        activeSocket = sock;
        updateStatus("Connected: " + devName);
        try (DataInputStream in = new DataInputStream(sock.getInputStream());
             DataOutputStream out = new DataOutputStream(sock.getOutputStream())) {
            activeOut = out;
            sendSleepState(appCtx);
            while (running) {
                int len = in.readInt();
                if (len <= 0 || len > 131072) {
                    throw new IOException("Invalid frame length: " + len);
                }
                byte[] buf = new byte[len];
                in.readFully(buf);
                String raw = new String(buf, StandardCharsets.UTF_8);
                Log.i(TAG, "RECV from phone (" + len + "B)");
                handleIncoming(raw);
            }
        } catch (IOException e) {
            Log.i(TAG, "Session closed (" + devName + "): " + e.getMessage());
        } finally {
            activeOut = null;
            activeSocket = null;
            closeQuietly(sock);
            updateStatus("Disconnected");
        }
    }

    private static void handleIncoming(String raw) {
        try {
            JSONObject obj = new JSONObject(raw);
            String type = obj.optString("type", "");
            if ("ping".equals(type)) {
                JSONObject pong = new JSONObject();
                pong.put("type", "pong");
                pong.put("ts", obj.optLong("ts", 0L));
                pong.put("watchTs", System.currentTimeMillis());
                sendJson(pong);
            } else if ("pong".equals(type)) {
                long origTs = obj.optLong("ts", 0L);
                Log.i(TAG, "PONG from phone RTT = " + (System.currentTimeMillis() - origTs) + " ms");
            } else if ("island_post".equals(type)) {
                if (SleepModeMonitor.shouldDropIncoming(appCtx,
                        obj.optString("scene", ""), obj.optString("category", ""))) {
                    Log.d(TAG, "Suppressed island_post during Sleep mode: " + obj.optString("key"));
                    return;
                }
                NowBarPublisher.post(appCtx, obj);
            } else if ("island_remove".equals(type)) {
                NowBarPublisher.remove(appCtx, obj.optString("key", "default"));
            } else if ("island_clear_all".equals(type)) {
                NowBarPublisher.clearAll(appCtx);
            }
        } catch (Exception e) {
            Log.w(TAG, "handleIncoming error: " + e.getMessage(), e);
        }
    }

    public static void sendSleepState(Context ctx) {
        Context c = (ctx != null) ? ctx.getApplicationContext() : appCtx;
        if (c == null) return;
        boolean sleeping = SleepModeMonitor.isEffectiveSleeping(c);
        boolean allowCritical = WatchSettings.isSleepAllowCritical(c);
        String reason = SleepModeMonitor.getReason(c);
        if (sleeping) {
            NowBarPublisher.clearNonCriticalForSleep(c, allowCritical);
        }
        if (activeOut == null) return;
        try {
            JSONObject obj = new JSONObject();
            obj.put("type", "sleep_state");
            obj.put("sleeping", sleeping);
            obj.put("allowCritical", allowCritical);
            obj.put("reason", reason);
            sendJson(obj);
            FileLogger.i(TAG, "Sent sleep_state sleeping=" + sleeping + " allowCritical=" + allowCritical + " reason=" + reason);
        } catch (Exception ignored) {}
    }

    public static boolean sendJson(JSONObject obj) {
        final String payload = obj.toString();
        sendPool.execute(() -> {
            DataOutputStream out = activeOut;
            if (out == null) {
                Log.w(TAG, "sendJson: not connected");
                return;
            }
            try {
                byte[] data = payload.getBytes(StandardCharsets.UTF_8);
                synchronized (writeLock) {
                    out.writeInt(data.length);
                    out.write(data);
                    out.flush();
                }
                Log.i(TAG, "SENT to phone (" + data.length + "B)");
            } catch (IOException e) {
                Log.w(TAG, "sendJson failed: " + e.getMessage());
                closeQuietly(activeSocket);
            }
        });
        return true;
    }

    private static String safeName(BluetoothDevice dev) {
        if (dev == null) return "unknown";
        try {
            String n = dev.getName();
            return (n != null && !n.isEmpty()) ? n : dev.getAddress();
        } catch (SecurityException e) {
            return dev.getAddress();
        }
    }

    private static void closeQuietly(java.io.Closeable c) {
        if (c != null) try { c.close(); } catch (IOException ignored) {}
    }
}
