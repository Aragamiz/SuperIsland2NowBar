package io.github.aragamiz.superisland2nowbar.watch;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

/**
 * One UI 8 Watch Detail Activity (v0.9.0):
 * Coexists Circular Radial Ring UI & Classic Card UI, with dynamic ambient glow,
 * clean typography hierarchy, and accent-color + expanding ripple status dots.
 */
public class IslandDetailActivity extends Activity {
    private String currentKey;
    private ValueAnimator rippleAnimator;
    private float rippleFraction = 0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFormat(PixelFormat.RGBA_8888);
        render(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        render(intent);
    }

    @Override
    protected void onDestroy() {
        stopRipple();
        super.onDestroy();
    }

    private void stopRipple() {
        if (rippleAnimator != null) {
            rippleAnimator.cancel();
            rippleAnimator = null;
        }
    }

    private void render(Intent intent) {
        stopRipple();
        if (intent == null) {
            finish();
            return;
        }
        currentKey = intent.getStringExtra("key");
        String title = intent.getStringExtra("title");
        String text = intent.getStringExtra("text");
        String shortText = intent.getStringExtra("shortText");
        String appName = intent.getStringExtra("app");
        int pct = intent.getIntExtra("pct", -1);
        int points = intent.getIntExtra("progressPoints", -1);
        String progressType = intent.getStringExtra("progressType");
        int accent = intent.getIntExtra("accentColor", 0xFF3482FF);
        String scene = intent.getStringExtra("scene");
        String iconB64 = intent.getStringExtra("iconB64");

        Bitmap iconBmp = null;
        if (iconB64 != null && !iconB64.isEmpty()) {
            try {
                byte[] raw = Base64.decode(iconB64, Base64.DEFAULT);
                iconBmp = BitmapFactory.decodeByteArray(raw, 0, raw.length);
            } catch (Exception ignored) {}
        }
        boolean isMedia = "media".equals(scene);

        boolean circularMode = !WatchSettings.STYLE_CARD.equals(WatchSettings.getDetailStyle(this));
        boolean hasProgress = pct >= 0 && !"none".equals(progressType);
        boolean isMultiNode = "multi_node".equals(progressType) && points >= 2;

        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);

