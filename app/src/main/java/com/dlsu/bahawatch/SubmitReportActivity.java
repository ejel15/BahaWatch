package com.dlsu.bahawatch;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.data.MockData;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.views.FloodPhotoView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Submit Flood Report: photo + depth + optional note. Location and time are attached
 * automatically. The camera is simulated for now (tap the shutter to "take" a photo).
 */
public class SubmitReportActivity extends AppCompatActivity {

    private final MaterialCardView[] depthCards = new MaterialCardView[Depth.COUNT];
    private int selectedDepth = -1;
    private boolean photoTaken = false;

    private FloodPhotoView photoPreview;
    private View viewfinder, flash, shutter;
    private MaterialButton btnRetake, btnSubmit;
    private TextView tvSubmitHint;
    private TextInputEditText etNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_report);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        photoPreview = findViewById(R.id.photo_preview);
        photoPreview.setCornerRadiusDp(0);
        viewfinder = findViewById(R.id.layout_viewfinder);
        flash = findViewById(R.id.v_flash);
        shutter = findViewById(R.id.btn_shutter);
        btnRetake = findViewById(R.id.btn_retake);
        btnSubmit = findViewById(R.id.btn_submit);
        tvSubmitHint = findViewById(R.id.tv_submit_hint);
        etNote = findViewById(R.id.et_note);

        // TODO (Camera): replace with CameraX preview + ImageCapture
        shutter.setOnClickListener(v -> takePhoto());
        btnRetake.setOnClickListener(v -> retakePhoto());

        buildDepthOptions();

        // TODO (Geolocation): FusedLocationProviderClient + Geocoder for the street name
        ((TextView) findViewById(R.id.tv_location)).setText(MockData.USER_STREET + ", " + MockData.USER_AREA);
        ((TextView) findViewById(R.id.tv_location_meta)).setText("GPS · ±12 m · attached automatically with the time");

        btnSubmit.setOnClickListener(v -> submit());
        updateSubmitState();
    }

    private void buildDepthOptions() {
        LinearLayout row1 = findViewById(R.id.depth_row_1);
        LinearLayout row2 = findViewById(R.id.depth_row_2);
        LayoutInflater inflater = LayoutInflater.from(this);

        for (int d = 0; d < Depth.COUNT; d++) {
            LinearLayout row = d < 2 ? row1 : row2;
            MaterialCardView card = (MaterialCardView) inflater.inflate(R.layout.item_depth_option, row, false);
            card.findViewById(R.id.v_option_dot).setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(Depth.color(this, d)));
            ((TextView) card.findViewById(R.id.tv_option_title)).setText(Depth.label(d));
            ((TextView) card.findViewById(R.id.tv_option_desc)).setText(Depth.description(d));
            final int depth = d;
            card.setOnClickListener(v -> selectDepth(depth));
            row.addView(card);
            depthCards[d] = card;
        }
    }

    private void selectDepth(int depth) {
        selectedDepth = depth;
        float dp = getResources().getDisplayMetrics().density;
        for (int d = 0; d < Depth.COUNT; d++) {
            MaterialCardView card = depthCards[d];
            boolean on = d == depth;
            card.setStrokeColor(on ? Depth.color(this, d) : ContextCompat.getColor(this, R.color.divider));
            card.setStrokeWidth((int) ((on ? 2.5f : 1f) * dp));
            card.setCardBackgroundColor(on
                    ? (Depth.color(this, d) & 0x00FFFFFF) | 0x1A000000
                    : ContextCompat.getColor(this, R.color.white));
        }
        if (photoTaken) photoPreview.setDepth(depth);
        updateSubmitState();
    }

    private void takePhoto() {
        flash.setAlpha(1f);
        flash.animate().alpha(0f).setDuration(250).start();
        photoTaken = true;
        photoPreview.setSeed(System.currentTimeMillis());
        photoPreview.setDepth(selectedDepth >= 0 ? selectedDepth : Depth.KNEE);
        photoPreview.setVisibility(View.VISIBLE);
        viewfinder.setVisibility(View.GONE);
        shutter.setVisibility(View.GONE);
        btnRetake.setVisibility(View.VISIBLE);
        updateSubmitState();
    }

    private void retakePhoto() {
        photoTaken = false;
        photoPreview.setVisibility(View.GONE);
        viewfinder.setVisibility(View.VISIBLE);
        shutter.setVisibility(View.VISIBLE);
        btnRetake.setVisibility(View.GONE);
        updateSubmitState();
    }

    private void updateSubmitState() {
        btnSubmit.setEnabled(photoTaken && selectedDepth >= 0);
        if (!photoTaken && selectedDepth < 0) {
            tvSubmitHint.setText("Take a photo and choose the flood depth to submit");
        } else if (!photoTaken) {
            tvSubmitHint.setText("Take a photo of the flooded area as proof");
        } else if (selectedDepth < 0) {
            tvSubmitHint.setText("Choose how deep the flood is");
        } else {
            tvSubmitHint.setText("Nearby users will be asked to confirm your report");
        }
    }

    private void submit() {
        String note = etNote.getText() == null ? "" : etNote.getText().toString().trim();
        // TODO (Firebase): upload photo to Storage, then save the report in Firestore
        FloodReport report = MockData.submitReport(selectedDepth, note);
        Toast.makeText(this, "Flood report posted. Thank you!", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, ReportDetailsActivity.class);
        intent.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.id);
        startActivity(intent);
        finish();
    }
}
