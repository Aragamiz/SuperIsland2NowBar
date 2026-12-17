package io.github.aragamiz.superisland2nowbar.watch;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.text.SimpleDateFormat;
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
}
