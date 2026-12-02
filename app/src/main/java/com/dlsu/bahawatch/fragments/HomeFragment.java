package com.dlsu.bahawatch.fragments;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dlsu.bahawatch.MainActivity;
import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.ReportDetailsActivity;
import com.dlsu.bahawatch.adapters.ReportAdapter;
import com.dlsu.bahawatch.data.FilterState;
import com.dlsu.bahawatch.data.MockData;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.views.FloodMapView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Floods tab: View Flood Map, flood alert list, search bar, and Filter Reports.
 */
public class HomeFragment extends Fragment {

    private FloodMapView map;
    private View mapContainer, pinPreview;
    private RecyclerView rvReports;
    private ReportAdapter adapter;
    private ReportAdapter.Holder previewHolder;
    private TextView tvSub, tvEmpty, tvActiveFilters;
    private MaterialButton btnFilter;
    private String query = "";
    private FloodReport previewed; // report shown in the pin preview card, if any

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        map = view.findViewById(R.id.flood_map);
        mapContainer = view.findViewById(R.id.map_container);
        pinPreview = view.findViewById(R.id.pin_preview);
        rvReports = view.findViewById(R.id.rv_reports);
        tvSub = view.findViewById(R.id.tv_home_sub);
        tvEmpty = view.findViewById(R.id.tv_empty);
        tvActiveFilters = view.findViewById(R.id.tv_active_filters);
        btnFilter = view.findViewById(R.id.btn_filter);

        // Weather pill → Weather tab
        ((TextView) view.findViewById(R.id.tv_weather_pill)).setText(
                String.format(Locale.US, "%.0f mm/h", MockData.RAINFALL_MM_H));
        view.findViewById(R.id.card_weather_pill).setOnClickListener(v ->
                ((MainActivity) requireActivity()).selectTab(R.id.nav_weather));

        // List
        adapter = new ReportAdapter(this::openDetails);
        rvReports.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReports.setAdapter(adapter);

        // Map
        buildLegend(view.findViewById(R.id.legend_row));
        map.setSavedPlaces(MockData.getSavedPlaces());
        previewHolder = new ReportAdapter.Holder(pinPreview);
        map.setOnPinClickListener(report -> {
            previewed = report;
            if (report == null) {
                pinPreview.setVisibility(View.GONE);
            } else {
                previewHolder.bind(report);
                pinPreview.setOnClickListener(v -> openDetails(report));
                pinPreview.setVisibility(View.VISIBLE);
            }
        });

        // Map / List toggle
        MaterialButtonToggleGroup toggle = view.findViewById(R.id.toggle_view);
        toggle.check(FilterState.showList ? R.id.btn_view_list : R.id.btn_view_map);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            FilterState.showList = checkedId == R.id.btn_view_list;
            applyViewMode();
        });

        // Search bar
        ((TextView) view.findViewById(R.id.et_search)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                query = s.toString();
                refresh();
            }
        });

        btnFilter.setOnClickListener(v -> showFilterSheet());
        applyViewMode();
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh(); // picks up new reports and votes after coming back from other screens
    }

    private void applyViewMode() {
        mapContainer.setVisibility(FilterState.showList ? View.GONE : View.VISIBLE);
        rvReports.setVisibility(FilterState.showList ? View.VISIBLE : View.GONE);
        refresh();
    }

    private void refresh() {
        if (getView() == null) return;
        List<FloodReport> all = MockData.getActiveReports();
        List<FloodReport> shown = new ArrayList<>();
        for (FloodReport r : all) {
            if (FilterState.matches(r, query)) shown.add(r);
        }

        adapter.submit(shown);
        map.setReports(shown);
        // Keep the pin preview card in sync (hide it if its report was filtered out)
        if (previewed != null && shown.contains(previewed)) {
            previewHolder.bind(previewed);
        } else {
            previewed = null;
            pinPreview.setVisibility(View.GONE);
            map.setSelected(null);
        }

        tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        tvSub.setText("Metro Manila · " + all.size() + " active reports");

        int active = FilterState.activeCount();
        btnFilter.setText(active == 0 ? "Filter" : "Filter · " + active);
        String summary = FilterState.summary();
        tvActiveFilters.setText(summary.isEmpty()
                ? "Showing " + shown.size() + " of " + all.size()
                : "Showing " + shown.size() + " · " + summary);
    }

    private void openDetails(FloodReport report) {
        Intent intent = new Intent(requireContext(), ReportDetailsActivity.class);
        intent.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.id);
        startActivity(intent);
    }

    private void buildLegend(LinearLayout row) {
        float dp = getResources().getDisplayMetrics().density;
        for (int d = 0; d < Depth.COUNT; d++) {
            View dot = new View(requireContext());
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams((int) (9 * dp), (int) (9 * dp));
            dotLp.setMarginStart(d == 0 ? 0 : (int) (10 * dp));
            dot.setLayoutParams(dotLp);
            dot.setBackgroundResource(R.drawable.bg_circle);
            dot.setBackgroundTintList(ColorStateList.valueOf(Depth.color(requireContext(), d)));
            row.addView(dot);

            TextView label = new TextView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginStart((int) (4 * dp));
            label.setLayoutParams(lp);
            label.setText(Depth.label(d).replace("-deep", ""));
            label.setTextSize(11);
            label.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            row.addView(label);
        }
    }

    private void showFilterSheet() {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View v = getLayoutInflater().inflate(R.layout.bottom_sheet_filter, null);
        sheet.setContentView(v);

        Chip[] depthChips = {
                v.findViewById(R.id.chip_ankle), v.findViewById(R.id.chip_knee),
                v.findViewById(R.id.chip_waist), v.findViewById(R.id.chip_impassable)
        };
        ChipGroup recency = v.findViewById(R.id.cg_recency);

        // Load current filters into the chips
        for (int d = 0; d < Depth.COUNT; d++) {
            depthChips[d].setChecked(FilterState.depths[d]);
            depthChips[d].setChipIconResource(R.drawable.bg_circle);
            depthChips[d].setChipIconTint(ColorStateList.valueOf(Depth.color(requireContext(), d)));
            depthChips[d].setChipIconSize(10 * getResources().getDisplayMetrics().density);
            depthChips[d].setChipIconVisible(true);
        }
        if (FilterState.withinMinutes == 60) recency.check(R.id.chip_1h);
        else if (FilterState.withinMinutes == 180) recency.check(R.id.chip_3h);
        else recency.check(R.id.chip_any);

        v.findViewById(R.id.btn_reset).setOnClickListener(b -> {
            for (Chip c : depthChips) c.setChecked(true);
            recency.check(R.id.chip_any);
        });

        v.findViewById(R.id.btn_apply).setOnClickListener(b -> {
            for (int d = 0; d < Depth.COUNT; d++) FilterState.depths[d] = depthChips[d].isChecked();
            int checked = recency.getCheckedChipId();
            if (checked == R.id.chip_1h) FilterState.withinMinutes = 60;
            else if (checked == R.id.chip_3h) FilterState.withinMinutes = 180;
            else FilterState.withinMinutes = 0;
            sheet.dismiss();
            refresh();
        });

        sheet.show();
    }
}