        // Background ambient glow (TPDF-dithered) + blurred album cover backdrop + 264° radial ring
        RadialOverlayView backdrop = new RadialOverlayView(this, accent, pct, points, hasProgress, isMultiNode, circularMode, isMedia ? iconBmp : null);
        screen.addView(backdrop, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setVerticalScrollBarEnabled(false);
        scroller.setOverScrollMode(View.OVER_SCROLL_NEVER);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int padH = dp(circularMode ? 32 : 20);
        content.setPadding(padH, dp(circularMode ? 22 : 14), padH, dp(14));

        // 1. Top clock + compact App pill badge (high priority anchor)
        TextClock clock = new TextClock(this);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("HH:mm");
        clock.setTextColor(0xFF94A3B8);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setGravity(Gravity.CENTER);
        content.addView(clock);

        LinearLayout appPill = new LinearLayout(this);
        appPill.setOrientation(LinearLayout.HORIZONTAL);
        appPill.setGravity(Gravity.CENTER_VERTICAL);
        appPill.setPadding(dp(7), Math.round(dp(2.5f)), dp(9), Math.round(dp(2.5f)));
        appPill.setBackground(pillBg(withAlpha(accent, 0x26), withAlpha(accent, 0x55)));
        LinearLayout.LayoutParams aplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        aplp.topMargin = dp(3);
        appPill.setLayoutParams(aplp);

        if (iconBmp != null) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setClipToOutline(true);
            GradientDrawable ivMask = new GradientDrawable();
            ivMask.setShape(GradientDrawable.OVAL);
            ivMask.setColor(0xFF111827);
            iv.setBackground(ivMask);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(14), dp(14));
            ilp.rightMargin = dp(5);
            iv.setLayoutParams(ilp);
            iv.setImageBitmap(iconBmp);
            appPill.addView(iv);
        }

        TextView appTv = new TextView(this);
        appTv.setText(appName != null && !appName.isEmpty() ? appName : getString(R.string.detail_default_title));
        appTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        appTv.setTypeface(Typeface.DEFAULT_BOLD);
        appTv.setTextColor(accent);
        appPill.addView(appTv);
        content.addView(appPill);

        // Top flexible spacer (never shrinks center content below wrapped size)
        View topSpacer = new View(this);
        LinearLayout.LayoutParams tslp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(4), 1f);
        content.addView(topSpacer, tslp);

        // 2. Center Primary Zone (WRAP_CONTENT so text & UI are never crushed on 480x480 Watch!)
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        center.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (isMedia && iconBmp != null) {
            ImageView cover = new ImageView(this);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.setImageBitmap(iconBmp);
            cover.setClipToOutline(true);
            GradientDrawable coverMask = new GradientDrawable();
            coverMask.setShape(GradientDrawable.OVAL);
            coverMask.setColor(0xFF111827);
            cover.setBackground(coverMask);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(44), dp(44));
            clp.bottomMargin = dp(3);
            center.addView(cover, clp);
        }

        String cleanShort = shortText != null ? shortText.replaceFirst("\\s+\\d+%$", "").trim() : "";
        String heroStr;
        if (isMedia) {
            heroStr = cleanShort.matches(".*\\d+:\\d+.*") ? cleanShort : "";
        } else if ("system".equals(scene) && hasProgress) {
            heroStr = pct + "%";
        } else if (!cleanShort.isEmpty() && cleanShort.matches(".*\\d.*") && !cleanShort.contains("%") && cleanShort.length() <= 10) {
            heroStr = cleanShort;
        } else {
            heroStr = hasProgress ? (pct + "%") : cleanShort;
        }
        if (!heroStr.isEmpty() && circularMode) {
            TextView heroTv = new TextView(this);
            heroTv.setText(heroStr);
            heroTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, isMedia ? 15 : 21);
            heroTv.setTypeface(Typeface.DEFAULT_BOLD);
            heroTv.setTextColor(isMedia ? 0xFFBAE6FD : Color.WHITE);
            heroTv.setGravity(Gravity.CENTER);
            if (isMedia) heroTv.setPadding(0, 0, 0, dp(1));
            center.addView(heroTv);
        }

        if ("recorder".equals(scene)) {
            PseudoWaveView waveView = new PseudoWaveView(this, accent);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(dp(96), dp(22));
            wlp.topMargin = dp(2);
            wlp.bottomMargin = dp(2);
            center.addView(waveView, wlp);
        }

        String segTitle = NowBarPublisher.formatSegmentedText(
                title != null ? title : getString(R.string.detail_default_title), circularMode ? 12 : 14);
        TextView titleTv = new TextView(this);
        titleTv.setText(segTitle);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, circularMode ? 14 : 15);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(Color.WHITE);
        titleTv.setGravity(Gravity.CENTER);
        titleTv.setMaxLines(2);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleTv.setPadding(0, dp(1), 0, dp(2));
        center.addView(titleTv);

        if (text != null && !text.isEmpty()) {
            String segBody = NowBarPublisher.formatSegmentedText(text, circularMode ? 14 : 17);
            TextView bodyTv = new TextView(this);
            bodyTv.setText(segBody);
            bodyTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            bodyTv.setLineSpacing(dp(1), 1.08f);
            bodyTv.setTextColor(0xFFD1D5DB);
            bodyTv.setGravity(Gravity.CENTER);
            bodyTv.setMaxLines(3);
            bodyTv.setEllipsize(TextUtils.TruncateAt.END);
            bodyTv.setPadding(0, 0, 0, dp(5));
            center.addView(bodyTv);
        }

        PulseDotView pulseStatusDot = null;
        LinearNodeRailView linearNodes = null;

        if (!circularMode && isMultiNode) {
            LinearLayout glassBox = new LinearLayout(this);
            glassBox.setOrientation(LinearLayout.VERTICAL);
            glassBox.setGravity(Gravity.CENTER_HORIZONTAL);
            glassBox.setPadding(dp(10), dp(8), dp(10), dp(8));
            glassBox.setBackground(pillBg(0x0DFFFFFF, 0x1EFFFFFF));
            ((GradientDrawable) glassBox.getBackground()).setCornerRadius(dp(16));

            GlowingBarView pb = new GlowingBarView(this, accent, pct);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(9));
            plp.bottomMargin = dp(6);
            glassBox.addView(pb, plp);

            linearNodes = new LinearNodeRailView(this, accent, Math.min(points, 5), Math.max(0, pct));
            glassBox.addView(linearNodes, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(18)));

            center.addView(glassBox, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else if (hasProgress && !circularMode) {
            GlowingBarView pb = new GlowingBarView(this, accent, pct);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(148), dp(9));
            plp.topMargin = dp(3);
            center.addView(pb, plp);
        }

        // Accent dot + expanding ripple pill shown only if distinct from heroStr & non-media
        String pillLabel = cleanShort;
        if (pillLabel.equals(heroStr) && isMultiNode) {
            int n = Math.min(points, 5);
            int idx = Math.min(n, Math.max(1, (int) Math.floor((pct + 0.01f) / (100f / (n - 1))) + 1));
            pillLabel = idx + "/" + n;
        }
        boolean redundantTitle = title != null && !pillLabel.isEmpty() && title.contains(pillLabel) && !isMultiNode;
        boolean showPill = !isMedia && !pillLabel.isEmpty() && !pillLabel.equals(heroStr) && !redundantTitle && !(circularMode && !hasProgress);
        if (showPill) {
            LinearLayout statusPill = new LinearLayout(this);
            statusPill.setOrientation(LinearLayout.HORIZONTAL);
            statusPill.setGravity(Gravity.CENTER_VERTICAL);
            statusPill.setPadding(dp(8), dp(3), dp(10), dp(3));
            statusPill.setBackground(pillBg(0x14FFFFFF, 0x24FFFFFF));
            LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            splp.topMargin = dp(4);
            statusPill.setLayoutParams(splp);

            pulseStatusDot = new PulseDotView(this, accent);
            LinearLayout.LayoutParams pdlp = new LinearLayout.LayoutParams(dp(16), dp(16));
            pdlp.rightMargin = dp(3);
            statusPill.addView(pulseStatusDot, pdlp);

            TextView stTv = new TextView(this);
            stTv.setText(pillLabel);
            stTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            stTv.setTextColor(0xFFE2E8F0);
            stTv.setSingleLine(true);
            statusPill.addView(stTv);
            center.addView(statusPill);
        }

        content.addView(center);

        // Bottom flexible spacer pushes action buttons to lowest layout priority
        View botSpacer = new View(this);
        LinearLayout.LayoutParams bslp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(6), 1f);
        content.addView(botSpacer, bslp);

        // 3. Bottom Action Buttons (LOWEST visual & vertical priority; compact & unobtrusive)
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setAlpha(0.84f);

        TextView styleToggleBtn = makeBottomBtn(circularMode ? "▭" : "◎", 0x3A94A3B8, 0x26FFFFFF, Color.WHITE, circularMode);
        styleToggleBtn.setOnClickListener(v -> {
            String next = WatchSettings.STYLE_CARD.equals(WatchSettings.getDetailStyle(this))
                    ? WatchSettings.STYLE_CIRCULAR : WatchSettings.STYLE_CARD;
            WatchSettings.setDetailStyle(this, next);
            render(getIntent());
        });
        LinearLayout.LayoutParams blp1 = new LinearLayout.LayoutParams(
                dp(circularMode ? 36 : 58), dp(28));
        blp1.rightMargin = dp(8);
        actions.addView(styleToggleBtn, blp1);

        TextView closeBtn = makeBottomBtn(circularMode ? "✕" : getString(R.string.detail_close_island), 0x3BEF4444, 0x55F87171, 0xFFFECACA, circularMode);
        closeBtn.setOnClickListener(v -> {
            if (currentKey != null) NowBarPublisher.dismissByUser(this, currentKey);
            finish();
        });
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                dp(circularMode ? 36 : 72), dp(28));
        actions.addView(closeBtn, blp2);

        content.addView(actions);
        scroller.addView(content, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        screen.addView(scroller, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(screen);

        final PulseDotView fPulseDot = pulseStatusDot;
        final LinearNodeRailView fLinearNodes = linearNodes;
        rippleAnimator = ValueAnimator.ofFloat(0f, 1f);
        rippleAnimator.setDuration(2200L);
        rippleAnimator.setRepeatCount(ValueAnimator.INFINITE);
        rippleAnimator.setInterpolator(new DecelerateInterpolator());
        rippleAnimator.addUpdateListener(anim -> {
            rippleFraction = (float) anim.getAnimatedValue();
            backdrop.invalidate();
            if (fPulseDot != null) fPulseDot.invalidate();
            if (fLinearNodes != null) fLinearNodes.invalidate();
        });
        rippleAnimator.start();
    }

    private TextView makeBottomBtn(String label, int fill, int stroke, int textColor, boolean roundIcon) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(textColor);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, roundIcon ? 13 : 11);
        tv.setBackground(pillBg(fill, stroke));
        return tv;
    }

    private GradientDrawable pillBg(int fill, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(99));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private static int withAlpha(int color, int alphaByte) {
        return (color & 0x00FFFFFF) | ((alphaByte & 0xFF) << 24);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private final class RadialOverlayView extends View {
        private final int accent;
        private final int pct;
        private final int points;
        private final boolean hasProgress;
        private final boolean isMultiNode;
        private final boolean drawRing;
        private final Bitmap ditheredGlowBmp;
        private final Bitmap blurredCoverBmp;
        private final Bitmap scrimBmp;
        private final Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        private final Paint arcBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcFgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arcRect = new RectF();
        private final RectF glowDest = new RectF();

        RadialOverlayView(Context ctx, int accent, int pct, int points, boolean hasProgress, boolean isMultiNode, boolean drawRing, Bitmap albumBackdrop) {
            super(ctx);
            this.accent = accent;
            this.pct = Math.max(0, Math.min(100, pct));
            this.points = points;
            this.hasProgress = hasProgress;
            this.isMultiNode = isMultiNode;
            this.drawRing = drawRing;
            this.ditheredGlowBmp = buildDitheredGlowBitmap(accent);
            this.blurredCoverBmp = (albumBackdrop != null) ? blurBitmapFast(albumBackdrop, 88, 6) : null;
            this.scrimBmp = (albumBackdrop != null) ? buildDitheredVignetteBitmap() : null;

            arcBgPaint.setStyle(Paint.Style.STROKE);
            arcBgPaint.setStrokeCap(Paint.Cap.ROUND);
            arcBgPaint.setStrokeWidth(dp(5));
            arcBgPaint.setColor(0x22FFFFFF);

            arcFgPaint.setStyle(Paint.Style.STROKE);
            arcFgPaint.setStrokeCap(Paint.Cap.ROUND);
            arcFgPaint.setStrokeWidth(dp(5));
            arcFgPaint.setColor(accent);

            arcHighlightPaint.setStyle(Paint.Style.STROKE);
            arcHighlightPaint.setStrokeCap(Paint.Cap.ROUND);
            arcHighlightPaint.setStrokeWidth(dp(5));

            ripplePaint.setStyle(Paint.Style.STROKE);
            ripplePaint.setStrokeWidth(dp(2));
        }

        private Bitmap buildDitheredGlowBitmap(int color) {
            int sz = 160;
            Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            int[] px = new int[sz * sz];
            int rr = Color.red(color);
            int gg = Color.green(color);
            int bb = Color.blue(color);
            float half = sz / 2f;
            int seed = 0x9E3779B9 ^ color;
            for (int y = 0; y < sz; y++) {
                float dy = (y - half + 0.5f) / half;
                for (int x = 0; x < sz; x++) {
                    float dx = (x - half + 0.5f) / half;
                    float d2 = dx * dx + dy * dy;
                    if (d2 >= 0.98f) {
                        px[y * sz + x] = 0;
                        continue;
                    }
                    double f = Math.pow(1.0 - d2, 2.35);
                    // Deterministic TPDF micro-dither removes 8-bit OLED concentric color banding
                    seed = seed * 1664525 + 1013904223;
                    int u1 = (seed >>> 16) & 0xFF;
                    seed = seed * 1664525 + 1013904223;
                    int u2 = (seed >>> 16) & 0xFF;
                    double tpdf = (u1 - u2) / 255.0; // [-1, +1]
                    int a = Math.max(0, Math.min(82, (int) Math.round(f * 76.0 + tpdf * 1.8)));
                    int rOut = Math.max(0, Math.min(255, (int) Math.round(rr + tpdf * 2.0)));
                    int gOut = Math.max(0, Math.min(255, (int) Math.round(gg + tpdf * 2.0)));
                    int bOut = Math.max(0, Math.min(255, (int) Math.round(bb + tpdf * 2.0)));
                    px[y * sz + x] = Color.argb(a, rOut, gOut, bOut);
                }
            }
            bmp.setPixels(px, 0, sz, 0, 0, sz, sz);
            return bmp;
        }

        private Bitmap buildDitheredVignetteBitmap() {
            int sz = 160;
            Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888);
            int[] px = new int[sz * sz];
            float half = sz / 2f;
            int seed = 0x517CC1B7;
            for (int y = 0; y < sz; y++) {
                float dy = (y - half + 0.5f) / half;
                for (int x = 0; x < sz; x++) {
                    float dx = (x - half + 0.5f) / half;
                    float d = Math.min(1f, (float) Math.hypot(dx, dy));
                    double curve = Math.pow(d, 1.55);
                    seed = seed * 1664525 + 1013904223;
                    int u1 = (seed >>> 16) & 0xFF;
                    seed = seed * 1664525 + 1013904223;
                    int u2 = (seed >>> 16) & 0xFF;
                    double tpdf = (u1 - u2) / 255.0;
                    int a = Math.max(108, Math.min(244, (int) Math.round(118 + curve * 124 + tpdf * 1.8)));
                    px[y * sz + x] = Color.argb(a, 4, 7, 14);
                }
            }
            bmp.setPixels(px, 0, sz, 0, 0, sz, sz);
            return bmp;
        }

        private Bitmap blurBitmapFast(Bitmap src, int targetSz, int radius) {
            try {
                Bitmap small = Bitmap.createScaledBitmap(src, targetSz, targetSz, true);
                int w = small.getWidth();
                int h = small.getHeight();
                int[] pix = new int[w * h];
                int[] tmp = new int[w * h];
                small.getPixels(pix, 0, w, 0, 0, w, h);
                int div = radius * 2 + 1;
                for (int pass = 0; pass < 2; pass++) {
                    for (int y = 0; y < h; y++) {
                        int row = y * w;
                        for (int x = 0; x < w; x++) {
                            int rs = 0, gs = 0, bs = 0;
                            for (int k = -radius; k <= radius; k++) {
                                int c = pix[row + Math.max(0, Math.min(w - 1, x + k))];
                                rs += (c >> 16) & 0xFF;
                                gs += (c >> 8) & 0xFF;
                                bs += c & 0xFF;
                            }
                            tmp[row + x] = 0xFF000000 | ((rs / div) << 16) | ((gs / div) << 8) | (bs / div);
                        }
                    }
                    for (int x = 0; x < w; x++) {
                        for (int y = 0; y < h; y++) {
                            int rs = 0, gs = 0, bs = 0;
                            for (int k = -radius; k <= radius; k++) {
                                int c = tmp[Math.max(0, Math.min(h - 1, y + k)) * w + x];
                                rs += (c >> 16) & 0xFF;
                                gs += (c >> 8) & 0xFF;
                                bs += c & 0xFF;
                            }
                            pix[y * w + x] = 0xFF000000 | ((rs / div) << 16) | ((gs / div) << 8) | (bs / div);
                        }
                    }
                }
                Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                out.setPixels(pix, 0, w, 0, 0, w, h);
                return out;
            } catch (Throwable t) {
                return src;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w / 2f;
            float cy = h / 2f;

            if (blurredCoverBmp != null && scrimBmp != null) {
                imgPaint.setAlpha(135);
                canvas.drawBitmap(blurredCoverBmp, null, new RectF(0, 0, w, h), imgPaint);
                imgPaint.setAlpha(255);
                canvas.drawBitmap(scrimBmp, null, new RectF(0, 0, w, h), imgPaint);
            }

            // Smooth TPDF-dithered radial glow (zero OLED concentric banding)
            float gx = cx;
            float gy = h * 0.16f;
            if (hasProgress) {
                float sweepDeg = -132f + 264f * (pct / 100f);
                double rad = Math.toRadians(sweepDeg - 90f);
                gx = cx + (float) (w * 0.34f * Math.cos(rad));
                gy = cy + (float) (h * 0.34f * Math.sin(rad));
            } else {
                gx += (float) Math.sin(rippleFraction * Math.PI * 2.0) * dp(6);
            }
            float gr = w * 0.58f;
            glowDest.set(gx - gr, gy - gr, gx + gr, gy + gr);
            imgPaint.setAlpha(255);
            canvas.drawBitmap(ditheredGlowBmp, null, glowDest, imgPaint);

            if (!drawRing || !hasProgress) return;

            float pad = dp(9);
            arcRect.set(pad, pad, w - pad, h - pad);
            float startAngle = 138f; // matches -132° from 12 o'clock
            float totalSweep = 264f;
            canvas.drawArc(arcRect, startAngle, totalSweep, false, arcBgPaint);
            float activeSweep = Math.max(4f, totalSweep * (pct / 100f));
            canvas.drawArc(arcRect, startAngle, activeSweep, false, arcFgPaint);
            // Trailing bright white specular highlight over the leading 26° of the circular arc
            if (activeSweep > 12f) {
                float tipLen = Math.min(28f, activeSweep * 0.35f);
                float tipStart = startAngle + activeSweep - tipLen;
                double tipStartRad = Math.toRadians(tipStart);
                double tipEndRad = Math.toRadians(startAngle + activeSweep);
                arcHighlightPaint.setShader(new LinearGradient(
                        cx + (float) ((cx - pad) * Math.cos(tipStartRad)),
                        cy + (float) ((cx - pad) * Math.sin(tipStartRad)),
                        cx + (float) ((cx - pad) * Math.cos(tipEndRad)),
                        cy + (float) ((cx - pad) * Math.sin(tipEndRad)),
                        withAlpha(Color.WHITE, 0x10),
                        0xEEFFFFFF,
                        Shader.TileMode.CLAMP));
                canvas.drawArc(arcRect, tipStart, tipLen, false, arcHighlightPaint);
            }

            float radius = cx - pad;
            if (isMultiNode && points >= 2) {
                int n = Math.min(points, 5);
                int activeIdx = Math.min(n - 1, (int) Math.floor((pct + 0.01f) / (100f / (n - 1))));
                for (int i = 0; i < n; i++) {
                    float nodePct = (i * 100f) / (n - 1);
                    double rad = Math.toRadians(-132f + 264f * (nodePct / 100f) - 90f);
                    float nx = cx + (float) (radius * Math.cos(rad));
                    float ny = cy + (float) (radius * Math.sin(rad));
                    if (i == activeIdx) {
                        drawRippleAccentDot(canvas, nx, ny);
                    } else if (nodePct <= pct + 0.5f) {
                        dotPaint.setStyle(Paint.Style.FILL);
                        dotPaint.setColor(Color.WHITE);
                        canvas.drawCircle(nx, ny, dp(3), dotPaint);
                    } else {
                        dotPaint.setStyle(Paint.Style.FILL);
                        dotPaint.setColor(0x55FFFFFF);
                        canvas.drawCircle(nx, ny, dp(2.3f), dotPaint);
                    }
                }
            } else {
                double rad = Math.toRadians(-132f + 264f * (pct / 100f) - 90f);
                float tx = cx + (float) (radius * Math.cos(rad));
                float ty = cy + (float) (radius * Math.sin(rad));
                // Leading-edge bright white + accent specular bloom (inspired by HyperOS Music Island)
                dotPaint.setStyle(Paint.Style.FILL);
                dotPaint.setShader(new RadialGradient(tx, ty, dp(10f), Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP));
                canvas.drawCircle(tx, ty, dp(10f), dotPaint);
                dotPaint.setShader(null);
                drawRippleAccentDot(canvas, tx, ty);
            }
        }

        private void drawRippleAccentDot(Canvas canvas, float x, float y) {
            float ripR = dp(4) + dp(7) * rippleFraction;
            int alpha = Math.round(205 * (1f - rippleFraction));
            ripplePaint.setColor(withAlpha(Color.WHITE, alpha));
            canvas.drawCircle(x, y, ripR, ripplePaint);

            dotPaint.setStyle(Paint.Style.FILL);
            dotPaint.setColor(0x38FFFFFF);
            canvas.drawCircle(x, y, dp(6.5f), dotPaint);

            dotPaint.setColor(accent);
            canvas.drawCircle(x, y, dp(3.8f), dotPaint);

            dotPaint.setStyle(Paint.Style.STROKE);
            dotPaint.setStrokeWidth(dp(1.2f));
            dotPaint.setColor(Color.WHITE);
            canvas.drawCircle(x, y, dp(3.8f), dotPaint);
        }
    }

    private final class GlowingBarView extends View {
        private final int accent;
        private final int pct;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final RectF fillRect = new RectF();

        GlowingBarView(Context ctx, int accent, int pct) {
            super(ctx);
            this.accent = accent;
            this.pct = Math.max(0, Math.min(100, pct));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cy = h / 2f;
            float barH = dp(6f);
            trackRect.set(0, cy - barH / 2f, w, cy + barH / 2f);
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x28FFFFFF);
            canvas.drawRoundRect(trackRect, barH / 2f, barH / 2f, p);

            float fillW = Math.max(barH, w * (pct / 100f));
            fillRect.set(0, cy - barH / 2f, fillW, cy + barH / 2f);
            p.setColor(accent);
            canvas.drawRoundRect(fillRect, barH / 2f, barH / 2f, p);

            // Bright white + accent specular glow right at the leading edge
            p.setShader(new RadialGradient(fillW, cy, dp(9f), Color.WHITE, withAlpha(accent, 0x00), Shader.TileMode.CLAMP));
            canvas.drawCircle(fillW, cy, dp(9f), p);
            p.setShader(null);
            p.setColor(Color.WHITE);
            canvas.drawCircle(fillW - dp(1.5f), cy, barH * 0.48f, p);
        }
    }

    /** Calm deterministic pseudo-random audio waveform bars for Recorder mode (no progress bar). */
    private final class PseudoWaveView extends View {
        private final int accent;
        private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] weights = {0.32f, 0.58f, 0.42f, 0.86f, 0.64f, 0.95f, 0.52f, 0.78f, 0.45f, 0.66f, 0.36f};
        private final RectF barRect = new RectF();

        PseudoWaveView(Context ctx, int accent) {
            super(ctx);
            this.accent = accent;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            int n = weights.length;
            float bw = dp(3.2f);
            float step = w / n;
            float cy = h / 2f;
            barPaint.setStyle(Paint.Style.FILL);
            barPaint.setColor(accent);
            for (int i = 0; i < n; i++) {
                float bh = Math.max(dp(4), (h - dp(2)) * weights[i]);
                float cx = i * step + step / 2f;
                barRect.set(cx - bw / 2f, cy - bh / 2f, cx + bw / 2f, cy + bh / 2f);
                canvas.drawRoundRect(barRect, bw / 2f, bw / 2f, barPaint);
            }
        }
    }

    private final class PulseDotView extends View {
        private final int accent;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        PulseDotView(Context ctx, int accent) {
            super(ctx);
            this.accent = accent;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(1.4f));
            p.setColor(withAlpha(Color.WHITE, Math.round(190 * (1f - rippleFraction))));
            canvas.drawCircle(cx, cy, dp(3.2f) + dp(4.5f) * rippleFraction, p);

            p.setStyle(Paint.Style.FILL);
            p.setColor(0x38FFFFFF);
            canvas.drawCircle(cx, cy, dp(5), p);
            p.setColor(accent);
            canvas.drawCircle(cx, cy, dp(3.2f), p);
        }
    }

    private final class LinearNodeRailView extends View {
        private final int accent;
        private final int nodes;
        private final int pct;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        LinearNodeRailView(Context ctx, int accent, int nodes, int pct) {
            super(ctx);
            this.accent = accent;
            this.nodes = Math.max(2, nodes);
            this.pct = Math.max(0, Math.min(100, pct));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float cy = getHeight() / 2f;
            float edge = w / (2f * nodes);
            float trackW = w - 2f * edge;

            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(2));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(0x33FFFFFF);
            canvas.drawLine(edge, cy, w - edge, cy, p);

            p.setColor(accent);
            canvas.drawLine(edge, cy, edge + trackW * (pct / 100f), cy, p);

            int activeIdx = Math.min(nodes - 1, (int) Math.floor((pct + 0.01f) / (100f / (nodes - 1))));
            for (int i = 0; i < nodes; i++) {
                float nodePct = (i * 100f) / (nodes - 1);
                float nx = edge + trackW * (nodePct / 100f);
                if (i == activeIdx) {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1.5f));
                    p.setColor(withAlpha(Color.WHITE, Math.round(200 * (1f - rippleFraction))));
                    canvas.drawCircle(nx, cy, dp(4) + dp(5.5f) * rippleFraction, p);

                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x38FFFFFF);
                    canvas.drawCircle(nx, cy, dp(6.5f), p);
                    p.setColor(accent);
                    canvas.drawCircle(nx, cy, dp(4.2f), p);
                } else if (nodePct <= pct + 0.5f) {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(accent);
                    canvas.drawCircle(nx, cy, dp(3.8f), p);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x55FFFFFF);
                    canvas.drawCircle(nx, cy, dp(3), p);
                }
            }
        }
    }
}
