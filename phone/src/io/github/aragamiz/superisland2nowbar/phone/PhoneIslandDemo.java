package io.github.aragamiz.superisland2nowbar.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONObject;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 20-second synchronized Super Island simulator:
 * - Updates 17u's local Android 17 Promoted Live Update + HyperOS miui.focus.param every 2s (0% -> 100%)
 * - Simultaneously pushes synchronized updates (with real installed app logo!) to Galaxy Watch8 Now Bar
 */
public final class PhoneIslandDemo {
    private static final String TAG = "SI2NB_Demo";
    private static final String DEMO_CHANNEL = "si2nb_live_demo";
    private static final int DEMO_NOTIF_ID = 3001;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final Map<String, Runnable> runningTasks = new ConcurrentHashMap<>();

    private PhoneIslandDemo() {}

    public static void ensureChannel(Context ctx) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                DEMO_CHANNEL,
                "超级岛实况测试",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        ch.setSound(null, null);
        ch.enableVibration(false);
        nm.createNotificationChannel(ch);
    }

    private static final class Frame {
        final int progress;
        final String progressType;
        final String shortText;
        final String title;
        final String text;

        Frame(int progress, String progressType, String shortText, String title, String text) {
            this.progress = progress;
            this.progressType = progressType;
            this.shortText = shortText;
            this.title = title;
            this.text = text;
        }
    }

    public static void startSimulation(Context ctx, String preset, boolean alsoPushToWatch) {
        final Context appCtx = ctx.getApplicationContext();
        ensureChannel(appCtx);
        // Keep a single non-grouped ongoing notification on 17u so Android 17 grants PROMOTED_ONGOING
        for (Runnable r : runningTasks.values()) MAIN.removeCallbacks(r);
        runningTasks.clear();

        final long startNow = System.currentTimeMillis();
        final int notifId = DEMO_NOTIF_ID;
        final String key;
        final String app;
        final String colorHex;
        final int fgColor;
        final int points;
        final String category;
        final String[] candidatePkgs;
        final String vectorFallback;
        final int timerMode;
        final long timerWallMs;
        final Frame[] frames;

        switch (preset) {
            case "meituan":
                key = "sim_meituan";
                app = "美团外卖";
                colorHex = "#FFD100";
                fgColor = 0xFF1A1A1A;
                points = 4;
                category = Notification.CATEGORY_EVENT;
                candidatePkgs = new String[]{"com.sankuai.meituan.takeoutnew", "com.sankuai.meituan"};
                vectorFallback = "multi_node";
                timerMode = 0;
                timerWallMs = 0L;
                frames = new Frame[]{
                        new Frame(10, "multi_node", "商家备餐中", "美团外卖 · 商家已接单", "预计 18 分钟送达 · 商家正在制作餐品"),
                        new Frame(22, "multi_node", "骑手赶往店", "美团外卖 · 骑手已接单", "骑手正前往门店取餐 · 预计 15 分钟"),
                        new Frame(35, "multi_node", "骑手已取餐", "美团外卖 · 骑手已取餐", "骑手已出发 · 距您 1.5km · 预计 12 分钟"),
                        new Frame(48, "multi_node", "距您 1.1km", "美团外卖 · 配送中", "骑手距您 1.1km · 预计 9 分钟送达"),
                        new Frame(60, "multi_node", "距您 700m", "美团外卖 · 配送中", "骑手距您 700m · 预计 6 分钟送达"),
                        new Frame(72, "multi_node", "距您 400m", "美团外卖 · 即将送达", "骑手距您 400m · 预计 4 分钟送达"),
                        new Frame(82, "multi_node", "距您 200m", "美团外卖 · 即将送达", "骑手距您 200m · 预计 2 分钟送达"),
                        new Frame(92, "multi_node", "距您 60m", "美团外卖 · 马上送达", "骑手已到达楼下 · 请准备取餐"),
                        new Frame(98, "multi_node", "即将放柜", "美团外卖 · 即将送达", "骑手正在放置外卖柜…"),
                        new Frame(100, "multi_node", "已送达", "美团外卖 · 餐品已送达", "已送达指定位置，祝您用餐愉快！")
                };
                break;

            case "didi":
                key = "sim_didi";
                app = "滴滴出行";
                colorHex = "#FF7A00";
                fgColor = Color.WHITE;
                points = 3;
                category = Notification.CATEGORY_TRANSPORT;
                candidatePkgs = new String[]{"com.sdu.didi.psnger"};
                vectorFallback = "indeterminate";
                timerMode = 0;
                timerWallMs = 0L;
                frames = new Frame[]{
                        new Frame(0, "indeterminate", "正在叫车", "滴滴快车 · 呼叫周边车辆", "正在为您呼叫附近快车 · 已通知 14 位司机"),
                        new Frame(0, "indeterminate", "匹配司机中", "滴滴快车 · 正在分配车辆", "已为您加速呼叫 · 预计 10 秒内接单"),
                        new Frame(20, "multi_node", "京A·D8866", "滴滴快车 · 京A·D8866 已接单", "白色比亚迪汉 · 距您 1.6km · 预计 5 分钟"),
                        new Frame(35, "multi_node", "京A·D8866 4分", "滴滴快车 · 京A·D8866 赶来中", "白色比亚迪汉 · 距您 1.2km · 预计 4 分钟"),
                        new Frame(50, "multi_node", "京A·D8866 3分", "滴滴快车 · 京A·D8866 赶来中", "白色比亚迪汉 · 距您 850m · 预计 3 分钟"),
                        new Frame(65, "multi_node", "京A·D8866 2分", "滴滴快车 · 京A·D8866 即将到达", "白色比亚迪汉 · 距您 450m · 预计 2 分钟"),
                        new Frame(78, "multi_node", "京A·D8866 200m", "滴滴快车 · 京A·D8866 即将到达", "白色比亚迪汉 · 距您 200m · 预计 1 分钟"),
                        new Frame(90, "multi_node", "京A·D8866 50m", "滴滴快车 · 京A·D8866 马上到", "白色比亚迪汉已进入上车区 · 请核对车牌"),
                        new Frame(96, "multi_node", "京A·D8866 靠边", "滴滴快车 · 京A·D8866 靠边停车", "白色比亚迪汉 · 正在东门上车点停靠"),
                        new Frame(100, "multi_node", "京A·D8866 已到", "滴滴快车 · 京A·D8866 已到达", "白色比亚迪汉已在东门上车点等候，请上车")
                };
                break;

            case "amap":
                key = "sim_amap";
                app = "高德地图";
                colorHex = "#00C853";
                fgColor = Color.WHITE;
                points = 3;
                category = Notification.CATEGORY_NAVIGATION;
                candidatePkgs = new String[]{"com.autonavi.minimap", "com.baidu.BaiduMap"};
                vectorFallback = "navigation";
                timerMode = 0;
                timerWallMs = 0L;
                frames = new Frame[]{
                        new Frame(10, "multi_node", "500m直行", "高德导航 · 前方 500m 直行", "沿深南大道主路行驶 · 剩余 12 分钟 4.8km"),
                        new Frame(20, "multi_node", "350m直行", "高德导航 · 前方 350m 直行", "保持中间车道 · 剩余 10 分钟 4.1km"),
                        new Frame(32, "multi_node", "200m右转", "高德导航 · 前方 200m 右转", "右转进入科技园路 · 剩余 8 分钟 3.2km"),
                        new Frame(44, "multi_node", "80m右转", "高德导航 · 准备右转", "80 米后右转进入科技园路 · 剩余 7 分钟 2.5km"),
                        new Frame(56, "multi_node", "300m直行", "高德导航 · 沿科技园路直行", "前方红绿灯直行 · 剩余 5 分钟 1.8km"),
                        new Frame(68, "multi_node", "150m左转", "高德导航 · 前方 150m 左转", "左转进入高新南一道 · 剩余 4 分钟 1.1km"),
                        new Frame(78, "multi_node", "50m左转", "高德导航 · 准备左转", "50 米后左转进入高新南一道 · 剩余 2 分钟 600m"),
                        new Frame(88, "multi_node", "120m到达", "高德导航 · 即将到达", "目的地在道路右侧 120 米处 · 剩余 1 分钟"),
                        new Frame(96, "multi_node", "30m右侧", "高德导航 · 准备停车", "目的地在前方右侧 30 米"),
                        new Frame(100, "multi_node", "已到达", "高德导航 · 已到达目的地", "本次导航结束，全程 4.8km")
                };
                break;

            case "jd":
                key = "sim_jd";
                app = "京东";
                colorHex = "#E1251B";
                fgColor = Color.WHITE;
                points = 4;
                category = Notification.CATEGORY_EVENT;
                candidatePkgs = new String[]{"com.jingdong.app.mall"};
                vectorFallback = "multi_node";
                timerMode = 0;
                timerWallMs = 0L;
                frames = new Frame[]{
                        new Frame(12, "multi_node", "京东已揽收", "京东快递 · 商品已出库", "已由京东物流揽收 · 发往本地分拣中心"),
                        new Frame(25, "multi_node", "分拣中", "京东快递 · 到达分拣中心", "正在发往【深圳南山营业部】"),
                        new Frame(40, "multi_node", "到达营业部", "京东快递 · 已到派送站点", "已到达南山营业部 · 等待快递员分配"),
                        new Frame(52, "multi_node", "派送中·4站", "京东快递 · 快递员已出发", "快递员正在派送 · 距您还有 4 站"),
                        new Frame(64, "multi_node", "派送中·2站", "京东快递 · 正在派送", "快递员距您 600m · 还有 2 站"),
                        new Frame(76, "multi_node", "距您 200m", "京东快递 · 即将送达", "快递员距您 200m · 预计 5 分钟送达"),
                        new Frame(86, "multi_node", "已到小区", "京东快递 · 即将送达", "快递员已进入小区 · 准备投递"),
                        new Frame(94, "multi_node", "正在投柜", "京东快递 · 正在投递丰巢", "正在为您投递至丰巢智能柜…"),
                        new Frame(98, "multi_node", "生成取件码", "京东快递 · 即将完成", "包裹已入柜，正在同步取件码"),
                        new Frame(100, "multi_node", "取件码482910", "京东快递 · 已送达丰巢柜", "请凭取件码 482910 前往 2 号门丰巢柜取件")
                };
                break;

            case "taobao":
                key = "sim_taobao";
                app = "淘宝快递";
                colorHex = "#FF5000";
                fgColor = Color.WHITE;
                points = 4;
                category = Notification.CATEGORY_EVENT;
                candidatePkgs = new String[]{"com.taobao.taobao", "com.cainiao.wireless", "com.sf.activity"};
                vectorFallback = "multi_node";
                timerMode = 0;
                timerWallMs = 0L;
                frames = new Frame[]{
                        new Frame(15, "multi_node", "已发货", "淘宝/菜鸟 · 快递已揽收", "顺丰速运已揽收 · 发往【深圳转运中心】"),
                        new Frame(30, "multi_node", "干线运输", "淘宝/菜鸟 · 运输中", "包裹已到达【深圳南山集散中心】"),
                        new Frame(45, "multi_node", "到达驿站区", "淘宝/菜鸟 · 待派件", "已到达派送网点 · 预计今日送达"),
                        new Frame(60, "multi_node", "派件中", "淘宝/菜鸟 · 正在派件", "菜鸟快递员正在派送您的包裹"),
                        new Frame(72, "multi_node", "距驿站300m", "淘宝/菜鸟 · 即将到达驿站", "包裹距【科技园菜鸟驿站】300 米"),
                        new Frame(84, "multi_node", "到达驿站", "淘宝/菜鸟 · 正在入库", "已到达【科技园菜鸟驿站】，正在扫码入库"),
                        new Frame(92, "multi_node", "分配货架中", "淘宝/菜鸟 · 即将可取", "正在分配货架编号…"),
                        new Frame(96, "multi_node", "即将完成", "淘宝/菜鸟 · 已上架", "包裹已上架，准备推送取件码"),
                        new Frame(100, "multi_node", "码 3-2-1048", "淘宝/菜鸟 · 已入库请取件", "取件码 3-2-1048 · 科技园菜鸟驿站（21:00前）"),
                        new Frame(100, "multi_node", "码 3-2-1048", "淘宝/菜鸟 · 待取件", "取件码 3-2-1048 · 凭码到科技园菜鸟驿站领取")
                };
                break;

            case "countdown":
                key = "sim_countdown";
                app = "时钟";
                colorHex = "#2979FF";
                fgColor = Color.WHITE;
                points = -1;
                category = Notification.CATEGORY_STOPWATCH;
                candidatePkgs = new String[]{"com.android.deskclock"};
                vectorFallback = "stopwatch";
                timerMode = -1;
                timerWallMs = startNow + 20_000L;
                frames = new Frame[]{
                        new Frame(-1, "none", "倒计时", "20秒同步倒计时", "手机与手表本地原生跳秒同步测试"),
                        new Frame(100, "none", "计时结束", "倒计时已结束", "20 秒倒计时完成！")
                };
                break;

            default:
                return;
        }

        final int bgColor = Color.parseColor(colorHex);
        final String logoMode = ChatIslandRuleEngine.getLogoMode(appCtx);
        final Bitmap logo = "monogram".equals(logoMode)
                ? LogoGenerator.drawMonogramLogo(app, bgColor, fgColor, 64)
                : LogoGenerator.resolvePresetLogo(appCtx, vectorFallback, bgColor, fgColor, candidatePkgs);
        final String iconB64 = LogoGenerator.bitmapToBase64(logo);

        // Special case: 20s native countdown timer (send start once, then completion at 20s)
        if ("countdown".equals(preset)) {
            postStep(appCtx, notifId, key, app, colorHex, bgColor, points, category, logo, iconB64,
                    timerMode, timerWallMs, frames[0], alsoPushToWatch);
            Runnable endTask = () -> {
                runningTasks.remove(preset);
                postStep(appCtx, notifId, key, app, colorHex, bgColor, points, category, logo, iconB64,
                        0, 0L, frames[1], alsoPushToWatch);
            };
            runningTasks.put(preset, endTask);
            MAIN.postDelayed(endTask, 20_000L);
            return;
        }

        // Standard 10-step 20-second animation (every 2 seconds)
        final int[] stepIdx = {0};
        Runnable ticker = new Runnable() {
            @Override
            public void run() {
                int idx = stepIdx[0];
                if (idx >= frames.length) {
                    runningTasks.remove(preset);
                    return;
                }
                postStep(appCtx, notifId, key, app, colorHex, bgColor, points, category, logo, iconB64,
                        timerMode, timerWallMs, frames[idx], alsoPushToWatch);
                stepIdx[0] = idx + 1;
                if (stepIdx[0] < frames.length) {
                    MAIN.postDelayed(this, 2000L);
                } else {
                    runningTasks.remove(preset);
                }
            }
        };
        runningTasks.put(preset, ticker);
        MAIN.post(ticker);
    }

    private static void postStep(
            Context ctx, int notifId, String key, String app, String colorHex, int bgColor,
            int points, String category, Bitmap logo, String iconB64,
            int timerMode, long timerWallMs, Frame f, boolean alsoPushToWatch
    ) {
        try {
            long now = System.currentTimeMillis();
            Intent delIntent = new Intent(DebugReceiver.ACTION_CLEAR_TEST);
            delIntent.setClass(ctx, DebugReceiver.class);
            delIntent.putExtra("key", key);
            PendingIntent delPi = PendingIntent.getBroadcast(
                    ctx, notifId + 2000, delIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b = new Notification.Builder(ctx, DEMO_CHANNEL)
                    .setSmallIcon(Icon.createWithBitmap(logo))
                    .setLargeIcon(logo)
                    .setColor(bgColor)
                    .setContentTitle(f.title)
                    .setContentText(f.text)
                    .setSubText(app)
                    .setOngoing(false)
                    .setAutoCancel(false)
                    .setDeleteIntent(delPi)
                    .setOnlyAlertOnce(true)
                    .setCategory(category);

            if (timerMode != 0 && timerWallMs > 0) {
                b.setWhen(timerWallMs);
                b.setShowWhen(true);
                b.setUsesChronometer(true);
                b.setChronometerCountDown(timerMode < 0);
            } else if (f.progress >= 0) {
                boolean indet = "indeterminate".equals(f.progressType);
                b.setProgress(100, f.progress, indet);
                // Apply Android 16/17 native Notification.ProgressStyle via reflection for real 17u Super Island bar!
                applyAndroidProgressStyle(b, f.progress, indet, points, bgColor);
            }

            Bundle extras = new Bundle();
            extras.putBoolean("android.requestPromotedOngoing", true);
            extras.putString("android.shortCriticalText", f.shortText);
            extras.putString("miui.focus.param", buildFocusJson(
                    app, f.title, f.text, f.shortText, f.progress, points, colorHex, timerMode, timerWallMs, now));
            b.addExtras(extras);
            tryReflect(b, "setRequestPromotedOngoing", new Class[]{boolean.class}, new Object[]{true});
            tryReflect(b, "setShortCriticalText", new Class[]{String.class}, new Object[]{f.shortText});

            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.notify(notifId, b.build());
            }

            if (alsoPushToWatch) {
                JSONObject j = new JSONObject();
                j.put("type", "island_post");
                j.put("key", key);
                j.put("app", app);
                j.put("title", f.title);
                j.put("text", f.text);
                j.put("shortText", f.shortText);
                j.put("progress", f.progress);
                j.put("progressMax", 100);
                j.put("progressPoints", points);
                j.put("progressType", f.progressType);
                j.put("colorReach", colorHex);
                j.put("iconB64", iconB64);
                j.put("timerMode", timerMode);
                j.put("timerWallMs", timerWallMs);
                j.put("phoneNowMs", now);
                j.put("category", category);
                RfcommServerService.sendJson(j);
            }
            Log.i(TAG, "Sim tick [" + key + "] prog=" + f.progress + "% short=" + f.shortText);
        } catch (Exception e) {
            Log.e(TAG, "postStep error", e);
        }
    }

    /** Uses Android 16/17 Notification.ProgressStyle reflectively so 17u renders native segmented live bar. */
    private static void applyAndroidProgressStyle(Notification.Builder b, int progress, boolean indet, int points, int color) {
        try {
            Class<?> psCls = Class.forName("android.app.Notification$ProgressStyle");
            Object ps = psCls.getDeclaredConstructor().newInstance();
            if (indet) {
                psCls.getMethod("setProgressIndeterminate", boolean.class).invoke(ps, true);
            } else {
                psCls.getMethod("setProgress", int.class).invoke(ps, progress);
                Class<?> segCls = Class.forName("android.app.Notification$ProgressStyle$Segment");
                Constructor<?> segCtor = segCls.getConstructor(int.class);
                Object seg = segCtor.newInstance(100);
                segCls.getMethod("setColor", int.class).invoke(seg, color);
                psCls.getMethod("addProgressSegment", segCls).invoke(ps, seg);

                if (points >= 2) {
                    Class<?> ptCls = Class.forName("android.app.Notification$ProgressStyle$Point");
                    Constructor<?> ptCtor = ptCls.getConstructor(int.class);
                    for (int i = 1; i < points; i++) {
                        int pos = (int) Math.round(i * 100.0 / points);
                        Object pt = ptCtor.newInstance(pos);
                        ptCls.getMethod("setColor", int.class).invoke(pt, color);
                        psCls.getMethod("addProgressPoint", ptCls).invoke(ps, pt);
                    }
                }
            }
            b.setStyle((Notification.Style) ps);
        } catch (Throwable ignored) {}
    }

    public static void stopSimulation(String preset) {
        Runnable r = runningTasks.remove(preset);
        if (r != null) MAIN.removeCallbacks(r);
    }

    public static void stopSimulationByKey(Context ctx, String key) {
        if (key == null || key.isEmpty()) return;
        String preset = key.startsWith("sim_") ? key.substring(4) : key;
        stopSimulation(preset);
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(DEMO_NOTIF_ID);
    }

    public static boolean stopAllAndClear(Context ctx, boolean alsoClearWatch) {
        for (Runnable r : runningTasks.values()) {
            MAIN.removeCallbacks(r);
        }
        runningTasks.clear();
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) {
            for (int id = 3001; id <= 3007; id++) nm.cancel(id);
            try {
                for (android.service.notification.StatusBarNotification sbn : nm.getActiveNotifications()) {
                    if (sbn != null && sbn.getId() != 1001) {
                        nm.cancel(sbn.getTag(), sbn.getId());
                    }
                }
            } catch (Throwable ignored) {}
        }
        if (alsoClearWatch) {
            return RfcommServerService.requestWatchClearAll();
        }
        return true;
    }

    private static String buildFocusJson(
            String app, String title, String text, String shortText,
            int progress, int points, String colorHex, int timerMode, long timerWallMs, long now
    ) {
        try {
            JSONObject v2 = new JSONObject();
            v2.put("protocol", 3);
            v2.put("ticker", shortText);
            v2.put("aodTitle", title);
            JSONObject base = new JSONObject();
            base.put("title", title);
            base.put("content", text);
            v2.put("baseInfo", base);

            JSONObject island = new JSONObject();
            island.put("islandProperty", 1);
            island.put("highlightColor", colorHex);
            JSONObject big = new JSONObject();
            JSONObject ti = new JSONObject();
            ti.put("title", shortText);
            big.put("textInfo", ti);
            island.put("bigIslandArea", big);
            v2.put("param_island", island);

            if (progress >= 0) {
                if (points >= 2) {
                    JSONObject mpi = new JSONObject();
                    mpi.put("title", title);
                    mpi.put("content", text);
                    mpi.put("progress", progress);
                    mpi.put("points", points);
                    mpi.put("color", colorHex);
                    v2.put("multiProgressInfo", mpi);
                } else {
                    JSONObject pi = new JSONObject();
                    pi.put("title", title);
                    pi.put("progress", progress);
                    pi.put("colorReach", colorHex);
                    v2.put("progressInfo", pi);
                }
            }
            if (timerMode != 0 && timerWallMs > 0) {
                JSONObject hi = new JSONObject();
                JSONObject tInfo = new JSONObject();
                tInfo.put("timerType", timerMode);
                tInfo.put("timerWhen", timerWallMs);
                tInfo.put("timerSystemCurrent", now);
                hi.put("timerInfo", tInfo);
                v2.put("highlightInfo", hi);
            }
            JSONObject root = new JSONObject();
            root.put("protocol", 1);
            root.put("ticker", shortText);
            root.put("title", title);
            root.put("content", text);
            root.put("param_v2", v2);
            return root.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    private static void tryReflect(Object target, String name, Class<?>[] types, Object[] args) {
        try {
            Method m = target.getClass().getMethod(name, types);
            m.invoke(target, args);
        } catch (Throwable ignored) {}
    }
}
