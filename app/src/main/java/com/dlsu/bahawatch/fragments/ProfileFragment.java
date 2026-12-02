package com.dlsu.bahawatch.fragments;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.ReportDetailsActivity;
import com.dlsu.bahawatch.adapters.ReportAdapter;
import com.dlsu.bahawatch.data.MockData;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.SavedPlace;
import com.dlsu.bahawatch.util.AlertNotifier;
import com.dlsu.bahawatch.util.GuestPrompt;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/** Me tab: account info, My Reports history, alert preview, log out. */
public class ProfileFragment extends Fragment {

    private ReportAdapter adapter;
    private View root;

    // Asks for the notification permission on Android 13+
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) sendPreviewAlert();
                else Toast.makeText(requireContext(),
                        "Notifications are off. Enable them in Settings to get flood alerts.",
                        Toast.LENGTH_LONG).show();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        if (Session.isGuest()) {
            return GuestViews.inflate(this, inflater, container, R.drawable.ic_person,
                    "Log in to post reports, track how many people confirmed them, and get flood alerts.");
        }
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (Session.isGuest()) return;
        root = view;

        ((TextView) view.findViewById(R.id.tv_avatar)).setText(Session.getInitials());
        ((TextView) view.findViewById(R.id.tv_name)).setText(Session.getName());
        ((TextView) view.findViewById(R.id.tv_email)).setText(Session.getEmail());

        RecyclerView rv = view.findViewById(R.id.rv_my_reports);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ReportAdapter(report -> {
            Intent intent = new Intent(requireContext(), ReportDetailsActivity.class);
            intent.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.id);
            startActivity(intent);
        });
        rv.setAdapter(adapter);

        view.findViewById(R.id.btn_test_alert).setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= 33 && !AlertNotifier.hasPermission(requireContext())) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
            } else {
                sendPreviewAlert();
            }
        });

        view.findViewById(R.id.btn_logout).setOnClickListener(v ->
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Log out?")
                        .setMessage("You can still view the flood map as a guest.")
                        .setPositiveButton("Log out", (d, w) -> {
                            // TODO (Firebase): FirebaseAuth.getInstance().signOut()
                            Session.logOut();
                            GuestPrompt.goToLogin(requireActivity());
                        })
                        .setNegativeButton("Cancel", null)
                        .show());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (root != null) bindStats();
    }

    private void bindStats() {
        List<FloodReport> mine = MockData.getMyReports();
        int confirms = 0;
        for (FloodReport r : mine) confirms += r.confirmations;

        ((TextView) root.findViewById(R.id.tv_stat_reports)).setText(String.valueOf(mine.size()));
        ((TextView) root.findViewById(R.id.tv_stat_confirms)).setText(String.valueOf(confirms));
        ((TextView) root.findViewById(R.id.tv_stat_places)).setText(
                String.valueOf(MockData.getSavedPlaces().size()));

        adapter.submit(mine);
        root.findViewById(R.id.tv_no_reports).setVisibility(mine.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Picks the first saved place with alerts on and notifies about the closest report. */
    private void sendPreviewAlert() {
        for (SavedPlace place : MockData.getSavedPlaces()) {
            if (!place.alertsOn) continue;
            FloodReport nearest = MockData.nearestReportTo(place);
            if (nearest != null) {
                AlertNotifier.show(requireContext(), nearest, place);
                Toast.makeText(requireContext(), "Alert sent. Check your notifications.", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        Toast.makeText(requireContext(),
                "Turn on alerts for at least one saved place first.", Toast.LENGTH_LONG).show();
    }
}
