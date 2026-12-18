package io.github.aragamiz.superisland2nowbar.phone;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import org.json.JSONObject;

public class DebugReceiver extends BroadcastReceiver {
    public static final String ACTION_PING = "io.github.aragamiz.superisland2nowbar.phone.PING";
    public static final String ACTION_PUSH_TEST = "io.github.aragamiz.superisland2nowbar.phone.PUSH_TEST";
    public static final String ACTION_CLEAR_TEST = "io.github.aragamiz.superisland2nowbar.phone.CLEAR_TEST";
    public static final String ACTION_SYNC_ALL = "io.github.aragamiz.superisland2nowbar.phone.SYNC_ALL";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        try {
            if (ACTION_PING.equals(action)) {
                JSONObject obj = new JSONObject();
                obj.put("type", "ping");
                obj.put("ts", System.currentTimeMillis());
                RfcommServerService.sendJson(obj);
            } else if (ACTION_PUSH_TEST.equals(action)) {
                JSONObject obj = new JSONObject();
                obj.put("type", "island_post");
                obj.put("key", intent.getStringExtra("key") != null ? intent.getStringExtra("key") : "test_1");
                obj.put("title", intent.getStringExtra("title") != null ? intent.getStringExtra("title") : "美团外卖");
                obj.put("text", intent.getStringExtra("text") != null ? intent.getStringExtra("text") : "骑手距您 300m · 预计 3 分钟送达");
                obj.put("shortText", intent.getStringExtra("shortText") != null ? intent.getStringExtra("shortText") : "3分钟送达");
                obj.put("progress", intent.getIntExtra("progress", 65));
                obj.put("progressMax", intent.getIntExtra("progressMax", 100));
                RfcommServerService.sendJson(obj);
            } else if (ACTION_CLEAR_TEST.equals(action)) {
                String key = intent.getStringExtra("key") != null ? intent.getStringExtra("key") : "test_1";
                PhoneIslandDemo.stopSimulationByKey(context, key);
                JSONObject obj = new JSONObject();
                obj.put("type", "island_remove");
                obj.put("key", key);
                RfcommServerService.sendJson(obj);
            } else if (ACTION_SYNC_ALL.equals(action)) {
                SuperIslandListenerService.syncAllToWatch();
            }
        } catch (Exception e) {
            Log.e(RfcommServerService.TAG, "DebugReceiver error", e);
        }
    }
}
