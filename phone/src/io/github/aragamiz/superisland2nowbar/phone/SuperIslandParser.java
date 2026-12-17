package io.github.aragamiz.superisland2nowbar.phone;

import android.app.Notification;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Parses HyperOS Super Island (miui.focus.param / miui.focus.*) and Android 16/17 native
 * Promoted Ongoing / Live Update notifications into a normalized Watch Now Bar JSON payload.
 */
public final class SuperIslandParser {
    private static final String TAG = "SI2NB_Parser";
    private static final int FLAG_PROMOTED_ONGOING = 0x00010000;

    private SuperIslandParser() {}

    public static boolean isSuperIslandOrLive(StatusBarNotification sbn) {
        if (sbn == null || sbn.getNotification() == null) return false;
        Notification n = sbn.getNotification();
        Bundle ex = n.extras;
        if (ex == null) return false;
        if (ex.containsKey("miui.focus.param")) return true;
        if (ex.containsKey("miui.focus.ticker") || ex.containsKey("miui.focus.content")) return true;
        if ((n.flags & FLAG_PROMOTED_ONGOING) != 0) return true;
        CharSequence shortCrit = ex.getCharSequence("android.shortCriticalText");
        if (shortCrit != null && shortCrit.length() > 0) return true;
        String tmpl = ex.getString(Notification.EXTRA_TEMPLATE);
        if (tmpl != null && tmpl.contains("ProgressStyle")) return true;
        return false;
    }

    public static JSONObject parse(StatusBarNotification sbn, String appLabel) {
        if (!isSuperIslandOrLive(sbn)) return null;
        Notification n = sbn.getNotification();
        Bundle ex = n.extras;

        String pkg = sbn.getPackageName();
        String key = sbn.getKey();

        String title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
        String text = str(ex.getCharSequence(Notification.EXTRA_TEXT));
        String subText = str(ex.getCharSequence(Notification.EXTRA_SUB_TEXT));
        String shortText = str(ex.getCharSequence("android.shortCriticalText"));
        String scene = "";
        int progress = ex.getInt(Notification.EXTRA_PROGRESS, -1);
        int progressMax = ex.getInt(Notification.EXTRA_PROGRESS_MAX, 100);
        boolean progressIndet = ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false);
        int progressPoints = -1;
        String progressType = (progress >= 0 && progressMax > 0) ? (progressIndet ? "indeterminate" : "continuous") : "none";
        String colorReach = "";
        int timerMode = 0; // 1 = stopwatch (up), -1 = countdown (down), 0 = none
        long timerWallMs = 0L;
        boolean updatable = true;
        int islandTimeoutSec = 0;
        String sourceType = "android_live";

        // Android 16/17 Notification.ProgressStyle extras (if present)
        String tmpl = ex.getString(Notification.EXTRA_TEMPLATE);
        if (tmpl != null && tmpl.contains("ProgressStyle")) {
            int pVal = ex.getInt("android.progress", progress);
            int pMax = ex.getInt("android.progressMax", progressMax > 0 ? progressMax : 100);
            boolean pInd = ex.getBoolean("android.progressIndeterminate", progressIndet);
            if (pVal >= 0 && pMax > 0) {
                progress = pVal;
                progressMax = pMax;
                progressType = pInd ? "indeterminate" : "continuous";
            }
            java.util.ArrayList<?> pts = ex.getParcelableArrayList("android.progressPoints");
            if (pts != null && pts.size() >= 2) {
                progressPoints = pts.size();
                progressType = "multi_node";
            }
        }

