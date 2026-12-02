package com.dlsu.bahawatch;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.model.Depth;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/**
 * Value-add Emergency & Flood Safety Center providing one-tap Philippine rescue hotlines,
 * an MMDA flood depth passability visual guide, and a persistent Emergency Go-Bag checklist.
 */
public class SafetyGuideActivity extends AppCompatActivity {

    private static final String PREFS_CHECKLIST = "bahawatch_safety_checklist";

    private static final String[][] HOTLINES = {
            {"National Emergency Hotline", "911", "Police, Fire & Medical Emergency"},
            {"NDRRMC Operations Center", "0289115061", "(02) 8911-5061 · National Disaster Response"},
            {"MMDA Flood Control & Traffic", "136", "Metro Manila flood monitoring & road dispatch"},
            {"Philippine Red Cross", "143", "Rescue, ambulance, and blood services"},
            {"PAGASA Weather Bureau", "0282840800", "(02) 8284-0800 · Rainfall & typhoon advisories"},
            {"Manila DRRMO Rescue", "0285275174", "(02) 8527-5174 · City of Manila rescue operations"}
    };

    private static final String[] CHECKLIST_ITEMS = {
            "Drinking water (at least 3 liters per person)",
            "Ready-to-eat canned goods & dry biscuits",
            "Flashlight, whistle, and extra batteries",
            "Fully charged power bank & charging cables",
            "First-aid kit & essential personal medicines",
            "Waterproof pouch for IDs, cash, and documents",
            "Rain poncho, sturdy footwear, and dry clothes",
            "Written list of family & emergency contact numbers"
    };

    private SharedPreferences checklistPrefs;
    private TextView tvProgress;
    private LinearProgressIndicator progressIndicator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safety_guide);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        checklistPrefs = getSharedPreferences(PREFS_CHECKLIST, MODE_PRIVATE);
        tvProgress = findViewById(R.id.tv_checklist_progress);
        progressIndicator = findViewById(R.id.progress_checklist);

        buildHotlines(findViewById(R.id.container_hotlines));
        buildMmdaGuide(findViewById(R.id.container_mmda_guide));
        buildChecklist(findViewById(R.id.container_checklist));
        updateChecklistProgress();
    }

    private void buildHotlines(LinearLayout container) {
        float dp = getResources().getDisplayMetrics().density;
        for (String[] h : HOTLINES) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = (int) (10 * dp);
            card.setLayoutParams(cardLp);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.surface));
            card.setRadius(18 * dp);
            card.setCardElevation(0);
            card.setStrokeColor(ContextCompat.getColor(this, R.color.divider));
            card.setStrokeWidth((int) dp);
            card.setClickable(true);
            card.setFocusable(true);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            int p = (int) (16 * dp);
            row.setPadding(p, p, p, p);

            LinearLayout info = new LinearLayout(this);
            info.setOrientation(LinearLayout.VERTICAL);
            info.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvName = new TextView(this);
            tvName.setText(h[0]);
            tvName.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvName.setTextSize(15);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView tvDesc = new TextView(this);
            tvDesc.setText(h[2]);
            tvDesc.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tvDesc.setTextSize(12);
            tvDesc.setPadding(0, (int) (3 * dp), 0, 0);

            info.addView(tvName);
            info.addView(tvDesc);

            TextView tvNum = new TextView(this);
            tvNum.setText(h[1].length() <= 4 ? h[1] : "Call");
            tvNum.setTextColor(ContextCompat.getColor(this, R.color.white));
            tvNum.setTextSize(13);
            tvNum.setTypeface(null, android.graphics.Typeface.BOLD);
            tvNum.setBackgroundResource(R.drawable.bg_pill);
            tvNum.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.danger)));
            tvNum.setPadding((int) (12 * dp), (int) (7 * dp), (int) (12 * dp), (int) (7 * dp));

            ImageView ivCall = new ImageView(this);
            ivCall.setImageResource(R.drawable.ic_phone);
            ivCall.setColorFilter(ContextCompat.getColor(this, R.color.danger));
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams((int) (22 * dp), (int) (22 * dp));
            ivLp.setMarginEnd((int) (12 * dp));
            ivCall.setLayoutParams(ivLp);

            row.addView(ivCall);
            row.addView(info);
            row.addView(tvNum);
            card.addView(row);

            final String dialNumber = h[1];
            card.setOnClickListener(v -> {
                Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + dialNumber));
                startActivity(dial);
            });

            container.addView(card);
        }
    }

    private void buildMmdaGuide(LinearLayout container) {
        float dp = getResources().getDisplayMetrics().density;
        for (int d = 0; d < Depth.COUNT; d++) {
            int color = Depth.color(this, d);
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            cardLp.bottomMargin = (int) (10 * dp);
            card.setLayoutParams(cardLp);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.surface));
            card.setRadius(18 * dp);
            card.setCardElevation(0);
            card.setStrokeColor(color);
            card.setStrokeWidth((int) (1.2f * dp));

            LinearLayout body = new LinearLayout(this);
            body.setOrientation(LinearLayout.VERTICAL);
            int p = (int) (16 * dp);
            body.setPadding(p, p, p, p);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            View dot = new View(this);
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams((int) (12 * dp), (int) (12 * dp));
            dotLp.setMarginEnd((int) (10 * dp));
            dot.setLayoutParams(dotLp);
            dot.setBackgroundResource(R.drawable.bg_circle);
            dot.setBackgroundTintList(ColorStateList.valueOf(color));

            TextView tvTitle = new TextView(this);
            tvTitle.setText(Depth.label(d));
            tvTitle.setTextColor(color);
            tvTitle.setTextSize(16);
            tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);

            top.addView(dot);
            top.addView(tvTitle);

            TextView tvSub = new TextView(this);
            tvSub.setText(Depth.description(d));
            tvSub.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            tvSub.setTextSize(13);
            tvSub.setPadding(0, (int) (6 * dp), 0, 0);

            TextView tvGuide = new TextView(this);
            tvGuide.setText(Depth.vehicleGuide(d));
            tvGuide.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tvGuide.setTextSize(12);
            tvGuide.setPadding(0, (int) (4 * dp), 0, 0);

            body.addView(top);
            body.addView(tvSub);
            body.addView(tvGuide);
            card.addView(body);
            container.addView(card);
        }
    }

    private void buildChecklist(LinearLayout container) {
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < CHECKLIST_ITEMS.length; i++) {
            final String key = "item_" + i;
            CheckBox cb = new CheckBox(this);
            cb.setText(CHECKLIST_ITEMS[i]);
            cb.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            cb.setTextSize(14);
            cb.setButtonTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.brand_teal)));
            cb.setChecked(checklistPrefs.getBoolean(key, false));
            cb.setPadding((int) (8 * dp), (int) (8 * dp), (int) (8 * dp), (int) (8 * dp));
            cb.setOnCheckedChangeListener((btn, checked) -> {
                checklistPrefs.edit().putBoolean(key, checked).apply();
                updateChecklistProgress();
            });
            container.addView(cb);
        }
    }

    private void updateChecklistProgress() {
        int done = 0;
        for (int i = 0; i < CHECKLIST_ITEMS.length; i++) {
            if (checklistPrefs.getBoolean("item_" + i, false)) done++;
        }
        int total = CHECKLIST_ITEMS.length;
        tvProgress.setText(done + " / " + total + " ready");
        progressIndicator.setMax(total);
        progressIndicator.setProgress(done);
    }
}
