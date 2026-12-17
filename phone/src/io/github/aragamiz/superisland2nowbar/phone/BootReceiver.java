package io.github.aragamiz.superisland2nowbar.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        FileLogger.init(context);
        FileLogger.i(RfcommServerService.TAG, "BootReceiver triggered: " + intent.getAction());
        try {
            context.startForegroundService(new Intent(context, RfcommServerService.class));
        } catch (Exception e) {
            FileLogger.w(RfcommServerService.TAG, "BootReceiver start FGS failed: " + e.getMessage());
        }
    }
}
