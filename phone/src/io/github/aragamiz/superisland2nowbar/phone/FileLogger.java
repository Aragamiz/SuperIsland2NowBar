package io.github.aragamiz.superisland2nowbar.phone;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Event-driven low-power file logger (zero timers, zero wakeups, 256 KB cap).
 * Writes to getExternalFilesDir(null)/si2nb_phone.log for easy ADB pull or one-tap export.
 */
public final class FileLogger {
    private static final long MAX_BYTES = 256 * 1024;
    private static final SimpleDateFormat FMT = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US);
    private static volatile File logFile;

    private FileLogger() {}

    public static void init(Context ctx) {
        if (logFile != null || ctx == null) return;
        File dir = ctx.getExternalFilesDir(null);
        if (dir == null) dir = ctx.getFilesDir();
        logFile = new File(dir, "si2nb_phone.log");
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
                File bak = new File(f.getParentFile(), "si2nb_phone.prev.log");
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

    public static File getLogFile() {
        return logFile;
    }

    public static String exportToDownload(Context ctx) {
        init(ctx);
        File src = logFile;
        if (src == null || !src.exists()) return null;
        try {
            File dl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            File dst = new File(dl, "si2nb_phone.log");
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
