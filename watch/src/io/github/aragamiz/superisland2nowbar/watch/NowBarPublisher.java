package io.github.aragamiz.superisland2nowbar.watch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.widget.RemoteViews;

import androidx.wear.ongoing.OngoingBridgeHelper;

import org.json.JSONObject;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class NowBarPublisher {
    private static final String TAG = "SI2NB_Watch";
    private static final String CHANNEL_ID = "si2nb_nowbar";
    private static final int BASE_ID = 2000;

    private static final Map<String, Integer> keyToId = new ConcurrentHashMap<>();
    private static int nextId = BASE_ID;

    public static volatile String lastTitle = "-";
    public static volatile String lastText = "-";
    public static volatile String lastShort = "-";

    private NowBarPublisher() {}

    public static void ensureChannel(Context ctx) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID,
                ctx.getString(R.string.notif_channel_live),
                NotificationManager.IMPORTANCE_DEFAULT
        );
        ch.setSound(null, null);
        ch.enableVibration(false);
        nm.createNotificationChannel(ch);
    }

    public static void post(Context ctx, JSONObject j) {
        ensureChannel(ctx);
        String key = j.optString("key", "default");
        String appName = j.optString("app", "");
        String title = j.optString("title", "超级岛");
        String text = j.optString("text", "");
        String shortText = j.optString("shortText", title);
        int progress = j.optInt("progress", -1);
        int progressMax = j.optInt("progressMax", 100);
        int progressPoints = j.optInt("progressPoints", -1);
        String progressType = j.optString("progressType", "");
        if (progressType.isEmpty()) {
            progressType = (progress >= 0 && progressMax > 0)
                    ? (progressPoints >= 2 ? "multi_node" : "continuous")
                    : "none";
        }
        String colorHex = j.optString("colorReach", "");
        String iconB64 = j.optString("iconB64", "");
        int timerMode = j.optInt("timerMode", 0);
        long timerWallMs = j.optLong("timerWallMs", 0L);
        long phoneNowMs = j.optLong("phoneNowMs", System.currentTimeMillis());
        String category = j.optString("category", Notification.CATEGORY_EVENT);

        boolean rawNative = j.optBoolean("rawNative", false);
        boolean useBigText = j.optBoolean("bigText", false);
        int notifId = resolveOrAssignId(ctx, key);

        boolean hasProgress = progress >= 0 && progressMax > 0 && !"none".equals(progressType);
        int pct = hasProgress ? Math.max(0, Math.min(100, (int) Math.round(progress * 100.0 / progressMax))) : -1;

        String capsuleText = shortText != null ? shortText : "";
        if (!rawNative && timerMode == 0 && hasProgress && !capsuleText.contains("%")) {
            boolean hasMetric = capsuleText.matches(".*\\d.*");
            if (!hasMetric && capsuleText.length() <= 6) {
                capsuleText = capsuleText + " " + pct + "%";
            }
        }

        lastTitle = title;
        lastText = text;
        lastShort = capsuleText;

        int accentColor = parseColorOrDefault(colorHex, 0xFF3482FF);

        // Decode optional Base64 PNG logo
        Bitmap logoBmp = decodeLogo(iconB64);
        Icon fallbackIcon = Icon.createWithResource(ctx, R.mipmap.ic_launcher);
        Icon statusIcon = (logoBmp != null) ? Icon.createWithBitmap(logoBmp) : fallbackIcon;

        // Open dedicated IslandDetailActivity (NOT MainActivity QA menu!)
        Intent tapIntent = new Intent(ctx, IslandDetailActivity.class);
        tapIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        tapIntent.putExtra("key", key);
        tapIntent.putExtra("app", appName);
        tapIntent.putExtra("title", title);
        tapIntent.putExtra("text", text);
        tapIntent.putExtra("shortText", capsuleText);
        tapIntent.putExtra("pct", pct);
        tapIntent.putExtra("progressPoints", progressPoints);
        tapIntent.putExtra("progressType", progressType);
        tapIntent.putExtra("accentColor", accentColor);
        tapIntent.putExtra("timerMode", timerMode);
        tapIntent.putExtra("timerWallMs", timerWallMs);
        tapIntent.putExtra("phoneNowMs", phoneNowMs);
        tapIntent.putExtra("scene", j.optString("scene", ""));
        tapIntent.putExtra("artist", j.optString("artist", ""));
        tapIntent.putExtra("album", j.optString("album", ""));
        if (!iconB64.isEmpty()) tapIntent.putExtra("iconB64", iconB64);

        PendingIntent pi = PendingIntent.getActivity(
                ctx, notifId, tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Intent dismissIntent = new Intent(DebugReceiver.ACTION_DISMISS_ONE);
        dismissIntent.setClass(ctx, DebugReceiver.class);
        dismissIntent.putExtra("key", key);
        PendingIntent dismissPi = PendingIntent.getBroadcast(
                ctx, notifId + 10000, dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder b = new Notification.Builder(ctx, CHANNEL_ID)
                .setSmallIcon(statusIcon)
                .setContentTitle(title)
                .setContentText(text.isEmpty() ? capsuleText : text)
                .setColor(accentColor)
                .setOngoing(true)
                .setDeleteIntent(dismissPi)
                .setOnlyAlertOnce(true)
                .setLocalOnly(true)
                .setCategory(category)
                .setContentIntent(pi);

        Bundle extraTag = new Bundle();
        extraTag.putString("si2nb_key", key);
        b.addExtras(extraTag);

        b.addAction(new Notification.Action.Builder(null, ctx.getString(R.string.notif_action_close), dismissPi).build());

        if (logoBmp != null) {
            b.setLargeIcon(logoBmp);
        }

        if (useBigText) {
            b.setStyle(new Notification.BigTextStyle().bigText(text));
        }

        if (hasProgress) {
            boolean indet = "indeterminate".equals(progressType);
            b.setProgress(100, pct, indet);

            if (!rawNative) {
                RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.nowbar_progress_card);
                rv.setTextViewText(R.id.card_title, title);
                rv.setTextViewText(R.id.card_text, formatSegmentedText(text.isEmpty() ? shortText : text, 17));
                rv.setTextViewText(R.id.card_badge, indet ? ctx.getString(R.string.notif_badge_indet) : (pct + "%"));
                rv.setTextColor(R.id.card_badge, accentColor);
                rv.setProgressBar(R.id.card_progress, 100, pct, indet);
                rv.setColorStateList(R.id.card_progress, "setProgressTintList", ColorStateList.valueOf(accentColor));

                if (logoBmp != null) {
                    rv.setViewVisibility(R.id.card_icon, View.VISIBLE);
                    rv.setImageViewBitmap(R.id.card_icon, logoBmp);
                } else {
                    rv.setViewVisibility(R.id.card_icon, View.GONE);
                }

                if ("media".equals(j.optString("scene", "")) && logoBmp != null) {
                    Bitmap cardBg = makeCardCoverBackdrop(logoBmp);
                    if (cardBg != null) {
                        rv.setViewVisibility(R.id.card_cover_bg, View.VISIBLE);
                        rv.setImageViewBitmap(R.id.card_cover_bg, cardBg);
                    }
                } else {
                    rv.setViewVisibility(R.id.card_cover_bg, View.GONE);
                }

                if ("multi_node".equals(progressType) && progressPoints >= 2) {
                    int nodes = Math.min(progressPoints, 5);
                    rv.setViewVisibility(R.id.card_nodes, View.VISIBLE);
                    rv.setTextViewText(R.id.card_nodes, buildNodeRail(nodes, pct));
                    rv.setTextColor(R.id.card_nodes, accentColor);
                } else {
                    rv.setViewVisibility(R.id.card_nodes, View.GONE);
                }
                b.setCustomContentView(rv);
                b.setCustomBigContentView(rv);
            }
        }

        long timerDeltaMs = (timerMode != 0 && timerWallMs > 0) ? (timerWallMs - phoneNowMs) : 0L;
        OngoingBridgeHelper.attach(
                b,
                statusIcon,
                pi,
                notifId,
                category,
                title,
                capsuleText,
                (timerWallMs > 0 ? timerMode : 0),
                timerDeltaMs
        );

        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.notify(notifId, b.build());
            FileLogger.init(ctx);
            FileLogger.i(TAG, "Posted NowBar id=" + notifId + " key=" + key
                    + " capsule=" + capsuleText + " logo=" + (logoBmp != null)
                    + " prog=" + pct + "% (" + progressType + ")");
        }
    }

    private static Bitmap makeCardCoverBackdrop(Bitmap src) {
        try {
            int w = 160, h = 96;
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas c = new android.graphics.Canvas(out);
            android.graphics.Path clip = new android.graphics.Path();
            clip.addRoundRect(new android.graphics.RectF(0, 0, w, h), 18f, 18f, android.graphics.Path.Direction.CW);
            c.clipPath(clip);
            android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG);
            p.setAlpha(115);
            c.drawBitmap(src, null, new android.graphics.RectF(0, 0, w, h), p);
            android.graphics.Paint scrim = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.DITHER_FLAG);
            scrim.setShader(new android.graphics.LinearGradient(
                    0, 0, w, 0,
                    new int[]{0x5C090F1C, 0x99090F1C, 0xDF090F1C},
                    new float[]{0f, 0.48f, 1f},
                    android.graphics.Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, scrim);
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Breaks long semantic notifications cleanly at delimiters without orphan single-character lines. */
    public static String formatSegmentedText(String raw, int maxLineUnits) {
        if (raw == null) return "";
        String cleaned = raw.trim().replaceAll("\\s+", " ");
        if (cleaned.isEmpty()) return "";
        if (visualUnits(cleaned) <= maxLineUnits) return cleaned;

        String[] parts = cleaned.split("\\s*(?:·|\\||/|—|，|,)\\s*");
        if (parts.length > 1) {
            StringBuilder out = new StringBuilder();
            StringBuilder cur = new StringBuilder();
            int lines = 1;
            for (String part : parts) {
                String p = part.trim();
                if (p.isEmpty()) continue;
                if (cur.length() == 0) {
                    cur.append(p);
                } else {
                    String cand = cur + " · " + p;
                    if (visualUnits(cand) <= maxLineUnits || lines >= 2) {
                        cur.append(" · ").append(p);
                    } else {
                        out.append(cur).append('\n');
                        cur = new StringBuilder(p);
                        lines++;
                    }
                }
            }
            if (cur.length() > 0) out.append(cur);
            if (out.indexOf("\n") > 0) return out.toString();
        }

        // Single long segment without helpful delimiter breaks cleanly avoiding 1-2 char orphans
        StringBuilder res = new StringBuilder();
        double acc = 0;
        int lastBreak = -1;
        int lineStart = 0;
        for (int i = 0; i < cleaned.length(); i++) {
            char ch = cleaned.charAt(i);
            acc += (ch <= 0x7F) ? 0.55 : 1.0;
            if (ch == ' ') lastBreak = i;
            if (acc >= maxLineUnits && i < cleaned.length() - 2) {
                int cut = (lastBreak > lineStart + 3) ? lastBreak : (i + 1);
                String tail = cleaned.substring(cut).trim();
                if (visualUnits(tail) <= 2.2 && cut - lineStart > 4) {
                    cut = Math.max(lineStart + 4, cleaned.length() - 3);
                }
                res.append(cleaned, lineStart, cut).append('\n');
                lineStart = cut;
                while (lineStart < cleaned.length() && cleaned.charAt(lineStart) == ' ') lineStart++;
                i = lineStart - 1;
                acc = 0;
                lastBreak = -1;
                if (res.toString().split("\n").length >= 2) break;
            }
        }
        if (lineStart < cleaned.length()) res.append(cleaned.substring(lineStart));
        return res.toString().trim();
    }

    private static double visualUnits(String s) {
        double u = 0;
        for (int i = 0; i < s.length(); i++) {
            u += (s.charAt(i) <= 0x7F) ? 0.55 : 1.0;
        }
        return u;
    }

    static String buildNodeRail(int totalNodes, int pct) {
        int activeIdx = (int) Math.round((pct / 100.0) * (totalNodes - 1));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < totalNodes; i++) {
            if (i > 0) {
                sb.append(i <= activeIdx ? " ━━ " : " ── ");
            }
            sb.append(i <= activeIdx ? "●" : "○");
        }
        return sb.toString();
    }

    private static Bitmap decodeLogo(String b64) {
        if (b64 == null || b64.isEmpty()) return null;
        try {
            byte[] raw = Base64.decode(b64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(raw, 0, raw.length);
        } catch (Exception e) {
            return null;
        }
    }

    private static int parseColorOrDefault(String hex, int fallback) {
        if (hex == null || hex.isEmpty()) return fallback;
        try {
            return Color.parseColor(hex);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int resolveOrAssignId(Context ctx, String key) {
        Integer existing = keyToId.get(key);
        if (existing != null) return existing;
        int found = findActiveNotifId(ctx, key);
        if (found >= 0) {
            keyToId.put(key, found);
            return found;
        }
        return keyToId.computeIfAbsent(key, k -> {
            while (isIdActive(ctx, nextId)) nextId++;
            return nextId++;
        });
    }

    private static int findActiveNotifId(Context ctx, String key) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return -1;
        try {
            for (StatusBarNotification sbn : nm.getActiveNotifications()) {
                if (sbn != null && sbn.getNotification() != null && sbn.getNotification().extras != null) {
                    if (key.equals(sbn.getNotification().extras.getString("si2nb_key"))) {
                        return sbn.getId();
                    }
                }
            }
        } catch (Throwable ignored) {}
        return -1;
    }

    private static boolean isIdActive(Context ctx, int id) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm == null) return false;
        try {
            for (StatusBarNotification sbn : nm.getActiveNotifications()) {
                if (sbn != null && sbn.getId() == id) return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static void remove(Context ctx, String key) {
        Integer id = keyToId.remove(key);
        if (id == null) {
            int activeId = findActiveNotifId(ctx, key);
            if (activeId >= 0) id = activeId;
        }
        if (id == null) return;
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) {
            nm.cancel(id);
            FileLogger.init(ctx);
            FileLogger.i(TAG, "Removed NowBar id=" + id + " key=" + key);
        }
    }

    /** Dismisses locally AND notifies the phone so active simulations stop immediately. */
    public static void dismissByUser(Context ctx, String key) {
        remove(ctx, key);
        try {
            JSONObject obj = new JSONObject();
            obj.put("type", "island_dismiss");
            obj.put("key", key);
            RfcommClientService.sendJson(obj);
        } catch (Exception ignored) {}
    }

    public static void clearAll(Context ctx) {
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) {
            try {
                for (StatusBarNotification sbn : nm.getActiveNotifications()) {
                    if (sbn != null) nm.cancel(sbn.getId());
                }
            } catch (Throwable ignored) {}
            for (Integer id : keyToId.values()) {
                nm.cancel(id);
            }
        }
        keyToId.clear();
        Log.i(TAG, "Cleared all NowBar items");
    }
}
