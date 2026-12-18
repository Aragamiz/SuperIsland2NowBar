package io.github.aragamiz.superisland2nowbar.watch;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import org.json.JSONObject;

public class DebugReceiver extends BroadcastReceiver {
    public static final String ACTION_TEST_NOWBAR = "io.github.aragamiz.superisland2nowbar.watch.TEST_NOWBAR";
    public static final String ACTION_CLEAR_NOWBAR = "io.github.aragamiz.superisland2nowbar.watch.CLEAR_NOWBAR";
    public static final String ACTION_PING = "io.github.aragamiz.superisland2nowbar.watch.PING";
    public static final String ACTION_START_LINK = "io.github.aragamiz.superisland2nowbar.watch.START_LINK";
    public static final String ACTION_DISMISS_ONE = "io.github.aragamiz.superisland2nowbar.watch.DISMISS_ONE";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        try {
            if (ACTION_TEST_NOWBAR.equals(action)) {
                String preset = intent.getStringExtra("preset");
                if (preset != null && !preset.isEmpty()) {
                    MainActivity.firePreset(context, preset);
                    return;
                }
                JSONObject j = new JSONObject();
                j.put("key", intent.getStringExtra("key") != null ? intent.getStringExtra("key") : "local_test");
                j.put("app", intent.getStringExtra("app") != null ? intent.getStringExtra("app") : "美团外卖");
                j.put("title", intent.getStringExtra("title") != null ? intent.getStringExtra("title") : "超级岛测试");
                if (intent.getStringExtra("scene") != null) j.put("scene", intent.getStringExtra("scene"));
                if (intent.getStringExtra("iconB64") != null) j.put("iconB64", intent.getStringExtra("iconB64"));
                j.put("text", intent.getStringExtra("text") != null ? intent.getStringExtra("text") : "骑手距您 300m · 预计 3 分钟送达");
                j.put("shortText", intent.getStringExtra("shortText") != null ? intent.getStringExtra("shortText") : "3分钟送达");
                j.put("progress", intent.getIntExtra("progress", 65));
                j.put("progressMax", intent.getIntExtra("progressMax", 100));
                j.put("progressPoints", intent.getIntExtra("progressPoints", 4));
                j.put("progressType", intent.getStringExtra("progressType") != null ? intent.getStringExtra("progressType") : "multi_node");
                j.put("colorReach", intent.getStringExtra("colorReach") != null ? intent.getStringExtra("colorReach") : "#FFD100");
                j.put("timerMode", intent.getIntExtra("timerMode", 0));
                j.put("timerWallMs", intent.getLongExtra("timerWallMs", 0L));
                String style = intent.getStringExtra("detailStyle");
                if (style != null && !style.isEmpty()) {
                    WatchSettings.setDetailStyle(context, style);
                }
                NowBarPublisher.post(context, j);
                if (intent.getBooleanExtra("openDetail", false)) {
                    Intent di = new Intent(context, IslandDetailActivity.class);
                    di.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    int prog = j.optInt("progress", -1);
                    int max = j.optInt("progressMax", 100);
                    String pt = j.optString("progressType", "multi_node");
                    boolean hp = prog >= 0 && max > 0 && !"none".equals(pt);
                    int pct = hp ? Math.max(0, Math.min(100, (int) Math.round(prog * 100.0 / max))) : -1;
                    di.putExtra("key", j.optString("key"));
                    di.putExtra("app", j.optString("app"));
                    di.putExtra("title", j.optString("title"));
                    di.putExtra("text", j.optString("text"));
                    di.putExtra("shortText", j.optString("shortText"));
                    di.putExtra("pct", pct);
                    di.putExtra("progressPoints", j.optInt("progressPoints", -1));
                    di.putExtra("progressType", pt);
                    int ac = 0xFF3482FF;
                    try { ac = android.graphics.Color.parseColor(j.optString("colorReach", "#3482FF")); } catch (Exception ignored) {}
                    di.putExtra("accentColor", ac);
                    di.putExtra("scene", intent.getStringExtra("scene") != null ? intent.getStringExtra("scene") : "");
                    String ib = intent.getStringExtra("iconB64");
                    if (ib == null || ib.isEmpty()) ib = j.optString("_resolvedIconB64", "");
                    if (!ib.isEmpty()) di.putExtra("iconB64", ib);
                    context.startActivity(di);
                }
            } else if (ACTION_CLEAR_NOWBAR.equals(action)) {
                NowBarPublisher.clearAll(context);
            } else if (ACTION_PING.equals(action)) {
                JSONObject p = new JSONObject();
                p.put("type", "ping");
                p.put("ts", System.currentTimeMillis());
                RfcommClientService.sendJson(p);
            } else if (ACTION_START_LINK.equals(action)) {
                RfcommClientService.startLink(context);
            } else if (ACTION_DISMISS_ONE.equals(action)) {
                String k = intent.getStringExtra("key");
                int nid = intent.getIntExtra("notifId", -1);
                if (k != null) NowBarPublisher.dismissByUser(context, k, nid);
            }
        } catch (Exception e) {
            Log.e(RfcommClientService.TAG, "DebugReceiver error", e);
        }
    }
}
