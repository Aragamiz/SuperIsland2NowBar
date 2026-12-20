package io.github.aragamiz.superisland2nowbar.phone;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Base64;

import java.io.ByteArrayOutputStream;

public final class LogoGenerator {
    private LogoGenerator() {}

    /**
     * Tries to load the real installed app icon from candidatePackages on 17u first;
     * if none is installed, renders a crisp 64x64 vector-style icon for the preset.
     */
    public static Bitmap resolvePresetLogo(Context ctx, String preset, int bgColor, int fgColor, String... candidatePackages) {
        if (candidatePackages != null) {
            for (String pkg : candidatePackages) {
                Bitmap real = loadAppIconBitmap(ctx, pkg, 64);
                if (real != null) return real;
            }
        }
        return drawVectorLogo(preset, bgColor, fgColor);
    }

    public static Bitmap loadAppIconBitmap(Context ctx, String pkg, int size) {
        try {
            PackageManager pm = ctx.getPackageManager();
            Drawable d = pm.getApplicationIcon(pkg);
            return drawableToBitmap(d, size);
        } catch (Exception e) {
            return null;
        }
    }

    /** Draws a clean 64x64 Super Island style icon (scooter/box, nav arrow, car, cup, clock, download). */
    public static Bitmap drawVectorLogo(String preset, int bgColor, int fgColor) {
        int s = 64;
        Bitmap bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(bgColor);
        c.drawRoundRect(new RectF(2, 2, s - 2, s - 2), 18, 18, bg);

        Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
        fg.setColor(fgColor);
        fg.setStyle(Paint.Style.FILL);
        fg.setStrokeWidth(4.5f);
        fg.setStrokeCap(Paint.Cap.ROUND);
        fg.setStrokeJoin(Paint.Join.ROUND);

        switch (preset) {
            case "multi_node": {
                // Delivery box / rider silhouette
                c.drawRoundRect(new RectF(16, 20, 48, 44), 6, 6, fg);
                Paint stripe = new Paint(Paint.ANTI_ALIAS_FLAG);
                stripe.setColor(bgColor);
                stripe.setStrokeWidth(3.5f);
                c.drawLine(16, 29, 48, 29, stripe);
                c.drawCircle(23, 49, 4.5f, fg);
                c.drawCircle(41, 49, 4.5f, fg);
                break;
            }
            case "navigation": {
                // Navigation turn arrow
                Path p = new Path();
                p.moveTo(32, 13);
                p.lineTo(48, 47);
                p.lineTo(32, 39);
                p.lineTo(16, 47);
                p.close();
                c.drawPath(p, fg);
                break;
            }
            case "indeterminate": {
                // Taxi / ride-hailing car front
                c.drawRoundRect(new RectF(14, 28, 50, 44), 6, 6, fg);
                Path roof = new Path();
                roof.moveTo(20, 28);
                roof.lineTo(25, 18);
                roof.lineTo(39, 18);
                roof.lineTo(44, 28);
                roof.close();
                c.drawPath(roof, fg);
                c.drawCircle(21, 47, 4.5f, fg);
                c.drawCircle(43, 47, 4.5f, fg);
                break;
            }
            case "text": {
                // Tea / coffee cup
                Path cup = new Path();
                cup.moveTo(20, 24);
                cup.lineTo(44, 24);
                cup.lineTo(40, 48);
                cup.lineTo(24, 48);
                cup.close();
                c.drawPath(cup, fg);
                fg.setStyle(Paint.Style.STROKE);
                c.drawLine(32, 14, 36, 24, fg);
                break;
            }
            case "continuous": {
                // Download arrow + tray
                fg.setStyle(Paint.Style.STROKE);
                c.drawLine(32, 15, 32, 38, fg);
                c.drawLine(22, 30, 32, 40, fg);
                c.drawLine(42, 30, 32, 40, fg);
                c.drawLine(18, 47, 46, 47, fg);
                break;
            }
            default: {
                // Stopwatch / timer dial
                fg.setStyle(Paint.Style.STROKE);
                c.drawCircle(32, 35, 16, fg);
                c.drawLine(27, 14, 37, 14, fg);
                c.drawLine(32, 35, 32, 25, fg);
                c.drawLine(32, 35, 40, 38, fg);
                break;
            }
        }
        return clipToCircleBitmap(bmp);
    }

