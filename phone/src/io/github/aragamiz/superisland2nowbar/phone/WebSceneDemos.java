package io.github.aragamiz.superisland2nowbar.phone;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.os.Bundle;

import org.json.JSONObject;

/**
 * Full 20-scenario Web Prototype Demo catalog for Phone Debug Panel with live adjustable progress (0..100).
 */
public final class WebSceneDemos {
    public static final class Scene {
        public final String id;
        public final String label;
        public final String appName;
        public final String pkg;
        public final String colorHex;
        public final String title;
        public final String subtitle;
        public final String shortText;
        public final String progressType;
        public final int defaultProgress; // -1 = no progress bar/ring
        public final int points;
        public final String category;
        public final int timerMode;

        Scene(String id, String label, String appName, String pkg, String colorHex,
              String title, String subtitle, String shortText, String progressType,
              int defaultProgress, int points, String category, int timerMode) {
            this.id = id;
            this.label = label;
            this.appName = appName;
            this.pkg = pkg;
            this.colorHex = colorHex;
            this.title = title;
            this.subtitle = subtitle;
            this.shortText = shortText;
            this.progressType = progressType;
            this.defaultProgress = defaultProgress;
            this.points = points;
            this.category = category;
            this.timerMode = timerMode;
        }
    }

    public static final Scene[] SCENES = new Scene[]{
            new Scene("meituan", "美团外卖 · 多节点", "美团外卖", "com.sankuai.meituan.takeoutnew", "#FFD100",
                    "骑手正在赶来", "预计 19:50 送达 · 麻辣香锅等 2 件", "距 350m", "multi_node", 75, 5, Notification.CATEGORY_EVENT, 0),
            new Scene("didi", "滴滴出行 · 接驾", "滴滴出行", "com.sdu.didi.psnger", "#FF7D00",
                    "距您 920m", "白色广汽埃安 S · 京A·D8821", "3分到达", "multi_node", 50, 5, Notification.CATEGORY_TRANSPORT, 0),
            new Scene("amap", "高德地图 · 导航", "高德地图", "com.autonavi.minimap", "#00C853",
                    "右转进入科技园路", "剩余 8 分钟 · 2.4 km · 19:50 到达", "120m 右转", "continuous", 64, -1, Notification.CATEGORY_NAVIGATION, 0),
            new Scene("flight", "铁路12306 · 检票", "铁路12306", "com.MobileTicket", "#38BDF8",
                    "G1204 正在检票", "深圳北 → 广州南 · 14车06A · 08B口", "8B 检票", "continuous", 82, -1, Notification.CATEGORY_TRANSPORT, 0),
            new Scene("pickup", "霸王茶姬 · 取餐码", "霸王茶姬", "com.bwcj.tea", "#D97706",
                    "请凭码取餐 #A308", "伯牙绝弦(大杯/少冰) · 科技园店", "取餐 #A308", "none", -1, -1, Notification.CATEGORY_EVENT, 0),
            new Scene("download", "系统更新 · 下载", "系统更新", "com.android.updater", "#3B82F6",
                    "正在下载更新包", "2.1 GB / 3.1 GB · 18.4 MB/s · 剩54秒", "下载 68%", "continuous", 68, -1, Notification.CATEGORY_PROGRESS, 0),
            new Scene("media", "音乐岛 · Twinkle World", "网易云音乐", "com.netease.cloudmusic", "#38BDF8",
                    "Twinkle World", "P*Light / 初音ミク · Miku Album · 03:47/04:10", "♫ Twinkle", "continuous", 90, -1, Notification.CATEGORY_TRANSPORT, 0),
            new Scene("call", "微信语音通话", "微信语音", "com.tencent.mm", "#22C55E",
                    "张工 · 语音通话", "Wi-Fi 高清语音 · 麦克风已开启", "04:18", "none", -1, -1, Notification.CATEGORY_CALL, 1),
            new Scene("workout", "三星健康 · 户外跑", "三星健康", "com.sec.android.app.shealth", "#10B981",
                    "户外跑步中 4.28 km", "配速 5'12\" · 心率 152 bpm · 318 kcal", "22:14 跑", "none", -1, -1, Notification.CATEGORY_WORKOUT, 1),
            new Scene("timer", "系统倒计时器", "计时器", "com.samsung.android.watch.timer", "#7F73FF",
                    "泡面计时器", "15 分钟倒计时 · 19:56 响铃", "14:28", "continuous", 62, -1, Notification.CATEGORY_STOPWATCH, -1),
            new Scene("stopwatch", "系统秒表正计时", "秒表", "com.samsung.android.watch.stopwatch", "#727FFF",
                    "秒表计时", "计次 02 · 上次 00:41.12", "01:24", "none", -1, -1, Notification.CATEGORY_STOPWATCH, 1),
            new Scene("recorder", "录音机", "录音机", "com.android.soundrecorder", "#B2454A",
                    "正在录音", "高音质模式 · 立体声降噪", "00:46", "none", -1, -1, Notification.CATEGORY_EVENT, 1),
            new Scene("chat", "微信群 @提及", "微信", "com.tencent.mm", "#07C160",
                    "林敏 @ 产品发布群", "明天下午 14:30 发版检查 ok 吗？", "@你 · 14:30", "none", -1, -1, Notification.CATEGORY_MESSAGE, 0),
            new Scene("system", "澎湃 120W 秒充", "系统模式", "com.android.settings", "#0EA5E9",
                    "极速充电 & 睡眠模式", "电量 78% · 距充满约 7 分钟 · 勿扰已同步", "⚡120W 78%", "continuous", 78, -1, Notification.CATEGORY_PROGRESS, 0),
            new Scene("cast", "投屏 / 屏幕共享", "屏幕共享", "com.milink.service", "#A855F7",
                    "正在共享屏幕", "客厅小米电视 · 4K HDR · 隐私保护已开启", "投屏 12:08", "none", -1, -1, Notification.CATEGORY_EVENT, 1),
            new Scene("mcdonald", "麦当劳点餐 · A082", "麦当劳", "com.mcdonalds.gma.cn", "#FFC72C",
                    "请凭码取餐 A082", "巨无霸套餐(大薯/零度) · 科技园店", "取餐 A082", "multi_node", 67, 4, Notification.CATEGORY_EVENT, 0),
            new Scene("cainiao", "菜鸟驿站 · 取件码", "菜鸟驿站", "com.cainiao.wireless", "#008CFF",
                    "取件码 3-2-1048", "科技园菜鸟驿站 · 21:00 营业结束", "码 3-2-1048", "multi_node", 100, 4, Notification.CATEGORY_EVENT, 0),
            new Scene("calendar", "小米日历 · 日程倒计时", "小米日历", "com.xiaomi.calendar", "#2563EB",
                    "产品版本评审会", "14:30 – 15:30 · 3号会议室 · 15分钟后", "15m 评审会", "continuous", 72, -1, Notification.CATEGORY_EVENT, -1),
            new Scene("weather", "小米天气 · 暴雨预警", "小米天气", "com.miui.weather2", "#0284C7",
                    "短时强降水预警", "南山区 · 预计 25 分钟后开始降雨 · 注意带伞", "25分后有雨", "none", -1, -1, Notification.CATEGORY_EVENT, 0),
            new Scene("qq", "QQ 群消息", "QQ", "com.tencent.mobileqq", "#12B7F5",
                    "阿杰 @ 极客技术群", "@你 晚上 19:00 发版检查 OK 吗？", "QQ @你 19:00", "none", -1, -1, Notification.CATEGORY_MESSAGE, 0)
    };

