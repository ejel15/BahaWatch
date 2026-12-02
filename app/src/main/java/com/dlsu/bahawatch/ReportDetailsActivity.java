package com.dlsu.bahawatch;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.util.GeoUtils;
import com.dlsu.bahawatch.util.GuestPrompt;
import com.dlsu.bahawatch.util.ImageLoader;
import com.dlsu.bahawatch.views.FloodPhotoView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.Date;
import java.util.Locale;

/**
 * Flood Report Details screen featuring GPS proximity-checked voting, MMDA passability guide,
 * Anti-Fake-News Trust & Authenticity checks, Flag-as-Fake reporting (auto-hides at 3 flags),
 * Share Alert, external Maps directions, and owner Edit/Delete CRUD.
 */
public class ReportDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_ID = "report_id";

    private static final String[] FLAG_REASONS = {
            "No flood at this location",
            "Old or recycled photo",
            "Wrong or exaggerated flood depth",
            "Spam or prank report"
    };

    private int reportId;
    private FloodReport report;

    private FloodPhotoView photo;
    private ImageView ivPhotoReal, ivTrustIcon;
    private MaterialCardView cardTrustShield;
    private TextView tvPhotoTag, tvTrustTitle, tvCheckPhoto, tvCheckWeather, tvFlagWarning,
            tvDepthBadge, tvDepthDesc, tvVehicleGuide,
            tvStreet, tvArea, tvTime, tvReporter, tvDistance,
            tvNote, tvConfirmCount, tvClearCount, tvExpiry, tvVoteHint;
    private View cardNote, layoutOwnerActions;
    private MaterialButton btnConfirm, btnClear, btnFlagFake;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_details);

        reportId = getIntent().getIntExtra(EXTRA_REPORT_ID, -1);
        report = BahaWatchRepository.findReport(reportId);
        if (report == null) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> navigateBack());

        photo = findViewById(R.id.photo);
        ivPhotoReal = findViewById(R.id.iv_photo_real);
        ivTrustIcon = findViewById(R.id.iv_trust_icon);
        cardTrustShield = findViewById(R.id.card_trust_shield);
        tvPhotoTag = findViewById(R.id.tv_photo_tag);
        tvTrustTitle = findViewById(R.id.tv_trust_title);
        tvCheckPhoto = findViewById(R.id.tv_check_photo);
        tvCheckWeather = findViewById(R.id.tv_check_weather);
        tvFlagWarning = findViewById(R.id.tv_flag_warning);
        tvDepthBadge = findViewById(R.id.tv_depth_badge);
        tvDepthDesc = findViewById(R.id.tv_depth_desc);
        tvVehicleGuide = findViewById(R.id.tv_vehicle_guide);
        tvStreet = findViewById(R.id.tv_street);
        tvArea = findViewById(R.id.tv_area);
        tvTime = findViewById(R.id.tv_time);
        tvReporter = findViewById(R.id.tv_reporter);
        tvDistance = findViewById(R.id.tv_distance);
        tvNote = findViewById(R.id.tv_note);
        cardNote = findViewById(R.id.card_note);
        layoutOwnerActions = findViewById(R.id.layout_owner_actions);
        tvConfirmCount = findViewById(R.id.tv_confirm_count);
        tvClearCount = findViewById(R.id.tv_clear_count);
        tvExpiry = findViewById(R.id.tv_expiry);
        tvVoteHint = findViewById(R.id.tv_vote_hint);
        btnConfirm = findViewById(R.id.btn_confirm);
        btnClear = findViewById(R.id.btn_clear);
        btnFlagFake = findViewById(R.id.btn_flag_fake);

        btnConfirm.setOnClickListener(v -> vote(1));
        btnClear.setOnClickListener(v -> vote(-1));
        btnFlagFake.setOnClickListener(v -> startFlagFlow());
        findViewById(R.id.btn_share_report).setOnClickListener(v -> shareReport());
        findViewById(R.id.btn_directions_report).setOnClickListener(v -> openInMaps());
        findViewById(R.id.btn_edit_report).setOnClickListener(v -> showEditDialog());
        findViewById(R.id.btn_delete_report).setOnClickListener(v -> confirmDelete());

        bind();
    }

    private void bind() {
        report = BahaWatchRepository.findReport(reportId);
        if (report == null) {
            finish();
            return;
        }

        int color = Depth.color(this, report.depth);

        if (ImageLoader.hasValidPhoto(report.photoPath)) {
            photo.setVisibility(View.GONE);
            ivPhotoReal.setVisibility(View.VISIBLE);
            ImageLoader.loadInto(ivPhotoReal, report.photoPath, 1080, 720);
            tvPhotoTag.setText(report.liveCameraPhoto ? "Live Camera Proof" : "Gallery Upload");
        } else {
            ivPhotoReal.setVisibility(View.GONE);
            photo.setVisibility(View.VISIBLE);
            photo.setSeed(report.id);
            photo.setDepth(report.depth);
            photo.setCornerRadiusDp(18);
            tvPhotoTag.setText("Flood Level Illustration");
        }

        layoutOwnerActions.setVisibility(report.mine ? View.VISIBLE : View.GONE);
        bindTrustShield();

        tvDepthBadge.setText(Depth.label(report.depth));
        tvDepthBadge.setBackgroundTintList(ColorStateList.valueOf(color));
        tvDepthDesc.setText(Depth.description(report.depth));
        tvVehicleGuide.setText(Depth.vehicleGuide(report.depth));
        tvStreet.setText(report.street);
        tvArea.setText(report.area);

        String clock = DateFormat.getTimeFormat(this).format(new Date(report.postedAt));
        tvTime.setText("Posted " + report.timeAgo() + " · " + clock);
        tvReporter.setText(report.mine ? "Reported by you" : "Reported by " + report.reporterName);

        double km = BahaWatchRepository.distanceFromUserKm(report);
        tvDistance.setText(GeoUtils.formatKm(km) + " from your location");

        if (report.note == null || report.note.isEmpty()) {
            cardNote.setVisibility(View.GONE);
        } else {
            cardNote.setVisibility(View.VISIBLE);
            tvNote.setText(report.note);
        }

        tvConfirmCount.setText(String.valueOf(report.confirmations));
        tvClearCount.setText(String.valueOf(report.clears));
        if (report.isUnconfirmed() || report.isSuppressedAsFakeOrCleared()) {
            tvExpiry.setVisibility(View.VISIBLE);
            tvExpiry.setText(report.expiryText());
        } else {
            tvExpiry.setVisibility(View.GONE);
        }

        bindFlagButton();
        bindVoteState(km);
    }

    private void bindTrustShield() {
        int status = report.getTrustStatus();
        int accent;
        if (status == FloodReport.TRUST_VERIFIED) {
            accent = ContextCompat.getColor(this, R.color.success);
            tvTrustTitle.setText("Verified by Community (" + report.confirmations + " confirms)");
        } else if (status == FloodReport.TRUST_DISPUTED) {
            accent = ContextCompat.getColor(this, R.color.danger);
            tvTrustTitle.setText("Disputed Report · Exercise Caution");
        } else {
            accent = ContextCompat.getColor(this, R.color.warning_fg);
            tvTrustTitle.setText("Unverified · Waiting for Nearby Confirms");
        }
        tvTrustTitle.setTextColor(accent);
        ivTrustIcon.setColorFilter(accent);
        cardTrustShield.setStrokeColor(accent);

        if (report.liveCameraPhoto) {
            tvCheckPhoto.setText("✓ Live camera proof recorded with GPS timestamp");
            tvCheckPhoto.setTextColor(ContextCompat.getColor(this, R.color.success));
        } else {
            tvCheckPhoto.setText("⚠ Gallery or non-live photo — verify with nearby users");
            tvCheckPhoto.setTextColor(ContextCompat.getColor(this, R.color.warning_fg));
        }

        if (report.rainfallAtReportMmH < 0f) {
            tvCheckWeather.setText("• Weather cross-check unavailable while offline");
            tvCheckWeather.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        } else if (report.hasWeatherMismatch()) {
            tvCheckWeather.setText(String.format(Locale.US,
                    "⚠ Dry weather cross-check (%.1f mm/h at submission) — unverified",
                    report.rainfallAtReportMmH));
            tvCheckWeather.setTextColor(ContextCompat.getColor(this, R.color.warning_fg));
        } else {
            tvCheckWeather.setText(String.format(Locale.US,
                    "✓ Weather cross-check: %.1f mm/h rainfall at submission",
                    report.rainfallAtReportMmH));
            tvCheckWeather.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        }

        if (report.flags > 0) {
            tvFlagWarning.setVisibility(View.VISIBLE);
            String reason = report.lastFlagReason.isEmpty() ? "Possible fake report" : report.lastFlagReason;
            tvFlagWarning.setText(String.format(
                    Locale.US,
                    "⚠ Flagged by %d/%d user(s): \"%s\". Reports are auto-hidden at %d flags.",
                    report.flags, FloodReport.AUTO_HIDE_FLAGS, reason, FloodReport.AUTO_HIDE_FLAGS
            ));
        } else {
            tvFlagWarning.setVisibility(View.GONE);
        }
    }

    private void bindFlagButton() {
        if (report.mine) {
            btnFlagFake.setVisibility(View.GONE);
            return;
        }
        btnFlagFake.setVisibility(View.VISIBLE);
        if (report.userFlagged) {
            btnFlagFake.setEnabled(false);
            btnFlagFake.setText("Flagged as Fake (" + report.flags + "/" + FloodReport.AUTO_HIDE_FLAGS + ")");
        } else {
            btnFlagFake.setEnabled(true);
            btnFlagFake.setText("Flag as Fake or Misleading");
        }
    }

    private void startFlagFlow() {
        if (Session.isGuest()) {
            GuestPrompt.show(this, "flag fake or misleading flood reports");
            return;
        }
        if (report.userFlagged) return;

        final int[] selectedIndex = {0};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Report Fake or Misleading Flood")
                .setSingleChoiceItems(FLAG_REASONS, 0, (d, which) -> selectedIndex[0] = which)
                .setPositiveButton("Submit Flag", (d, w) -> {
                    String reason = FLAG_REASONS[selectedIndex[0]];
                    if (BahaWatchRepository.flagReportAsFake(report.id, reason)) {
                        bind();
                        if (report != null && report.isSuppressedAsFakeOrCleared()) {
                            Toast.makeText(this,
                                    "Report reached " + FloodReport.AUTO_HIDE_FLAGS
                                            + " flags and was automatically hidden from the map.",
                                    Toast.LENGTH_LONG).show();
                            finish();
                        } else {
                            Snackbar.make(findViewById(R.id.details_root),
                                    "Flag recorded. Thank you for fighting flood misinformation.",
                                    Snackbar.LENGTH_LONG).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void bindVoteState(double km) {
        int secondary = ContextCompat.getColor(this, R.color.text_secondary);
        int success = ContextCompat.getColor(this, R.color.success);
        int warning = ContextCompat.getColor(this, R.color.warning_fg);

        if (Session.isGuest()) {
            setButtonsEnabled(true);
            tvVoteHint.setTextColor(secondary);
            tvVoteHint.setText("Log in to confirm or dispute reports");
        } else if (report.mine) {
            setButtonsEnabled(false);
            tvVoteHint.setTextColor(secondary);
            tvVoteHint.setText("This is your report. Nearby users will verify it.");
        } else if (report.userVote != 0) {
            setButtonsEnabled(false);
            tvVoteHint.setTextColor(success);
            tvVoteHint.setText(report.userVote > 0
                    ? "You confirmed this area is still flooded"
                    : "You marked this area as cleared");
        } else if (km > GeoUtils.CONFIRM_RADIUS_KM) {
            setButtonsEnabled(false);
            tvVoteHint.setTextColor(warning);
            tvVoteHint.setText("Be within " + GeoUtils.formatKm(GeoUtils.CONFIRM_RADIUS_KM)
                    + " to verify. You're " + GeoUtils.formatKm(km) + " away.");
        } else {
            setButtonsEnabled(true);
            tvVoteHint.setTextColor(success);
            tvVoteHint.setText("✓ GPS proximity check passed (" + GeoUtils.formatKm(km) + " away)");
        }
    }

    private void setButtonsEnabled(boolean enabled) {
        btnConfirm.setEnabled(enabled);
        btnClear.setEnabled(enabled);
        float alpha = enabled ? 1.0f : 0.42f;
        btnConfirm.setAlpha(alpha);
        btnClear.setAlpha(alpha);
    }

    private void navigateBack() {
        if (isTaskRoot()) {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        }
        finish();
    }

    private void vote(int vote) {
        if (Session.isGuest()) {
            GuestPrompt.show(this, "confirm or dispute reports");
            return;
        }
        double km = BahaWatchRepository.distanceFromUserKm(report);
        if (km > GeoUtils.CONFIRM_RADIUS_KM) {
            Snackbar.make(findViewById(R.id.details_root),
                    "Too far away to verify this report.", Snackbar.LENGTH_SHORT).show();
            return;
        }
        if (BahaWatchRepository.voteOnReport(report.id, vote)) {
            bind();
            Snackbar.make(findViewById(R.id.details_root),
                    vote > 0 ? "Thanks! Confirmed as still flooded." : "Thanks! Marked as cleared.",
                    Snackbar.LENGTH_SHORT).show();
        }
    }

    private void shareReport() {
        String shareText = String.format(
                Locale.US,
                "BahaWatch Flood Alert (%s)\n"
                        + "Location: %s, %s\n"
                        + "Depth: %s (%s)\n"
                        + "Passability: %s\n"
                        + "Verified: %d still flooded · %d cleared\n"
                        + "Posted: %s\n"
                        + "Map: https://www.openstreetmap.org/?mlat=%.5f&mlon=%.5f#map=17/%.5f/%.5f",
                report.getTrustLabel(),
                report.street, report.area,
                Depth.label(report.depth), Depth.description(report.depth),
                Depth.vehicleGuide(report.depth),
                report.confirmations, report.clears,
                report.timeAgo(),
                report.latitude, report.longitude, report.latitude, report.longitude
        );
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "BahaWatch Flood Alert: " + report.street);
        intent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(intent, "Share flood alert via"));
    }

    private void openInMaps() {
        String uri = String.format(Locale.US, "geo:%.5f,%.5f?q=%.5f,%.5f(%s)",
                report.latitude, report.longitude,
                report.latitude, report.longitude,
                Uri.encode(report.street + ", " + report.area));
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No external maps app found.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showEditDialog() {
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        TextView lblDepth = new TextView(this);
        lblDepth.setText("Update Flood Depth");
        lblDepth.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        lblDepth.setTextSize(13);
        container.addView(lblDepth);

        RadioGroup rg = new RadioGroup(this);
        for (int d = 0; d < Depth.COUNT; d++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(View.generateViewId());
            rb.setTag(d);
            rb.setText(Depth.label(d) + " — " + Depth.description(d));
            rb.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            rg.addView(rb);
            if (d == report.depth) rg.check(rb.getId());
        }
        container.addView(rg);

        EditText etNote = new EditText(this);
        etNote.setHint("Update additional note (optional)");
        etNote.setText(report.note);
        etNote.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        etNote.setHintTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        container.addView(etNote);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Edit Flood Report")
                .setView(container)
                .setPositiveButton("Save Changes", (d, w) -> {
                    int checkedId = rg.getCheckedRadioButtonId();
                    View checkedBtn = rg.findViewById(checkedId);
                    int newDepth = checkedBtn != null ? (int) checkedBtn.getTag() : report.depth;
                    String newNote = etNote.getText().toString().trim();
                    if (BahaWatchRepository.updateReport(report.id, newDepth, newNote)) {
                        bind();
                        Snackbar.make(findViewById(R.id.details_root),
                                "Report updated.", Snackbar.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete flood report?")
                .setMessage("This will permanently remove your report for " + report.street + ".")
                .setPositiveButton("Delete", (d, w) -> {
                    if (BahaWatchRepository.deleteReport(report.id)) {
                        Toast.makeText(this, "Report deleted.", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
