package io.github.aragamiz.superisland2nowbar.phone;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.util.Log;

import org.json.JSONObject;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RfcommServerService extends Service {
    public static final String TAG = "SI2NB_Phone";
    public static final UUID UUID_SECURE = UUID.fromString("a7b3c1d0-5e2f-4a8b-9c1d-2e3f4a5b6c7d");
    public static final UUID UUID_INSECURE = UUID.fromString("a7b3c1d0-5e2f-4a8b-9c1d-2e3f4a5b6c7e");
    private static final String CHANNEL_ID = "si2nb_link";

    public static volatile String statusText = "idle";
    public static volatile String lastRttText = "-";
    private static volatile RfcommServerService instance;
    private static volatile boolean pendingWatchClear = false;
    private static volatile boolean watchSleeping = false;
    private static volatile boolean watchSleepAllowCritical = true;
    private static volatile String watchSleepReason = "";
    private static volatile boolean sleepStateReceivedInSession = false;
    private static final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private volatile Runnable pendingReconnectSync;

    private volatile boolean running;
    private Thread acceptThread;
    private BluetoothServerSocket secureServer;
    private BluetoothServerSocket insecureServer;
    private volatile BluetoothSocket activeSocket;
    private volatile DataOutputStream activeOut;
    private final Object writeLock = new Object();
    private final ExecutorService sendPool = Executors.newSingleThreadExecutor();

    static boolean hasBluetoothPermission(Context context) {
        return context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)
                == PackageManager.PERMISSION_GRANTED;
    }

    static void startIfPermitted(Context context) {
        if (!hasBluetoothPermission(context)) return;
        context.startForegroundService(new Intent(context, RfcommServerService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        FileLogger.init(this);
        instance = this;
        createChannel();
        startForeground(1001, buildNotification(getString(R.string.notif_waiting)));
        running = true;
        acceptThread = new Thread(this::serverLoop, "si2nb-rfcomm-server");
        acceptThread.start();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        closeQuietly(secureServer);
        closeQuietly(insecureServer);
        closeQuietly(activeSocket);
        sendPool.shutdownNow();
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createChannel() {
        NotificationChannel ch = new NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel_link), NotificationManager.IMPORTANCE_LOW);
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.createNotificationChannel(ch);
    }

    private Notification buildNotification(String text) {
        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setContentTitle("SuperIsland2NowBar")
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private void updateStatus(String s) {
        statusText = s;
        FileLogger.i(TAG, "status: " + s);
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) nm.notify(1001, buildNotification(s));
    }

    private void serverLoop() {
        while (running) {
            try {
                BluetoothManager bm = getSystemService(BluetoothManager.class);
                BluetoothAdapter adapter = bm == null ? null : bm.getAdapter();
                if (adapter == null || !adapter.isEnabled()) {
                    updateStatus("Bluetooth off");
                    Thread.sleep(3000);
                    continue;
                }
                updateStatus("Listening RFCOMM...");
                BluetoothSocket sock = acceptOne(adapter);
                if (sock == null) {
                    Thread.sleep(2000);
                    continue;
                }
                BluetoothDevice dev = sock.getRemoteDevice();
                if (dev == null || dev.getBondState() != BluetoothDevice.BOND_BONDED) {
                    Log.w(TAG, "Rejected unbonded device");
                    closeQuietly(sock);
                    continue;
                }
                String devName = safeName(dev);
                updateStatus("Connected: " + devName);
                serveSession(sock, devName);
            } catch (InterruptedException e) {
                break;
            } catch (Exception e) {
                Log.w(TAG, "serverLoop error: " + e.getMessage(), e);
                updateStatus("Error: " + e.getMessage());
                try { Thread.sleep(2000); } catch (InterruptedException ignored) { break; }
            }
        }
    }

    private BluetoothSocket acceptOne(BluetoothAdapter adapter) throws IOException {
        secureServer = null;
        insecureServer = null;
        final BluetoothSocket[] result = new BluetoothSocket[1];
        final Object gate = new Object();

        try {
            secureServer = adapter.listenUsingRfcommWithServiceRecord("SI2NB_Secure", UUID_SECURE);
        } catch (Exception e) {
            Log.w(TAG, "secure listener failed: " + e.getMessage());
        }
        try {
            insecureServer = adapter.listenUsingInsecureRfcommWithServiceRecord("SI2NB_Insecure", UUID_INSECURE);
        } catch (Exception e) {
            Log.w(TAG, "insecure listener failed: " + e.getMessage());
        }
        if (secureServer == null && insecureServer == null) {
            throw new IOException("No RFCOMM server socket available");
        }

        Thread t1 = startAcceptor(secureServer, "secure", result, gate);
        Thread t2 = startAcceptor(insecureServer, "insecure", result, gate);

        synchronized (gate) {
            while (running && result[0] == null && ((t1 != null && t1.isAlive()) || (t2 != null && t2.isAlive()))) {
                try { gate.wait(500); } catch (InterruptedException e) { break; }
            }
        }
        closeQuietly(secureServer);
        closeQuietly(insecureServer);
        secureServer = null;
        insecureServer = null;
        return result[0];
    }

    private Thread startAcceptor(BluetoothServerSocket ss, String label, BluetoothSocket[] out, Object gate) {
        if (ss == null) return null;
        Thread t = new Thread(() -> {
            try {
                BluetoothSocket s = ss.accept();
                synchronized (gate) {
                    if (out[0] == null) {
                        out[0] = s;
                        Log.i(TAG, "Accepted " + label + " RFCOMM from " + safeName(s.getRemoteDevice()));
                    } else {
                        closeQuietly(s);
                    }
                    gate.notifyAll();
                }
            } catch (IOException ignored) {
                synchronized (gate) { gate.notifyAll(); }
            }
        }, "accept-" + label);
        t.setDaemon(true);
        t.start();
        return t;
    }

    private void serveSession(BluetoothSocket sock, String devName) {
        activeSocket = sock;
        try (DataInputStream in = new DataInputStream(sock.getInputStream());
             DataOutputStream out = new DataOutputStream(sock.getOutputStream())) {
            activeOut = out;
            watchSleeping = false;
            sleepStateReceivedInSession = false;
            MediaIslandBridge.clearSessionCache();
            if (pendingWatchClear) {
                pendingWatchClear = false;
                try {
                    JSONObject clr = new JSONObject();
                    clr.put("type", "island_clear_all");
                    byte[] data = clr.toString().getBytes(StandardCharsets.UTF_8);
                    synchronized (writeLock) {
                        out.writeInt(data.length);
                        out.write(data);
                        out.flush();
                    }
                    FileLogger.i(TAG, "Flushed queued island_clear_all on watch connect");
                } catch (Exception ignored) {}
            } else {
                // Wait briefly (~350ms) for Watch initial sleep_state handshake before syncing active islands
                final Runnable syncTask = () -> {
                    if (!sleepStateReceivedInSession && activeOut == out) {
                        SuperIslandListenerService.syncOnReconnect();
                    }
                };
                pendingReconnectSync = syncTask;
                mainHandler.postDelayed(syncTask, 350L);
            }
            while (running) {
                int len = in.readInt();
                if (len <= 0 || len > 131072) {
                    throw new IOException("Invalid frame length: " + len);
                }
                byte[] buf = new byte[len];
                in.readFully(buf);
                String raw = new String(buf, StandardCharsets.UTF_8);
                Log.i(TAG, "RECV from watch (" + len + "B): " + raw);
                handleIncoming(raw);
            }
        } catch (IOException e) {
            Log.i(TAG, "Session closed (" + devName + "): " + e.getMessage());
        } finally {
            Runnable pr = pendingReconnectSync;
            if (pr != null) mainHandler.removeCallbacks(pr);
            pendingReconnectSync = null;
            watchSleeping = false;
            sleepStateReceivedInSession = false;
            MediaIslandBridge.clearSessionCache();
            activeOut = null;
            activeSocket = null;
            closeQuietly(sock);
            updateStatus("Disconnected (" + devName + ")");
        }
    }

    private void handleIncoming(String raw) {
        try {
            JSONObject obj = new JSONObject(raw);
            String type = obj.optString("type", "");
            if ("ping".equals(type)) {
                JSONObject pong = new JSONObject();
                pong.put("type", "pong");
                pong.put("ts", obj.optLong("ts", 0L));
                pong.put("phoneTs", System.currentTimeMillis());
                sendJson(pong);
            } else if ("pong".equals(type)) {
                long origTs = obj.optLong("ts", 0L);
                long rtt = System.currentTimeMillis() - origTs;
                lastRttText = rtt + " ms";
                FileLogger.i(TAG, "PONG RTT = " + rtt + " ms");
            } else if ("sleep_state".equals(type)) {
                boolean wasSleeping = watchSleeping;
                boolean firstInSession = !sleepStateReceivedInSession;
                sleepStateReceivedInSession = true;
                Runnable pr = pendingReconnectSync;
                if (pr != null) mainHandler.removeCallbacks(pr);
                pendingReconnectSync = null;

                watchSleeping = obj.optBoolean("sleeping", false);
                watchSleepAllowCritical = obj.optBoolean("allowCritical", true);
                watchSleepReason = obj.optString("reason", "");
                FileLogger.i(TAG, "Watch sleep_state sleeping=" + watchSleeping
                        + " allowCritical=" + watchSleepAllowCritical + " reason=" + watchSleepReason);
                if (watchSleeping) {
                    MediaIslandBridge.clearSessionCache();
                    if (firstInSession && watchSleepAllowCritical) {
                        SuperIslandListenerService.syncOnReconnect();
                    }
                } else if (wasSleeping || firstInSession) {
                    SuperIslandListenerService.syncOnReconnect();
                }
            } else if ("island_dismiss".equals(type)) {
                String key = obj.optString("key", "");
                boolean clearPhone = ChatIslandRuleEngine.isClearPhoneOnWatchDismiss(this);
                FileLogger.i(TAG, "Watch dismissed island key=" + key + " clearPhone=" + clearPhone);
                if (clearPhone) {
                    PhoneIslandDemo.stopSimulationByKey(this, key);
                    WebSceneDemos.cancelIfMatch(this, key);
                }
                SuperIslandListenerService.onWatchDismissed(key, clearPhone);
            }
        } catch (Exception e) {
            Log.w(TAG, "handleIncoming parse error: " + e.getMessage());
        }
    }

    public static boolean isConnected() {
        RfcommServerService svc = instance;
        return svc != null && svc.activeOut != null;
    }

    public static boolean isWatchSleeping() {
        return isConnected() && watchSleeping;
    }

    public static boolean shouldSuppressForSleep(String scene, String category) {
        if (!isWatchSleeping()) return false;
        if (watchSleepAllowCritical && isCritical(scene, category)) return false;
        return true;
    }

    private static boolean isCritical(String scene, String category) {
        if ("alarm".equals(scene) || "call".equals(scene)) return true;
        return Notification.CATEGORY_ALARM.equals(category)
                || Notification.CATEGORY_CALL.equals(category);
    }

    /** Sends island_clear_all immediately if connected, or queues it for the next Watch handshake. */
    public static boolean requestWatchClearAll() {
        try {
            JSONObject obj = new JSONObject();
            obj.put("type", "island_clear_all");
            if (isConnected() && sendJson(obj)) {
                pendingWatchClear = false;
                FileLogger.i(TAG, "Requested immediate island_clear_all on watch");
                return true;
            }
        } catch (Exception ignored) {}
        pendingWatchClear = true;
        FileLogger.i(TAG, "Watch disconnected; queued pending island_clear_all");
        return false;
    }

    public static boolean sendJson(JSONObject obj) {
        RfcommServerService svc = instance;
        if (svc == null) {
            Log.w(TAG, "sendJson: service not running");
            return false;
        }
        final String payload = obj.toString();
        svc.sendPool.execute(() -> {
            DataOutputStream out = svc.activeOut;
            if (out == null) {
                Log.w(TAG, "sendJson: no active watch connection");
                return;
            }
            try {
                byte[] data = payload.getBytes(StandardCharsets.UTF_8);
                synchronized (svc.writeLock) {
                    out.writeInt(data.length);
                    out.write(data);
                    out.flush();
                }
                Log.i(TAG, "SENT to watch (" + data.length + "B): " + payload);
            } catch (IOException e) {
                Log.w(TAG, "sendJson failed: " + e.getMessage());
                closeQuietly(svc.activeSocket);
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
