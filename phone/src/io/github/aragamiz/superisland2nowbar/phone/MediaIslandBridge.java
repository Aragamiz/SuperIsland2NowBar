package io.github.aragamiz.superisland2nowbar.phone;

import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bridges active Android MediaSessions (song title, artist, album, album art, playback progress)
 * to Watch Now Bar whenever HyperOS hides/absorbs music notifications inside the Media Island.
 */
public final class MediaIslandBridge {
    private static final String TAG = "SI2NB_Media";
    private static final String MEDIA_KEY_PREFIX = "media_session::";
    private static final long MIN_SYNC_INTERVAL_MS = 2500L;

    private static volatile boolean started = false;
    private static MediaSessionManager msm;
    private static ComponentName listenerComp;
    private static final Map<String, MediaController.Callback> registeredCallbacks = new ConcurrentHashMap<>();
    private static final Map<String, MediaController> activeControllers = new ConcurrentHashMap<>();
    private static String lastActiveKey = null;
    private static String lastSongTitle = "";
    private static String lastSignature = "";
    private static long lastSentAt = 0L;
    private static Handler mainHandler;
    private static Context appCtx;

    private static final MediaSessionManager.OnActiveSessionsChangedListener SESSIONS_LISTENER =
            controllers -> onSessionsChanged(controllers);

    private MediaIslandBridge() {}

    public static synchronized void start(Context ctx, ComponentName listenerComponent) {
        if (ctx == null || listenerComponent == null) return;
        appCtx = ctx.getApplicationContext();
        listenerComp = listenerComponent;
        if (mainHandler == null) mainHandler = new Handler(Looper.getMainLooper());
        if (started) {
            refreshNow(false);
            return;
        }
        try {
            msm = appCtx.getSystemService(MediaSessionManager.class);
            if (msm == null) return;
            msm.addOnActiveSessionsChangedListener(SESSIONS_LISTENER, listenerComp, mainHandler);
            started = true;
            onSessionsChanged(msm.getActiveSessions(listenerComp));
            FileLogger.i(TAG, "MediaSession bridge started");
        } catch (Throwable t) {
            FileLogger.w(TAG, "MediaSession bridge unavailable: " + t.getMessage());
        }
    }

    public static synchronized void stop() {
        started = false;
        try {
            if (msm != null) msm.removeOnActiveSessionsChangedListener(SESSIONS_LISTENER);
        } catch (Throwable ignored) {}
        clearCallbacks();
        if (lastActiveKey != null) {
            sendRemove(lastActiveKey);
            lastActiveKey = null;
        }
    }

    public static void refreshNow(boolean force) {
        if (!started || msm == null || listenerComp == null) return;
        try {
            List<MediaController> list = msm.getActiveSessions(listenerComp);
            if (force) lastSignature = "";
            onSessionsChanged(list);
        } catch (Throwable ignored) {}
    }

    private static void clearCallbacks() {
        for (Map.Entry<String, MediaController> e : activeControllers.entrySet()) {
            MediaController.Callback cb = registeredCallbacks.get(e.getKey());
            if (cb != null) {
                try { e.getValue().unregisterCallback(cb); } catch (Throwable ignored) {}
            }
        }
        registeredCallbacks.clear();
        activeControllers.clear();
    }

