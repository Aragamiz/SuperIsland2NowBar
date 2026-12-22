package io.github.aragamiz.superisland2nowbar.probe;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;
import java.util.Locale;

public final class ProbeLogger {
    private static final int MAX_LINES = 800;
    private static final Deque<String> lines = new ArrayDeque<>();
    private static final SimpleDateFormat FMT = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
    private static Runnable onChange;

    private ProbeLogger() {}

    public static synchronized void setOnChange(Runnable cb) {
        onChange = cb;
    }

    public static synchronized void log(String tag, String msg) {
        String entry = FMT.format(new Date()) + " [" + tag + "] " + msg;
        if (lines.size() >= MAX_LINES) {
            lines.pollFirst();
        }
        lines.addLast(entry);
        Runnable cb = onChange;
        if (cb != null) cb.run();
    }

    public static synchronized void clear() {
        lines.clear();
        Runnable cb = onChange;
        if (cb != null) cb.run();
    }

    public static synchronized String dumpText() {
        StringBuilder sb = new StringBuilder();
        for (String l : lines) {
            sb.append(l).append('\n');
        }
        return sb.toString();
    }

    public static synchronized int lineCount() {
        return lines.size();
    }

    public static String exportToDownloads(Context ctx) throws Exception {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String filename = "si2nb_coloros_probe_" + stamp + ".txt";
        String body = dumpText();
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);

        ContentResolver cr = ctx.getContentResolver();
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Downloads.DISPLAY_NAME, filename);
        cv.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
        cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
        if (uri == null) {
            throw new IllegalStateException("MediaStore insert returned null");
        }
        try (OutputStream os = cr.openOutputStream(uri)) {
            if (os == null) throw new IllegalStateException("openOutputStream returned null");
            os.write(bytes);
            os.flush();
        }
        return "Download/" + filename + " (" + bytes.length + " B)";
    }
}
