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
    private static final long MIN_PROGRESS_INTERVAL_MS = 12000L;
    private static final int MIN_PROGRESS_PCT_STEP = 8;
    private static final long COALESCE_DELAY_MS = 180L;

    private static volatile boolean started = false;
    private static MediaSessionManager msm;
    private static ComponentName listenerComp;
    private static final Map<String, MediaController.Callback> registeredCallbacks = new ConcurrentHashMap<>();
    private static final Map<String, MediaController> activeControllers = new ConcurrentHashMap<>();
    private static String lastActiveKey = null;
    private static String lastTrackId = "";
    private static String lastSignature = "";
    private static int lastSentState = PlaybackState.STATE_NONE;
    private static int lastSentPct = -1;
    private static long lastPosMs = 0L;
    private static long lastPosWallMs = 0L;
    private static long lastSentAt = 0L;
    private static String lastArtKey = "";
    private static String lastArtHash = "";
    private static Handler mainHandler;
    private static Runnable pendingPushTask;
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

    public static synchronized void clearSessionCache() {
        lastSignature = "";
        lastArtKey = "";
        lastArtHash = "";
        lastSentPct = -1;
        lastSentState = PlaybackState.STATE_NONE;
        if (mainHandler != null && pendingPushTask != null) {
            mainHandler.removeCallbacks(pendingPushTask);
            pendingPushTask = null;
        }
    }

    public static synchronized void stop() {
        started = false;
        try {
            if (msm != null) msm.removeOnActiveSessionsChangedListener(SESSIONS_LISTENER);
        } catch (Throwable ignored) {}
        clearCallbacks();
        clearSessionCache();
        if (lastActiveKey != null) {
            sendRemove(lastActiveKey);
            lastActiveKey = null;
        }
    }

    public static void refreshNow(boolean force) {
        if (!started || msm == null || listenerComp == null) return;
        try {
            List<MediaController> list = msm.getActiveSessions(listenerComp);
            if (force) clearSessionCache();
            onSessionsChanged(list, force);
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
        onSessionsChanged(controllers, false);
    }

    private static synchronized void onSessionsChanged(List<MediaController> controllers, boolean bypassArtCache) {
        clearCallbacks();
        if (appCtx == null || !ChatIslandRuleEngine.isMediaEnabled(appCtx)) {
            if (lastActiveKey != null) {
                sendRemove(lastActiveKey);
                lastActiveKey = null;
                clearSessionCache();
            }
            return;
        }
        if (controllers == null || controllers.isEmpty()) {
            if (lastActiveKey != null) {
                sendRemove(lastActiveKey);
                lastActiveKey = null;
                clearSessionCache();
            }
            return;
        }

        MediaController primary = pickPrimaryController(controllers);
        for (MediaController mc : controllers) {
            String pkg = mc.getPackageName();
            MediaController.Callback cb = new MediaController.Callback() {
                @Override
                public void onPlaybackStateChanged(PlaybackState state) {
                    schedulePush(mc);
                }

                @Override
                public void onMetadataChanged(MediaMetadata metadata) {
                    schedulePush(mc);
                }
            };
            try {
                mc.registerCallback(cb, mainHandler);
                registeredCallbacks.put(pkg, cb);
                activeControllers.put(pkg, mc);
            } catch (Throwable ignored) {}
        }

        if (primary != null) {
            pushController(primary, bypassArtCache, bypassArtCache);
        } else if (lastActiveKey != null) {
            sendRemove(lastActiveKey);
            lastActiveKey = null;
            clearSessionCache();
        }
    }

    private static synchronized void schedulePush(final MediaController mc) {
        if (mc == null || mainHandler == null) return;
        if (pendingPushTask != null) {
            mainHandler.removeCallbacks(pendingPushTask);
        }
        pendingPushTask = () -> {
            pendingPushTask = null;
            pushController(mc, false, false);
        };
        mainHandler.postDelayed(pendingPushTask, COALESCE_DELAY_MS);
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

    private static void pushController(MediaController mc, boolean force, boolean forceArtUpload) {
        if (appCtx == null || !ChatIslandRuleEngine.isMediaEnabled(appCtx)) return;
        MediaMetadata meta = mc.getMetadata();
        PlaybackState ps = mc.getPlaybackState();
        if (meta == null) return;
        int state = ps != null ? ps.getState() : PlaybackState.STATE_NONE;
        String pkg = mc.getPackageName();
        String key = MEDIA_KEY_PREFIX + pkg;

        if (state != PlaybackState.STATE_PLAYING && state != PlaybackState.STATE_PAUSED && state != PlaybackState.STATE_BUFFERING) {
            if (key.equals(lastActiveKey)) {
                if (!RfcommServerService.shouldSuppressForSleep("media", Notification.CATEGORY_TRANSPORT)) {
                    sendRemove(key);
                }
                lastActiveKey = null;
                clearSessionCache();
            }
            return;
        }

        if (RfcommServerService.shouldSuppressForSleep("media", Notification.CATEGORY_TRANSPORT)) {
            lastSignature = "";
            lastArtKey = "";
            return;
        }

        String song = normalizeMediaText(safeStr(meta.getString(MediaMetadata.METADATA_KEY_TITLE)));
        String artist = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ARTIST));
        if (artist.isEmpty()) artist = safeStr(meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST));
        artist = normalizeMediaText(artist);
        String album = normalizeMediaText(safeStr(meta.getString(MediaMetadata.METADATA_KEY_ALBUM)));
        long durationMs = Math.max(0L, meta.getLong(MediaMetadata.METADATA_KEY_DURATION));
        long posMs = ps != null ? Math.max(0L, ps.getPosition()) : 0L;
        if (song.isEmpty()) return;

        int pct = (durationMs > 0) ? (int) Math.max(0, Math.min(100, Math.round(posMs * 100.0 / durationMs))) : -1;
        boolean playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING;
        String trackId = pkg + "|" + song + "|" + artist + "|" + album;
        boolean trackChanged = !trackId.equals(lastTrackId);
        int pctBucket = (pct < 0) ? -1 : (pct / MIN_PROGRESS_PCT_STEP);
        String sig = trackId + "|" + state + "|" + pctBucket;
        long now = System.currentTimeMillis();

        if (!force && !trackChanged) {
            if (sig.equals(lastSignature)) return;
            boolean stateChanged = state != lastSentState;
            boolean seekJump = false;
            if (!stateChanged && playing && lastPosWallMs > 0L) {
                long expectedPos = lastPosMs + Math.max(0L, now - lastPosWallMs);
                seekJump = Math.abs(posMs - expectedPos) > 5000L;
            }
            if (!stateChanged && !seekJump) {
                if ((now - lastSentAt) < MIN_PROGRESS_INTERVAL_MS) return;
                if (pct >= 0 && lastSentPct >= 0 && Math.abs(pct - lastSentPct) < MIN_PROGRESS_PCT_STEP) return;
            } else if ((now - lastSentAt) < 400L) {
                return;
            }
        } else if (!force && (now - lastSentAt) < 400L && key.equals(lastActiveKey)) {
            return;
        }

        if (lastActiveKey != null && !lastActiveKey.equals(key)) {
            sendRemove(lastActiveKey);
            lastArtKey = "";
            lastArtHash = "";
        }
        lastActiveKey = key;
        lastTrackId = trackId;
        lastSignature = sig;
        lastSentState = state;
        lastSentPct = pct;
        lastPosMs = posMs;
        lastPosWallMs = now;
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
        String artHash = "";
        boolean iconReuse = false;
        String logoMode = ChatIslandRuleEngine.getLogoMode(appCtx);
        if (!"monogram".equals(logoMode)) {
            Bitmap art = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = meta.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if (art != null) {
                artHash = computeBitmapFingerprint(art);
                if (!forceArtUpload && !artHash.isEmpty()
                        && key.equals(lastArtKey) && artHash.equals(lastArtHash)) {
                    iconReuse = true;
                } else {
                    Bitmap scaled = Bitmap.createScaledBitmap(art, 128, 128, true);
                    java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, bos);
                    iconB64 = android.util.Base64.encodeToString(bos.toByteArray(), android.util.Base64.NO_WRAP);
                    lastArtKey = key;
                    lastArtHash = artHash;
                }
            } else {
                lastArtKey = "";
                lastArtHash = "";
            }
        }
        if (iconB64.isEmpty() && !iconReuse) {
            iconB64 = LogoGenerator.resolveBadgeIconBase64(appCtx, pkg, appLabel, colorHex, logoMode);
            lastArtKey = "";
            lastArtHash = "";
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
            if (iconReuse) {
                j.put("iconReuse", true);
                j.put("iconHash", artHash);
            } else {
                j.put("iconB64", iconB64);
                if (!artHash.isEmpty()) j.put("iconHash", artHash);
            }
            j.put("timerMode", 0);
            j.put("timerWallMs", 0L);
            j.put("phoneNowMs", now);
            j.put("updatable", true);
            j.put("category", Notification.CATEGORY_TRANSPORT);

            SuperIslandListenerService.forwardCount++;
            SuperIslandListenerService.lastForwardedSummary = appLabel + " · " + song;
            FileLogger.i(TAG, "Forwarding media [" + pkg + "] " + song + " by " + artist
                    + " (" + pct + "%" + (iconReuse ? ", coverReused" : "") + ")");
            RfcommServerService.sendJson(j);
        } catch (Exception e) {
            FileLogger.w(TAG, "pushController error: " + e.getMessage());
        }
    }

    private static String normalizeMediaText(String s) {
        if (s == null || s.isEmpty()) return "";
        String out = s.replace("·后台听视频省流量", "")
                .replace("·后台听", "")
                .replace(" - 后台听视频省流量", "")
                .trim();
        return out;
    }

    private static String computeBitmapFingerprint(Bitmap bmp) {
        if (bmp == null) return "";
        try {
            int w = bmp.getWidth();
            int h = bmp.getHeight();
            long hash = (w * 31L + h) * 131L;
            int stepX = Math.max(1, w / 8);
            int stepY = Math.max(1, h / 8);
            for (int y = 0; y < h; y += stepY) {
                for (int x = 0; x < w; x += stepX) {
                    hash = hash * 31L + bmp.getPixel(x, y);
                }
            }
            return Long.toHexString(hash);
        } catch (Throwable t) {
            return "";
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
