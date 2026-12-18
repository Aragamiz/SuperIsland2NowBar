package io.github.aragamiz.superisland2nowbar.watch;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public final class GitHubUpdater {
    public static final String REPO_URL = "https://github.com/Aragamiz/SuperIsland2NowBar";
    private static final String API_LATEST = "https://api.github.com/repos/Aragamiz/SuperIsland2NowBar/releases/latest";
    private static final String API_TAGS = "https://api.github.com/repos/Aragamiz/SuperIsland2NowBar/tags?per_page=1";

    public static final class CheckResult {
        public final boolean ok;
        public final boolean hasUpdate;
        public final String currentVersion;
        public final String latestVersion;
        public final String notes;
        public final String error;

        CheckResult(boolean ok, boolean hasUpdate, String cur, String latest, String notes, String err) {
            this.ok = ok;
            this.hasUpdate = hasUpdate;
            this.currentVersion = cur;
            this.latestVersion = latest;
            this.notes = notes;
            this.error = err;
        }
    }

    public interface Callback {
        void onComplete(CheckResult result);
    }

    private GitHubUpdater() {}

    public static String getCurrentVersion(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            if (pi.versionName != null && !pi.versionName.isEmpty()) return pi.versionName;
        } catch (Exception ignored) {}
        return "0.9.0";
    }

    public static String getDisplayVersion(Context ctx) {
        String c = BuildMeta.GIT_COMMIT;
        return (c != null && !c.isEmpty()) ? (getCurrentVersion(ctx) + "+" + c) : getCurrentVersion(ctx);
    }

    public static void checkAsync(Context ctx, Callback cb) {
        final Context appCtx = ctx.getApplicationContext();
        final String cur = getCurrentVersion(appCtx);
        final Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            CheckResult res = checkBlocking(appCtx, cur);
            main.post(() -> cb.onComplete(res));
        }, "si2nb-watch-updater").start();
    }

    private static CheckResult checkBlocking(Context ctx, String currentVer) {
        try {
            String raw = httpGet(API_LATEST);
            if (raw != null) {
                JSONObject j = new JSONObject(raw);
                String tag = cleanVer(j.optString("tag_name", ""));
                String body = j.optString("body", "");
                if (!tag.isEmpty()) {
                    return new CheckResult(true, isNewer(tag, currentVer), currentVer, tag, body, null);
                }
            }
            String tagsRaw = httpGet(API_TAGS);
            if (tagsRaw != null) {
                JSONArray arr = new JSONArray(tagsRaw);
                if (arr.length() > 0) {
                    String tag = cleanVer(arr.getJSONObject(0).optString("name", ""));
                    return new CheckResult(true, isNewer(tag, currentVer), currentVer, tag, "", null);
                }
                return new CheckResult(true, false, currentVer, currentVer, "", null);
            }
            return new CheckResult(false, false, currentVer, currentVer, "", ctx.getString(R.string.err_watch_offline_update));
        } catch (Exception e) {
            return new CheckResult(false, false, currentVer, currentVer, "", e.getMessage());
        }
    }

    private static String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "SuperIsland2NowBar-Watch/0.9.0");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) return null;
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String cleanVer(String v) {
        if (v == null) return "";
        String s = v.trim();
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1);
        int dash = s.indexOf('-');
        return dash > 0 ? s.substring(0, dash) : s;
    }

    public static boolean isNewer(String remote, String local) {
        String[] r = cleanVer(remote).split("\\.");
        String[] l = cleanVer(local).split("\\.");
        int n = Math.max(r.length, l.length);
        for (int i = 0; i < n; i++) {
            int rv = parseIntSafe(i < r.length ? r[i] : "0");
            int lv = parseIntSafe(i < l.length ? l[i] : "0");
            if (rv != lv) return rv > lv;
        }
        return false;
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }
}