        // Standard Android chronometer fallback
        if (ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) && n.when > 0) {
            boolean countDown = ex.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false);
            timerMode = countDown ? -1 : 1;
            timerWallMs = n.when;
        }

        // HyperOS Focus Notification (miui.focus.param)
        String focusJson = ex.getString("miui.focus.param");
        if (focusJson != null && !focusJson.isEmpty()) {
            sourceType = "hyperos_focus";
            try {
                JSONObject root = new JSONObject(focusJson);
                scene = nonEmpty(root.optString("scene", ""), scene);
                String ticker = root.optString("ticker", "");
                String rootTitle = root.optString("title", "");
                String rootContent = root.optString("content", "");

                if (shortText.isEmpty()) shortText = nonEmpty(ticker, rootTitle);
                if (title.isEmpty()) title = nonEmpty(rootTitle, ticker);
                if (text.isEmpty()) text = rootContent;

                // Top-level lifecycle & timer (protocol v1)
                updatable = root.optBoolean("updatable", true);
                islandTimeoutSec = root.optInt("timeout", 0);
                int[] timerOut = new int[]{timerMode};
                long[] wallOut = new long[]{timerWallMs};
                applyTimer(timerOut, wallOut, root, false);

                // param_v2 (HyperOS 2/3/4 rich structure)
                JSONObject v2 = root.optJSONObject("param_v2");
                if (v2 != null) {
                    if (v2.has("updatable")) updatable = v2.optBoolean("updatable", updatable);
                    if (v2.optInt("timeout", 0) > 0) islandTimeoutSec = v2.optInt("timeout", 0);
                    applyTimer(timerOut, wallOut, v2, true);
                    scene = nonEmpty(v2.optString("business", ""), scene);
                    String aodTitle = v2.optString("aodTitle", "");
                    String v2Ticker = v2.optString("ticker", "");

                    // 1. param_island (highest priority for capsule short text & timer)
                    JSONObject island = v2.optJSONObject("param_island");
                    if (island != null) {
                        int iTimeout = island.optInt("islandTimeout", 0);
                        if (iTimeout > 0) islandTimeoutSec = iTimeout;
                        JSONObject big = island.optJSONObject("bigIslandArea");
                        if (big != null) {
                            String leftTxt = extractTextInfo(big.optJSONObject("imageTextInfoLeft"));
                            String rightTxt = extractTextInfo(big.optJSONObject("imageTextInfoRight"));
                            String directTxt = extractDirectTextInfo(big.optJSONObject("textInfo"));
                            JSONObject digit = big.optJSONObject("sameWidthDigitInfo");
                            if (digit == null) digit = big.optJSONObject("fixedWidthDigitInfo");
                            String digitTxt = "";
                            if (digit != null) {
                                digitTxt = nonEmpty(digit.optString("digit", ""), digit.optString("content", ""));
                                applyTimer(timerOut, wallOut, digit.optJSONObject("timerInfo"), false);
                            }
                            JSONObject progText = big.optJSONObject("progressTextInfo");
                            if (progText != null) {
                                JSONObject pi = progText.optJSONObject("progressInfo");
                                if (pi != null && pi.has("progress")) {
                                    progress = pi.optInt("progress", progress);
                                    progressMax = 100;
                                    progressType = "continuous";
                                    colorReach = nonEmpty(pi.optString("colorReach", ""), colorReach);
                                }
                                String pt = extractDirectTextInfo(progText.optJSONObject("textInfo"));
                                if (!pt.isEmpty()) directTxt = nonEmpty(directTxt, pt);
                            }

                            String combined = joinNonEmpty(" ", leftTxt, rightTxt, directTxt, digitTxt);
                            if (!combined.isEmpty()) {
                                shortText = combined;
                            }
                        }
                    }

                    // 2. baseInfo / highlightInfo / chatInfo / animTextInfo (detail card text & timer)
                    JSONObject base = v2.optJSONObject("baseInfo");
                    if (base != null) {
                        String bt = nonEmpty(base.optString("title", ""), base.optString("extraTitle", ""));
                        String bc = nonEmpty(base.optString("content", ""), base.optString("subContent", ""));
                        if (!bt.isEmpty()) title = bt;
                        if (!bc.isEmpty()) text = bc;
                    }
                    JSONObject hi = v2.optJSONObject("highlightInfo");
                    if (hi != null) {
                        String ht = hi.optString("title", "");
                        String hc = nonEmpty(hi.optString("content", ""), hi.optString("subContent", ""));
                        colorReach = nonEmpty(hi.optString("colorSubContent", ""), colorReach);
                        if (title.isEmpty() && !ht.isEmpty()) title = ht;
                        if (text.isEmpty() && !hc.isEmpty()) text = hc;
                        applyTimer(timerOut, wallOut, hi.optJSONObject("timerInfo"), true);
                    }
                    JSONObject chat = v2.optJSONObject("chatInfo");
                    if (chat != null) {
                        title = nonEmpty(chat.optString("title", ""), title);
                        text = nonEmpty(chat.optString("content", ""), text);
                    }
                    JSONObject anim = v2.optJSONObject("animTextInfo");
                    if (anim != null) {
                        if (title.isEmpty()) title = anim.optString("title", "");
                        if (text.isEmpty()) text = anim.optString("content", "");
                        applyTimer(timerOut, wallOut, anim.optJSONObject("timerInfo"), true);
                    }

                    // 3. progressInfo / multiProgressInfo (HyperOS 0..100 progress + discrete nodes)
                    JSONObject pi = v2.optJSONObject("progressInfo");
                    if (pi != null && pi.has("progress")) {
                        progress = pi.optInt("progress", progress);
                        progressMax = 100;
                        progressType = "continuous";
                        colorReach = nonEmpty(pi.optString("colorReach", ""), colorReach);
                    }
                    JSONObject mpi = v2.optJSONObject("multiProgressInfo");
                    if (mpi != null) {
                        if (mpi.has("progress")) {
                            progress = mpi.optInt("progress", progress);
                            progressMax = 100;
                        }
                        if (mpi.has("points")) {
                            progressPoints = mpi.optInt("points", -1);
                        }
                        progressType = (progressPoints >= 2) ? "multi_node" : "continuous";
                        colorReach = nonEmpty(mpi.optString("color", ""), colorReach);
                        if (title.isEmpty()) title = mpi.optString("title", "");
                        if (text.isEmpty()) text = mpi.optString("content", "");
                    }

                    // Fallbacks for shortText & title
                    if (shortText.isEmpty()) {
                        shortText = nonEmpty(v2Ticker, nonEmpty(aodTitle, nonEmpty(title, text)));
                    }
                    if (title.isEmpty()) {
                        title = nonEmpty(aodTitle, nonEmpty(appLabel, pkg));
                    }
                }
                timerMode = timerOut[0];
                timerWallMs = wallOut[0];
                if (!updatable && timerMode == 1 && ("templateRevertProgressScene".equals(scene) || root.optInt("timerType", 0) == 2)) {
                    timerMode = 0;
                    timerWallMs = 0L;
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed to parse miui.focus.param for " + pkg + ": " + e.getMessage());
            }
        } else {
            // Legacy miui.focus.ticker / content extras
            String mTicker = str(ex.getCharSequence("miui.focus.ticker"));
            String mContent = str(ex.getCharSequence("miui.focus.content"));
            if (!mTicker.isEmpty()) {
                sourceType = "hyperos_focus_legacy";
                if (shortText.isEmpty()) shortText = mTicker;
                if (title.isEmpty()) title = mTicker;
            }
            if (!mContent.isEmpty() && text.isEmpty()) {
                text = mContent;
            }
        }

        if (title.isEmpty()) title = nonEmpty(appLabel, pkg);
        if (shortText.isEmpty()) shortText = nonEmpty(title, text);
        if (text.isEmpty()) text = nonEmpty(subText, shortText);

        // Trim shortText for watch capsule readability (unless timer is appended on watch)
        if (shortText.length() > 24) {
            shortText = shortText.substring(0, 23) + "…";
        }

        try {
            JSONObject out = new JSONObject();
            out.put("type", "island_post");
            out.put("key", key);
            out.put("pkg", pkg);
            out.put("app", nonEmpty(appLabel, pkg));
            out.put("source", sourceType);
            out.put("scene", scene);
            out.put("title", title);
            out.put("text", text);
            out.put("shortText", shortText);
            out.put("progress", progress);
            out.put("progressMax", progressMax);
            out.put("progressPoints", progressPoints);
            out.put("progressType", progressType);
            out.put("colorReach", colorReach);
            out.put("timerMode", timerMode);
            out.put("timerWallMs", timerWallMs);
            out.put("phoneNowMs", System.currentTimeMillis());
            out.put("updatable", updatable);
            out.put("islandTimeoutSec", islandTimeoutSec);
            out.put("category", mapCategory(scene, n.category));
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    private static String mapCategory(String scene, String origCat) {
        String s = scene == null ? "" : scene.toLowerCase();
        if (s.contains("stopwatch") || s.contains("timer")) return Notification.CATEGORY_STOPWATCH;
        if (s.contains("nav") || s.contains("taxi") || s.contains("flight") || s.contains("train")) {
            return Notification.CATEGORY_TRANSPORT;
        }
        if (origCat != null && !origCat.isEmpty()) return origCat;
        return Notification.CATEGORY_EVENT;
    }

    /**
     * Parses HyperOS timer fields. Only timerType == 1 (count up) and -1 (count down) represent
     * active running timers; timerType == 2 (e.g. soundrecorder "录音已完成") is a stopped state.
     */
    private static void applyTimer(int[] modeOut, long[] wallOut, JSONObject obj, boolean onlyIfUnset) {
        if (obj == null) return;
        if (onlyIfUnset && wallOut[0] > 0) return;
        int tType = obj.optInt("timerType", 0);
        long tWhen = obj.optLong("timerWhen", 0L);
        if ((tType == 1 || tType == -1) && tWhen > 0) {
            modeOut[0] = tType;
            wallOut[0] = tWhen;
        }
    }

    private static String extractTextInfo(JSONObject imageTextInfo) {
        if (imageTextInfo == null) return "";
        return extractDirectTextInfo(imageTextInfo.optJSONObject("textInfo"));
    }

    private static String extractDirectTextInfo(JSONObject textInfo) {
        if (textInfo == null) return "";
        String t = textInfo.optString("title", "");
        String c = textInfo.optString("content", "");
        return joinNonEmpty(" ", t, c);
    }

    private static String joinNonEmpty(String sep, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p != null && !p.trim().isEmpty()) {
                if (sb.length() > 0) sb.append(sep);
                sb.append(p.trim());
            }
        }
        return sb.toString();
    }

    private static String nonEmpty(String a, String b) {
        return (a != null && !a.trim().isEmpty()) ? a.trim() : (b == null ? "" : b.trim());
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
