package io.github.aragamiz.superisland2nowbar.watch;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/**
 * Event-driven low-power file logger for Watch (zero timers, zero wakeups, 128 KB cap).
 * Pull via: adb pull /sdcard/Android/data/io.github.aragamiz.superisland2nowbar.watch/files/si2nb_watch.log
 */
public final class FileLogger {
    private static final long MAX_BYTES = 128 * 1024;
    private static final SimpleDateFormat FMT = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);
    private static volatile File logFile;

    private FileLogger() {}

    public static void init(Context ctx) {
        if (logFile != null || ctx == null) return;
        File dir = ctx.getExternalFilesDir(null);
        if (dir == null) dir = ctx.getFilesDir();
        logFile = new File(dir, "si2nb_watch.log");
    }

    public static synchronized void i(String tag, String msg) {
        Log.i(tag, msg);
        append("I", tag, msg);
    }

    public static synchronized void w(String tag, String msg) {
        Log.w(tag, msg);
        append("W", tag, msg);
    }

    private static void append(String level, String tag, String msg) {
        File f = logFile;
        if (f == null) return;
        try {
            if (f.exists() && f.length() > MAX_BYTES) {
                File bak = new File(f.getParentFile(), "si2nb_watch.prev.log");
                if (bak.exists()) bak.delete();
                f.renameTo(bak);
            }
            try (FileWriter fw = new FileWriter(f, true)) {
                fw.write(FMT.format(new Date()));
                fw.write(' ');
                fw.write(level);
                fw.write('/');
                fw.write(tag);
                fw.write(": ");
                fw.write(msg);
                fw.write('\n');
            }
        } catch (Exception ignored) {}
    }

    public static synchronized String readRecentLines(Context ctx, int maxLines) {
        init(ctx);
        File f = logFile;
        if (f == null || !f.exists()) return ctx.getString(R.string.log_empty);
        ArrayDeque<String> lines = new ArrayDeque<>();
        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = br.readLine()) != null) {
                lines.addLast(line);
                if (lines.size() > maxLines) lines.removeFirst();
            }
        } catch (Exception e) {
            return ctx.getString(R.string.log_read_err, e.getMessage());
        }
        if (lines.isEmpty()) return ctx.getString(R.string.log_blank);
        StringBuilder sb = new StringBuilder();
        for (String l : lines) sb.append(l).append('\n');
        return sb.toString();
    }

    public static synchronized String exportToDownload(Context ctx) {
        init(ctx);
        File src = logFile;
        if (src == null || !src.exists()) return null;
        try {
            File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            if (!dl.exists()) dl.mkdirs();
            File dst = new File(dl, "si2nb_watch.log");
            try (FileInputStream in = new FileInputStream(src);
                 FileOutputStream out = new FileOutputStream(dst)) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            return dst.getAbsolutePath();
        } catch (Exception e) {
            return src.getAbsolutePath();
        }
    }
}
