package io.github.aragamiz.superisland2nowbar.watch;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Dedicated live-activity detail card shown when tapping a Now Bar pill/card on the watch,
 * so tapping the Now Bar never dumps the user into the QA launcher menu.
 */
public class IslandDetailActivity extends Activity {
    private String currentKey;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        render(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        render(intent);
    }

    private void render(Intent intent) {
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
        String iconB64 = intent.getStringExtra("iconB64");

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.BLACK);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 40, 32, 48);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        // Logo
        if (iconB64 != null && !iconB64.isEmpty()) {
            try {
                byte[] raw = Base64.decode(iconB64, Base64.DEFAULT);
                Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length);
                if (bmp != null) {
                    ImageView iv = new ImageView(this);
                    LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(72, 72);
                    ilp.bottomMargin = 10;
                    iv.setLayoutParams(ilp);
                    iv.setImageBitmap(bmp);
                    root.addView(iv);
                }
            } catch (Exception ignored) {}
        }

        if (appName != null && !appName.isEmpty() && !appName.equals(title)) {
            TextView appTv = new TextView(this);
            appTv.setText(appName);
            appTv.setTextSize(11);
            appTv.setTextColor(accent);
            appTv.setGravity(Gravity.CENTER);
            root.addView(appTv);
        }

        TextView titleTv = new TextView(this);
        titleTv.setText(title != null ? title : "实况窗");
        titleTv.setTextSize(16);
        titleTv.setTextColor(Color.WHITE);
        titleTv.setGravity(Gravity.CENTER);
        titleTv.setPadding(0, 4, 0, 6);
        root.addView(titleTv);

        if (shortText != null && !shortText.isEmpty()) {
            TextView shortTv = new TextView(this);
            shortTv.setText(shortText);
            shortTv.setTextSize(13);
            shortTv.setTextColor(accent);
            shortTv.setGravity(Gravity.CENTER);
            shortTv.setPadding(0, 0, 0, 8);
            root.addView(shortTv);
        }

        if (text != null && !text.isEmpty()) {
            TextView bodyTv = new TextView(this);
            bodyTv.setText(text);
            bodyTv.setTextSize(12);
            bodyTv.setTextColor(0xFFD0D7DE);
            bodyTv.setGravity(Gravity.CENTER);
            bodyTv.setPadding(0, 0, 0, 12);
            root.addView(bodyTv);
        }

        boolean indet = "indeterminate".equals(progressType);
        if (pct >= 0 || indet) {
            ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 14);
            plp.bottomMargin = 8;
            pb.setLayoutParams(plp);
            pb.setMax(100);
            pb.setIndeterminate(indet);
            if (!indet) pb.setProgress(pct);
            pb.setProgressTintList(ColorStateList.valueOf(accent));
            root.addView(pb);

            if ("multi_node".equals(progressType) && points >= 2) {
                TextView rail = new TextView(this);
                rail.setText(NowBarPublisher.buildNodeRail(Math.min(points, 5), Math.max(0, pct)));
                rail.setTextSize(12);
                rail.setTextColor(accent);
                rail.setGravity(Gravity.CENTER);
                rail.setPadding(0, 0, 0, 10);
                root.addView(rail);
            }
        }

        Button closeBtn = new Button(this);
        closeBtn.setText("关闭此实况");
        closeBtn.setTextSize(12);
        closeBtn.setAllCaps(false);
        closeBtn.setOnClickListener(v -> {
            if (currentKey != null) NowBarPublisher.dismissByUser(this, currentKey);
            finish();
        });
        root.addView(closeBtn);

        scroll.addView(root);
        setContentView(scroll);
    }
}
