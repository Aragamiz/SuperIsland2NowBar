package io.github.aragamiz.superisland2nowbar.watch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;
import android.util.Log;

/** Optional foreground protection for the existing watch RFCOMM worker. */
public class LinkForegroundService extends Service {
    private static final String CHANNEL_ID = "si2nb_bluetooth_link";
    private static final int NOTIFICATION_ID = 9217;

    enum State {
        IDLE("未开启（使用原有模式）"),
        STARTING("正在启动"),
        RUNNING("已启用前台保护"),
        ERROR("启动失败，请查看权限或日志");

        final String label;
        State(String label) { this.label = label; }
    }

    // Service callbacks and the visible Activity use this state on the main thread only.
    private static State state = State.IDLE;
    private static Runnable listener;

    static State state() { return state; }

    static void observe(Runnable observer) { listener = observer; }

    static void unobserve(Runnable observer) {
        if (listener == observer) listener = null;
    }

    static void setState(State next) {
        state = next;
        if (listener != null) listener.run();
    }

    private boolean started;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            NotificationManager manager = getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, "蓝牙接收状态", NotificationManager.IMPORTANCE_LOW));
            PendingIntent openApp = PendingIntent.getActivity(this, 0,
                    new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
            Notification notification = new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_notify_sync)
                    .setContentTitle("SI2NowBar 蓝牙接收")
                    .setContentText("点按返回应用管理蓝牙前台模式")
                    .setContentIntent(openApp)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .build();

            startForeground(NOTIFICATION_ID, notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
            RfcommClientService.startLink(this);
            started = true;
            setState(State.RUNNING);
        } catch (RuntimeException e) {
            Log.w(RfcommClientService.TAG, "Foreground link could not start", e);
            setState(State.ERROR);
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        // Only remove foreground protection; the existing CDM path owns its lifecycle.
        stopForeground(STOP_FOREGROUND_REMOVE);
        if (started && state == State.RUNNING) setState(State.IDLE);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
