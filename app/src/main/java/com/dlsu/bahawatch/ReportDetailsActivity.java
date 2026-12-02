package com.dlsu.bahawatch;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.data.MockData;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.util.GuestPrompt;
import com.dlsu.bahawatch.views.FloodPhotoView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.Date;

/**
 * View Report Details + Confirm / Dispute Report.
 * Voting is only allowed when the user is within CONFIRM_RADIUS_KM of the report.
 */
public class ReportDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_ID = "report_id";

    private FloodReport report;

    private FloodPhotoView photo;
    private TextView tvDepthBadge, tvDepthDesc, tvStreet, tvArea, tvTime, tvReporter, tvDistance,
            tvNote, tvConfirmCount, tvClearCount, tvExpiry, tvVoteHint;
    private View cardNote;
    private MaterialButton btnConfirm, btnClear;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_details);

        report = MockData.findReport(getIntent().getIntExtra(EXTRA_REPORT_ID, -1));
        if (report == null) {
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        photo = findViewById(R.id.photo);
        tvDepthBadge = findViewById(R.id.tv_depth_badge);
        tvDepthDesc = findViewById(R.id.tv_depth_desc);
        tvStreet = findViewById(R.id.tv_street);
        tvArea = findViewById(R.id.tv_area);
        tvTime = findViewById(R.id.tv_time);
        tvReporter = findViewById(R.id.tv_reporter);
        tvDistance = findViewById(R.id.tv_distance);
        tvNote = findViewById(R.id.tv_note);
        cardNote = findViewById(R.id.card_note);
        tvConfirmCount = findViewById(R.id.tv_confirm_count);
        tvClearCount = findViewById(R.id.tv_clear_count);
        tvExpiry = findViewById(R.id.tv_expiry);
        tvVoteHint = findViewById(R.id.tv_vote_hint);
        btnConfirm = findViewById(R.id.btn_confirm);
        btnClear = findViewById(R.id.btn_clear);

        btnConfirm.setOnClickListener(v -> vote(1));
        btnClear.setOnClickListener(v -> vote(-1));

        bind();
    }

    private void bind() {
        int color = Depth.color(this, report.depth);

        photo.setSeed(report.id);
        photo.setDepth(report.depth);
        photo.setCornerRadiusDp(18);

        tvDepthBadge.setText(Depth.label(report.depth));
        tvDepthBadge.setBackgroundTintList(ColorStateList.valueOf(color));
        tvDepthDesc.setText(Depth.description(report.depth));
        tvStreet.setText(report.street);
        tvArea.setText(report.area);

        String clock = DateFormat.getTimeFormat(this).format(new Date(report.postedAt));
        tvTime.setText("Posted " + report.timeAgo() + " · " + clock);
        tvReporter.setText(report.mine ? "Reported by you" : "Reported by " + report.reporterName);

        double km = MockData.distanceFromUserKm(report);
        tvDistance.setText(MockData.formatKm(km) + " from your location");

        if (report.note == null || report.note.isEmpty()) {
            cardNote.setVisibility(View.GONE);
        } else {
            cardNote.setVisibility(View.VISIBLE);
            tvNote.setText(report.note);
        }

        tvConfirmCount.setText(String.valueOf(report.confirmations));
        tvClearCount.setText(String.valueOf(report.clears));
        if (report.isUnconfirmed()) {
            tvExpiry.setVisibility(View.VISIBLE);
            tvExpiry.setText(report.expiryText());
        } else {
            tvExpiry.setVisibility(View.GONE);
        }

        bindVoteState(km);
    }

    private void bindVoteState(double km) {
        int secondary = ContextCompat.getColor(this, R.color.text_secondary);
        int success = ContextCompat.getColor(this, R.color.success);
        int warning = ContextCompat.getColor(this, R.color.warning_fg);

        if (Session.isGuest()) {
            setButtonsEnabled(true); // tapping shows the log-in prompt
            tvVoteHint.setTextColor(secondary);
            tvVoteHint.setText("Log in to confirm or dispute reports");
        } else if (report.mine) {
            setButtonsEnabled(false);
            tvVoteHint.setTextColor(secondary);
            tvVoteHint.setText("This is your report. Other users nearby will confirm it.");
        } else if (report.userVote != 0) {
            setButtonsEnabled(false);
            tvVoteHint.setTextColor(success);
            tvVoteHint.setText(report.userVote > 0
                    ? "You confirmed this area is still flooded"
                    : "You marked this area as cleared");
        } else if (km > MockData.CONFIRM_RADIUS_KM) {
            setButtonsEnabled(false);
            tvVoteHint.setTextColor(warning);
            tvVoteHint.setText("You need to be within " + MockData.formatKm(MockData.CONFIRM_RADIUS_KM)
                    + " to confirm. You're " + MockData.formatKm(km) + " away.");
        } else {
            setButtonsEnabled(true);
            tvVoteHint.setTextColor(success);
            tvVoteHint.setText("✓ Location check passed: you're near this report");
        }
    }

    private void setButtonsEnabled(boolean enabled) {
        btnConfirm.setEnabled(enabled);
        btnClear.setEnabled(enabled);
    }

    private void vote(int vote) {
        if (Session.isGuest()) {
            GuestPrompt.show(this, "confirm or dispute reports");
            return;
        }
        // TODO (Firebase + Geolocation): re-check GPS distance, then write the vote
        report.vote(vote);
        bind();
        Snackbar.make(findViewById(R.id.details_root),
                vote > 0 ? "Thanks! You confirmed the flood." : "Thanks! You marked it as cleared.",
                Snackbar.LENGTH_SHORT).show();
    }
}