    /** Extracts a 96x96 PNG Base64 icon for any installed app package. */
    public static String appIconToBase64(Context ctx, String pkg) {
        Bitmap bmp = loadAppIconBitmap(ctx, pkg, 96);
        return bitmapToBase64(bmp);
    }

    /**
     * Resolves icon Base64 according to user logo mode:
     * - "monogram": solid brand accent circle + high-contrast first character
     * - "extracted" (default): extracted local app icon with monogram fallback
     */
    public static String resolveBadgeIconBase64(Context ctx, String pkg, String appLabel, String colorHex, String logoMode) {
        int bgColor = parseColorOrDefault(colorHex, 0xFF3482FF);
        int fgColor = isLightColor(bgColor) ? 0xFF1F2937 : Color.WHITE;
        if ("monogram".equals(logoMode)) {
            return bitmapToBase64(drawMonogramLogo(appLabel, bgColor, fgColor, 96));
        }
        Bitmap real = loadAppIconBitmap(ctx, pkg, 96);
        if (real != null) return bitmapToBase64(real);
        return bitmapToBase64(drawMonogramLogo(appLabel, bgColor, fgColor, 96));
    }

    /** Draws a crisp brand-accent circle + first glyph monogram bitmap. */
    public static Bitmap drawMonogramLogo(String appLabel, int bgColor, int fgColor, int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(bgColor);
        c.drawCircle(size / 2f, size / 2f, size / 2f - 1f, bg);

        String glyph = "?";
        if (appLabel != null && !appLabel.trim().isEmpty()) {
            glyph = appLabel.trim().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        }
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(fgColor);
        tp.setFakeBoldText(true);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTextSize(size * 0.54f);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float baseline = size / 2f - (fm.ascent + fm.descent) / 2f;
        c.drawText(glyph, size / 2f, baseline, tp);
        return bmp;
    }

    private static int parseColorOrDefault(String hex, int fallback) {
        if (hex == null || hex.isEmpty()) return fallback;
        try {
            return Color.parseColor(hex);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static boolean isLightColor(int color) {
        double lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
        return lum > 0.72;
    }

    public static String bitmapToBase64(Bitmap bmp) {
        if (bmp == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 90, bos);
        return Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
    }

    private static Bitmap drawableToBitmap(Drawable d, int size) {
        if (d instanceof BitmapDrawable) {
            Bitmap b = ((BitmapDrawable) d).getBitmap();
            if (b != null) return clipToCircleBitmap(Bitmap.createScaledBitmap(b, size, size, true));
        }
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        if (android.os.Build.VERSION.SDK_INT >= 26
                && d instanceof android.graphics.drawable.AdaptiveIconDrawable) {
            // Trim outer 18/108 adaptive icon bleed so the safe-zone glyph fills the circle crisply.
            int bleed = Math.round(size * 0.16f);
            d.setBounds(-bleed, -bleed, size + bleed, size + bleed);
        } else {
            d.setBounds(0, 0, size, size);
        }
        d.draw(c);
        return clipToCircleBitmap(bmp);
    }

    private static Bitmap clipToCircleBitmap(Bitmap src) {
        if (src == null) return null;
        int sz = Math.min(src.getWidth(), src.getHeight());
        Bitmap scaled = (src.getWidth() == sz && src.getHeight() == sz)
                ? src : Bitmap.createScaledBitmap(src, sz, sz, true);
        Bitmap out = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        c.drawCircle(sz / 2f, sz / 2f, sz / 2f - 0.5f, p);
        p.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_IN));
        c.drawBitmap(scaled, 0, 0, p);
        return out;
    }
}