    private static synchronized void onSessionsChanged(List<MediaController> controllers) {
        clearCallbacks();
        if (appCtx == null || !ChatIslandRuleEngine.isMediaEnabled(appCtx)) {
            if (lastActiveKey != null) {
                sendRemove(lastActiveKey);
                lastActiveKey = null;
                lastSignature = "";
            }
            return;
        }
        if (controllers == null || controllers.isEmpty()) {
            if (lastActiveKey != null) {
                sendRemove(lastActiveKey);
                lastActiveKey = null;
                lastSignature = "";
            }
            return;
        }

        MediaController primary = pickPrimaryController(controllers);
        for (MediaController mc : controllers) {
            String pkg = mc.getPackageName();
            MediaController.Callback cb = new MediaController.Callback() {
                @Override
                public void onPlaybackStateChanged(PlaybackState state) {
                    pushController(mc, false);
                }

                @Override
                public void onMetadataChanged(MediaMetadata metadata) {
                    pushController(mc, true);
                }
            };
            try {
                mc.registerCallback(cb, mainHandler);
                registeredCallbacks.put(pkg, cb);
                activeControllers.put(pkg, mc);
            } catch (Throwable ignored) {}
        }

        if (primary != null) {
            pushController(primary, false);
        } else if (lastActiveKey != null) {
            sendRemove(lastActiveKey);
            lastActiveKey = null;
            lastSignature = "";
        }
    }