    private WebSceneDemos() {}

    public static void cancelIfMatch(Context ctx, String key) {
        if (key != null && key.startsWith("web_demo_")) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null) nm.cancel(3002);
        }
    }

    public static void pushScene(Context ctx, int idx, int customProgress, boolean pushWatch) {
        if (idx < 0 || idx >= SCENES.length) return;
        Scene s = SCENES[idx];
        int prog = s.defaultProgress >= 0 ? Math.max(0, Math.min(100, customProgress)) : -1;
        int bgColor = Color.parseColor(s.colorHex);
        String logoMode = ChatIslandRuleEngine.getLogoMode(ctx);
        String iconB64 = LogoGenerator.resolveBadgeIconBase64(ctx, s.pkg, s.appName, s.colorHex, logoMode);

        long now = System.currentTimeMillis();
        long wallMs = s.timerMode > 0 ? (now - 46_000L) : (s.timerMode < 0 ? now + 868_000L : 0L);

        PhoneIslandDemo.ensureChannel(ctx);
        try {
            String key = "web_demo_" + s.id;
            Intent delIntent = new Intent(DebugReceiver.ACTION_CLEAR_TEST);
            delIntent.setClass(ctx, DebugReceiver.class);
            delIntent.putExtra("key", key);
            PendingIntent delPi = PendingIntent.getBroadcast(
                    ctx, 3002, delIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            Notification.Builder b = new Notification.Builder(ctx, "si2nb_live_demo")
                    .setSmallIcon(Icon.createWithBitmap(LogoGenerator.drawMonogramLogo(s.appName, bgColor, Color.WHITE, 48)))
                    .setColor(bgColor)
                    .setContentTitle(s.appName + " · " + s.title)
                    .setContentText(s.subtitle)
                    .setOngoing(false)
                    .setAutoCancel(false)
                    .setDeleteIntent(delPi)
                    .setOnlyAlertOnce(true)
                    .setCategory(s.category);
            if (prog >= 0) b.setProgress(100, prog, false);
            Bundle ex = new Bundle();
            ex.putBoolean("android.requestPromotedOngoing", true);
            ex.putString("android.shortCriticalText", prog >= 0 ? (s.shortText + " " + prog + "%") : s.shortText);
            b.addExtras(ex);
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null) nm.notify(3002, b.build());
        } catch (Exception ignored) {}

        if (pushWatch) {
            try {
                JSONObject j = new JSONObject();
                j.put("type", "island_post");
                j.put("key", "web_demo_" + s.id);
                j.put("app", s.appName);
                j.put("scene", s.id);
                j.put("title", s.title);
                j.put("text", s.subtitle);
                j.put("shortText", s.shortText);
                j.put("progress", prog);
                j.put("progressMax", 100);
                j.put("progressPoints", s.points);
                j.put("progressType", prog >= 0 ? s.progressType : "none");
                j.put("colorReach", s.colorHex);
                j.put("iconB64", iconB64);
                j.put("timerMode", s.timerMode);
                j.put("timerWallMs", wallMs);
                j.put("phoneNowMs", now);
                j.put("category", s.category);
                RfcommServerService.sendJson(j);
            } catch (Exception ignored) {}
        }
    }
}
