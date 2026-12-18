package io.github.aragamiz.superisland2nowbar.watch;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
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
import android.view.View;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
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

        // Background ambient glow + optional dimmed album cover backdrop + 264° radial ring
        RadialOverlayView backdrop = new RadialOverlayView(this, accent, pct, points, hasProgress, isMultiNode, circularMode, isMedia ? iconBmp : null);
        screen.addView(backdrop, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int padH = dp(circularMode ? 32 : 24);
        content.setPadding(padH, dp(circularMode ? 22 : 16), padH, dp(16));

        // 1. Top clock + App pill badge
        TextClock clock = new TextClock(this);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("HH:mm");
        clock.setTextColor(0xFF94A3B8);
        clock.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        clock.setTypeface(Typeface.DEFAULT_BOLD);
        clock.setGravity(Gravity.CENTER);
        content.addView(clock);

        LinearLayout appPill = new LinearLayout(this);
        appPill.setOrientation(LinearLayout.HORIZONTAL);
        appPill.setGravity(Gravity.CENTER_VERTICAL);
        appPill.setPadding(dp(7), dp(3), dp(10), dp(3));
        appPill.setBackground(pillBg(withAlpha(accent, 0x26), withAlpha(accent, 0x55)));
        LinearLayout.LayoutParams aplp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        aplp.topMargin = dp(4);
        appPill.setLayoutParams(aplp);

        if (iconBmp != null) {
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(16), dp(16));
            ilp.rightMargin = dp(5);
            iv.setLayoutParams(ilp);
            iv.setImageBitmap(iconBmp);
            appPill.addView(iv);
        }

        TextView appTv = new TextView(this);
        appTv.setText(appName != null && !appName.isEmpty() ? appName : getString(R.string.detail_default_title));
        appTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        appTv.setTypeface(Typeface.DEFAULT_BOLD);
        appTv.setTextColor(accent);
        appPill.addView(appTv);
        content.addView(appPill);

        // 2. Center Focus Zone (weight=1 so top/bottom sit safely in circular bezel)
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        center.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        if (isMedia && iconBmp != null) {
            ImageView cover = new ImageView(this);
            cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cover.setImageBitmap(iconBmp);
            cover.setClipToOutline(true);
            GradientDrawable coverMask = new GradientDrawable();
            coverMask.setCornerRadius(dp(11));
            coverMask.setColor(0xFF111827);
            cover.setBackground(coverMask);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(dp(44), dp(44));
            clp.bottomMargin = dp(4);
            center.addView(cover, clp);
        }

        String cleanShort = shortText != null ? shortText.replaceFirst("\\s+\\d+%$", "").trim() : "";
        String heroStr;
        if (isMedia) {
            heroStr = cleanShort.matches(".*\\d+:\\d+.*") ? cleanShort : "";
        } else if (!cleanShort.isEmpty() && cleanShort.matches(".*\\d.*") && !cleanShort.contains("%") && cleanShort.length() <= 10) {
            heroStr = cleanShort;
        } else {
            heroStr = hasProgress ? (pct + "%") : cleanShort;
        }
        if (!heroStr.isEmpty() && circularMode) {
            TextView heroTv = new TextView(this);
            heroTv.setText(heroStr);
            heroTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, isMedia ? 16 : 24);
            heroTv.setTypeface(Typeface.DEFAULT_BOLD);
            heroTv.setTextColor(isMedia ? 0xFFBAE6FD : Color.WHITE);
            heroTv.setGravity(Gravity.CENTER);
            if (isMedia) heroTv.setPadding(0, 0, 0, dp(2));
            center.addView(heroTv);
        }

        TextView titleTv = new TextView(this);
        titleTv.setText(title != null ? title : getString(R.string.detail_default_title));
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, circularMode ? 15 : 16);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleTv.setTextColor(Color.WHITE);
        titleTv.setGravity(Gravity.CENTER);
        titleTv.setMaxLines(2);
        titleTv.setEllipsize(TextUtils.TruncateAt.END);
        titleTv.setPadding(0, dp(2), 0, dp(3));
        center.addView(titleTv);

        if (text != null && !text.isEmpty()) {
            TextView bodyTv = new TextView(this);
            bodyTv.setText(text);
            bodyTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            bodyTv.setTextColor(0xFFD1D5DB);
            bodyTv.setGravity(Gravity.CENTER);
            bodyTv.setMaxLines(3);
            bodyTv.setEllipsize(TextUtils.TruncateAt.END);
            bodyTv.setPadding(0, 0, 0, dp(6));
            center.addView(bodyTv);
        }

        PulseDotView pulseStatusDot = null;
        LinearNodeRailView linearNodes = null;

        if (!circularMode && isMultiNode) {
            LinearLayout glassBox = new LinearLayout(this);
            glassBox.setOrientation(LinearLayout.VERTICAL);
            glassBox.setGravity(Gravity.CENTER_HORIZONTAL);
            glassBox.setPadding(dp(12), dp(10), dp(12), dp(10));
            glassBox.setBackground(pillBg(0x0DFFFFFF, 0x1EFFFFFF));
            ((GradientDrawable) glassBox.getBackground()).setCornerRadius(dp(18));

            GlowingBarView pb = new GlowingBarView(this, accent, pct);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(10));
            plp.bottomMargin = dp(8);
            glassBox.addView(pb, plp);

            linearNodes = new LinearNodeRailView(this, accent, Math.min(points, 5), Math.max(0, pct));
            glassBox.addView(linearNodes, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(22)));

            center.addView(glassBox, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else if (hasProgress && !circularMode) {
            GlowingBarView pb = new GlowingBarView(this, accent, pct);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(dp(156), dp(10));
            plp.topMargin = dp(4);
            center.addView(pb, plp);
        }

        // Accent dot + expanding ripple pill for active live status
        if (shortText != null && !shortText.isEmpty() && !(circularMode && !hasProgress)) {
            LinearLayout statusPill = new LinearLayout(this);
            statusPill.setOrientation(LinearLayout.HORIZONTAL);
            statusPill.setGravity(Gravity.CENTER_VERTICAL);
            statusPill.setPadding(dp(10), dp(4), dp(12), dp(4));
            statusPill.setBackground(pillBg(0x14FFFFFF, 0x26FFFFFF));
            LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            splp.topMargin = dp(6);
            statusPill.setLayoutParams(splp);

            pulseStatusDot = new PulseDotView(this, accent);
            LinearLayout.LayoutParams pdlp = new LinearLayout.LayoutParams(dp(18), dp(18));
            pdlp.rightMargin = dp(4);
            statusPill.addView(pulseStatusDot, pdlp);

            TextView stTv = new TextView(this);
            stTv.setText(shortText);
            stTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            stTv.setTextColor(0xFFE2E8F0);
            stTv.setSingleLine(true);
            statusPill.addView(stTv);
            center.addView(statusPill);
        }

        content.addView(center);

        // 3. Bottom One UI Watch capsule / circular action buttons
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);

        TextView styleToggleBtn = makeBottomBtn(circularMode ? "▭" : "◎", 0x4D94A3B8, 0x33FFFFFF, Color.WHITE, circularMode);
        styleToggleBtn.setOnClickListener(v -> {
            String next = WatchSettings.STYLE_CARD.equals(WatchSettings.getDetailStyle(this))
                    ? WatchSettings.STYLE_CIRCULAR : WatchSettings.STYLE_CARD;
            WatchSettings.setDetailStyle(this, next);
            render(getIntent());
        });
        LinearLayout.LayoutParams blp1 = new LinearLayout.LayoutParams(
                dp(circularMode ? 44 : 74), dp(circularMode ? 44 : 34));
        blp1.rightMargin = dp(10);
        actions.addView(styleToggleBtn, blp1);

        TextView closeBtn = makeBottomBtn(circularMode ? "✕" : getString(R.string.detail_close_island), 0x47EF4444, 0x70F87171, 0xFFFECACA, circularMode);
        closeBtn.setOnClickListener(v -> {
            if (currentKey != null) NowBarPublisher.dismissByUser(this, currentKey);
            finish();
        });
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                dp(circularMode ? 44 : 88), dp(circularMode ? 44 : 34));
        actions.addView(closeBtn, blp2);

        content.addView(actions);
        screen.addView(content, new FrameLayout.LayoutParams(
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
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, roundIcon ? 15 : 12);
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
        private final Bitmap albumBackdrop;
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcFgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint arcHighlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ripplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF arcRect = new RectF();

        RadialOverlayView(Context ctx, int accent, int pct, int points, boolean hasProgress, boolean isMultiNode, boolean drawRing, Bitmap albumBackdrop) {
            super(ctx);
            this.accent = accent;
            this.pct = Math.max(0, Math.min(100, pct));
            this.points = points;
            this.hasProgress = hasProgress;
            this.isMultiNode = isMultiNode;
            this.drawRing = drawRing;
            this.albumBackdrop = albumBackdrop;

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

        @Override
        protected void onDraw(Canvas canvas) {
            float w = getWidth();
            float h = getHeight();
            if (w <= 0 || h <= 0) return;
            float cx = w / 2f;
            float cy = h / 2f;

            if (albumBackdrop != null) {
                Paint imgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
                imgPaint.setAlpha(90);
                canvas.drawBitmap(albumBackdrop, null, new RectF(0, 0, w, h), imgPaint);
                Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
                scrimPaint.setShader(new RadialGradient(cx, cy, w * 0.65f, 0x88040812, 0xEA000000, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, scrimPaint);
            }

            // Background ambient glow follows progress along the circular arc or breathes subtly near top banner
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
            glowPaint.setShader(new RadialGradient(gx, gy, w * 0.58f,
                    withAlpha(accent, 0x44), Color.TRANSPARENT, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, glowPaint);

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
                arcHighlightPaint.setShader(new android.graphics.LinearGradient(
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