    private static MediaController pickPrimaryController(List<MediaController> list) {
        MediaController pausedCandidate = null;
        for (MediaController mc : list) {
            if (mc == null || mc.getMetadata() == null) continue;
            PlaybackState ps = mc.getPlaybackState();
            int state = ps != null ? ps.getState() : PlaybackState.STATE_NONE;
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                return mc;
            }
            if (pausedCandidate == null && state == PlaybackState.STATE_PAUSED) {
                pausedCandidate = mc;
            }
        }
        return pausedCandidate;
    }

    private static void pushController(MediaController mc, boolean force) {
        if (appCtx == null || !ChatIslandRuleEngine.isMediaEnabled(appCtx)) return;
        MediaMetadata meta = mc.getMetadata();
        PlaybackState ps = mc.getPlaybackState();
        if (meta == null) return;
        int state = ps != null ? ps.getState() : PlaybackState.STATE_NONE;
        String pkg = mc.getPackageName();
        String key = MEDIA_KEY_PREFIX + pkg;

        if (state != PlaybackState.STATE_PLAYING && state != PlaybackState.STATE_PAUSED && state != PlaybackState.STATE_BUFFERING) {
            if (key.equals(lastActiveKey)) {
                sendRemove(key);
                lastActiveKey = null;
                lastSignature = "";
            }
            return;
        }

        String song = safeStr(meta.getString(MediaMetadata.METADATA_KEY_TITLE));
        String artist = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ARTIST));
        if (artist.isEmpty()) artist = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST));
        String album = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ALBUM));
        long durationMs = Math.max(0L, meta.getLong(MediaMetadata.METADATA_KEY_DURATION));
        long posMs = ps != null ? Math.max(0L, ps.getPosition()) : 0L;
        if (song.isEmpty()) return;

        int pct = (durationMs > 0) ? (int) Math.max(0, Math.min(100, Math.round(posMs * 100.0 / durationMs))) : -1;
        boolean playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING;
        String sig = pkg + "|" + song + "|" + artist + "|" + album + "|" + state + "|" + (pct / 3);
        long now = System.currentTimeMillis();
        if (!force && sig.equals(lastSignature)) return;
        if (!force && key.equals(lastActiveKey) && song.equals(lastSongTitle) && (now - lastSentAt) < MIN_SYNC_INTERVAL_MS) return;
        if (!force && song.equals(lastSongTitle) && (now - lastSentAt) < 400L) return;

        if (lastActiveKey != null && !lastActiveKey.equals(key)) {
            sendRemove(lastActiveKey);
        }
        lastActiveKey = key;
        lastSongTitle = song;
        lastSignature = sig;
        lastSentAt = now;

        String appLabel = resolveMediaAppLabel(pkg);
        String colorHex = resolveMediaColor(pkg);
        String statePrefix = playing ? "♫ " : "⏸ ";
        String shortText = statePrefix + compact(song, 12);
        StringBuilder detail = new StringBuilder();
        if (!artist.isEmpty()) detail.append(artist);
        if (!album.isEmpty() && !album.equals(song)) {
            if (detail.length() > 0) detail.append(" · ");
            detail.append(album);
        }
        if (durationMs > 0) {
            if (detail.length() > 0) detail.append(" · ");
            detail.append(fmtTime(posMs)).append(" / ").append(fmtTime(durationMs));
        }

        String iconB64 = "";
        String logoMode = ChatIslandRuleEngine.getLogoMode(appCtx);
        if (!"monogram".equals(logoMode)) {
            Bitmap art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (art != null) {
                Bitmap scaled = Bitmap.createScaledBitmap(art, 128, 128, true);
                java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, bos);
                iconB64 = android.util.Base64.encodeToString(bos.toByteArray(), android.util.Base64.NO_WRAP);
            }
        }
        if (iconB64.isEmpty()) {
            iconB64 = LogoGenerator.resolveBadgeIconBase64(appCtx, pkg, appLabel, colorHex, logoMode);
        }

        try {
            JSONObject j = new JSONObject();
            j.put("type", "island_post");
            j.put("key", key);
            j.put("pkg", pkg);
            j.put("app", appLabel);
            j.put("source", "media_session");
            j.put("scene", "media");
            j.put("artist", artist);
            j.put("album", album);
            j.put("title", song);
            j.put("text", detail.length() > 0 ? detail.toString() : appLabel);
            j.put("shortText", shortText);
            j.put("progress", pct);
            j.put("progressMax", 100);
            j.put("progressPoints", -1);
            j.put("progressType", pct >= 0 ? "continuous" : "none");
            j.put("colorReach", colorHex);
            j.put("iconB64", iconB64);
            j.put("timerMode", 0);
            j.put("timerWallMs", 0L);
            j.put("phoneNowMs", now);
            j.put("updatable", true);
            j.put("category", Notification.CATEGORY_TRANSPORT);

            SuperIslandListenerService.forwardCount++;
            SuperIslandListenerService.lastForwardedSummary = appLabel + " · " + song;
            FileLogger.i(TAG, "Forwarding media [" + pkg + "] " + song + " by " + artist + " (" + pct + "%)");
            RfcommServerService.sendJson(j);
        } catch (Exception e) {
            FileLogger.w(TAG, "pushController error: " + e.getMessage());
        }
    }

    private static void sendRemove(String key) {
        try {
            JSONObject rm = new JSONObject();
            rm.put("type", "island_remove");
            rm.put("key", key);
            RfcommServerService.sendJson(rm);
        } catch (Exception ignored) {}
    }

    private static String resolveMediaAppLabel(String pkg) {
        if ("com.netease.cloudmusic".equals(pkg)) return "网易云音乐";
        if ("com.tencent.qqmusic".equals(pkg)) return "QQ音乐";
        if ("com.miui.player".equals(pkg)) return "小米音乐";
        if ("com.kugou.android".equals(pkg)) return "酷狗音乐";
        if ("com.spotify.music".equals(pkg)) return "Spotify";
        if ("com.apple.android.music".equals(pkg)) return "Apple Music";
        try {
            return String.valueOf(appCtx.getPackageManager().getApplicationLabel(
                    appCtx.getPackageManager().getApplicationInfo(pkg, 0)));
        } catch (Exception e) {
            return pkg;
        }
    }

    private static String resolveMediaColor(String pkg) {
        if ("com.netease.cloudmusic".equals(pkg)) return "#EC4899";
        if ("com.tencent.qqmusic".equals(pkg)) return "#10B981";
        if ("com.spotify.music".equals(pkg)) return "#1DB954";
        if ("com.apple.android.music".equals(pkg)) return "#FA243C";
        return "#38BDF8";
    }

    private static String fmtTime(long ms) {
        long s = ms / 1000L;
        return String.format(java.util.Locale.US, "%02d:%02d", s / 60L, s % 60L);
    }

    private static String compact(String s, int maxLen) {
        if (s == null) return "";
        String t = s.replace('\n', ' ').trim();
        return t.length() <= maxLen ? t : (t.substring(0, Math.max(1, maxLen - 1)) + "…");
    }

    private static String safeStr(String s) {
        return s == null ? "" : s.trim();
    }
}
