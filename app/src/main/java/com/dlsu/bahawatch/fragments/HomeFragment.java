package com.dlsu.bahawatch.fragments;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dlsu.bahawatch.MainActivity;
import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.ReportDetailsActivity;
import com.dlsu.bahawatch.SafetyGuideActivity;
import com.dlsu.bahawatch.adapters.ReportAdapter;
import com.dlsu.bahawatch.api.LocationService;
import com.dlsu.bahawatch.api.OpenMeteoService;
import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.data.FilterState;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.EvacuationShelter;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.SavedPlace;
import com.dlsu.bahawatch.util.GeoUtils;
import com.dlsu.bahawatch.util.MapMarkerFactory;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Flood Dashboard tab: real interactive OpenStreetMap (osmdroid) with colored depth pins,
 * user GPS dot, saved-place alert radius overlays, toggleable Metro Manila evacuation centers,
 * live Open-Meteo rainfall pill, search bar, depth/recency filters, and list view.
 */
public class HomeFragment extends Fragment {

    private MapView mapView;
    private View mapContainer, pinPreview, shelterPreview;
    private RecyclerView rvReports;
    private ReportAdapter adapter;
    private ReportAdapter.Holder previewHolder;
    private TextView tvSub, tvEmpty, tvActiveFilters, tvWeatherPill, tvWeatherLabel;
    private TextView tvShelterName, tvShelterAddress, tvShelterMeta, tvShelterDist;
    private MaterialButton btnFilter, btnShelterNavigate;
    private Chip chipShelters;

    private String query = "";
    private Integer selectedReportId = null;
    private EvacuationShelter selectedShelter = null;
    private boolean showShelters = true;

    private final ActivityResultLauncher<String[]> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_FINE_LOCATION))
                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_COARSE_LOCATION))) {
                    refreshUserGps(true);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mapView = view.findViewById(R.id.osm_map);
        mapContainer = view.findViewById(R.id.map_container);
        pinPreview = view.findViewById(R.id.pin_preview);
        shelterPreview = view.findViewById(R.id.shelter_preview);
        rvReports = view.findViewById(R.id.rv_reports);
        tvSub = view.findViewById(R.id.tv_home_sub);
        tvEmpty = view.findViewById(R.id.tv_empty);
        tvActiveFilters = view.findViewById(R.id.tv_active_filters);
        tvWeatherPill = view.findViewById(R.id.tv_weather_pill);
        tvWeatherLabel = view.findViewById(R.id.tv_weather_pill_label);
        btnFilter = view.findViewById(R.id.btn_filter);
        chipShelters = view.findViewById(R.id.chip_shelters);

        tvShelterName = view.findViewById(R.id.tv_shelter_name);
        tvShelterAddress = view.findViewById(R.id.tv_shelter_address);
        tvShelterMeta = view.findViewById(R.id.tv_shelter_meta);
        tvShelterDist = view.findViewById(R.id.tv_shelter_dist);
        btnShelterNavigate = view.findViewById(R.id.btn_shelter_navigate);

        // Quick-access Emergency & Safety Guide button
        view.findViewById(R.id.btn_safety_guide).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SafetyGuideActivity.class)));

        // Weather pill -> Weather tab
        view.findViewById(R.id.card_weather_pill).setOnClickListener(v ->
                ((MainActivity) requireActivity()).selectTab(R.id.nav_weather));

        // Report list
        adapter = new ReportAdapter(this::openDetails);
        rvReports.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvReports.setAdapter(adapter);
        previewHolder = new ReportAdapter.Holder(pinPreview);

        // Setup OpenStreetMap
        setupMap(view);

        // Map / List toggle
        MaterialButtonToggleGroup toggle = view.findViewById(R.id.toggle_view);
        toggle.check(FilterState.showList ? R.id.btn_view_list : R.id.btn_view_map);
        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            FilterState.showList = checkedId == R.id.btn_view_list;
            applyViewMode();
        });

        // Shelters filter chip
        chipShelters.setChecked(showShelters);
        chipShelters.setOnCheckedChangeListener((buttonView, isChecked) -> {
            showShelters = isChecked;
            if (!showShelters) {
                selectedShelter = null;
                shelterPreview.setVisibility(View.GONE);
            }
            refresh();
        });

        // Recenter GPS button
        view.findViewById(R.id.btn_my_location).setOnClickListener(v -> {
            if (!LocationService.hasLocationPermission(requireContext())) {
                locationPermissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            } else {
                refreshUserGps(true);
            }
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
        loadWeatherPill();
        refreshUserGps(false);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupMap(View view) {
        buildLegend(view.findViewById(R.id.legend_row));
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);
        mapView.getController().setZoom(13.0);
        // Center on Metro Manila so both Malate (DLSU) and Sampaloc/Quiapo/QC pins are visible
        mapView.getController().setCenter(new GeoPoint(14.5900, 120.9935));

        // Let the user pan/zoom the map freely without the outer NestedScrollView stealing gestures
        mapView.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == android.view.MotionEvent.ACTION_DOWN
                    || action == android.view.MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (action == android.view.MotionEvent.ACTION_UP
                    || action == android.view.MotionEvent.ACTION_CANCEL) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
    }

    private void refreshUserGps(boolean animateToUser) {
        LocationService.fetchCurrentLocation(requireContext(), loc -> {
            if (!isAdded()) return;
            if (animateToUser && mapView != null) {
                mapView.getController().animateTo(new GeoPoint(loc.latitude, loc.longitude), 15.0, 600L);
                String msg = loc.liveGps
                        ? "Centered on live GPS (" + loc.street + ")"
                        : "Centered on Metro Manila (" + loc.street + ")";
                Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
            }
            refresh();
            loadWeatherPill();
        });
    }

    private void loadWeatherPill() {
        OpenMeteoService.fetchWeather(
                BahaWatchRepository.getUserLat(),
                BahaWatchRepository.getUserLng(),
                BahaWatchRepository.getUserArea(),
                false,
                data -> {
                    if (!isAdded() || tvWeatherPill == null) return;
                    tvWeatherPill.setText(String.format(Locale.US, "%.1f mm/h · %d°C",
                            data.rainfallMmH, data.temperatureC));
                    tvWeatherLabel.setText(data.condition + " · " + data.getAdvisoryTitle());
                }
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) mapView.onResume();
        refresh();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) mapView.onPause();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mapView != null) {
            mapView.onDetach();
            mapView = null;
        }
        syncFabVisibility(false);
    }

    private void syncFabVisibility(boolean previewOpen) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).setFabVisible(!previewOpen);
        }
    }

    private void applyViewMode() {
        mapContainer.setVisibility(FilterState.showList ? View.GONE : View.VISIBLE);
        rvReports.setVisibility(FilterState.showList ? View.VISIBLE : View.GONE);
        refresh();
    }

    private void refresh() {
        if (getView() == null) return;
        List<FloodReport> all = BahaWatchRepository.getActiveReports();
        List<FloodReport> shown = new ArrayList<>();
        for (FloodReport r : all) {
            if (FilterState.matches(r, query)) shown.add(r);
        }

        adapter.submit(shown);
        renderMapOverlays(shown);

        // Keep report preview synced
        FloodReport matched = null;
        if (selectedReportId != null) {
            for (FloodReport r : shown) {
                if (r.id == selectedReportId) {
                    matched = r;
                    break;
                }
            }
        }
        if (matched != null) {
            FloodReport finalMatched = matched;
            previewHolder.bind(finalMatched);
            pinPreview.setOnClickListener(v -> openDetails(finalMatched));
            pinPreview.setVisibility(View.VISIBLE);
            shelterPreview.setVisibility(View.GONE);
            syncFabVisibility(true);
        } else {
            selectedReportId = null;
            pinPreview.setVisibility(View.GONE);
            syncFabVisibility(selectedShelter != null && shelterPreview.getVisibility() == View.VISIBLE);
        }

        tvEmpty.setVisibility(shown.isEmpty() && FilterState.showList ? View.VISIBLE : View.GONE);
        String gpsTag = BahaWatchRepository.isUsingLiveGps() ? "Live GPS" : "Metro Manila";
        tvSub.setText(gpsTag + " · " + all.size() + " active reports");

        int active = FilterState.activeCount();
        btnFilter.setText(active == 0 ? "Filter" : "Filter · " + active);
        String summary = FilterState.summary();
        tvActiveFilters.setText(summary.isEmpty()
                ? "Showing " + shown.size() + " of " + all.size() + " reports"
                : "Showing " + shown.size() + " · " + summary);
    }

    private void renderMapOverlays(List<FloodReport> shownReports) {
        if (mapView == null || !isAdded()) return;
        mapView.getOverlays().clear();

        // Tap on empty map dismisses preview cards
        MapEventsOverlay tapOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                if (selectedReportId != null || selectedShelter != null) {
                    selectedReportId = null;
                    selectedShelter = null;
                    pinPreview.setVisibility(View.GONE);
                    shelterPreview.setVisibility(View.GONE);
                    syncFabVisibility(false);
                    renderMapOverlays(shownReports);
                }
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        });
        mapView.getOverlays().add(tapOverlay);

        // 1. Saved Places alert radius circles
        int brandBlue = ContextCompat.getColor(requireContext(), R.color.brand_blue);
        for (SavedPlace place : BahaWatchRepository.getSavedPlaces()) {
            Polygon circle = new Polygon(mapView);
            circle.setPoints(Polygon.pointsAsCircle(
                    new GeoPoint(place.latitude, place.longitude),
                    place.radiusKm * 1000.0
            ));
            circle.getFillPaint().setColor((brandBlue & 0x00FFFFFF) | 0x1E000000);
            circle.getOutlinePaint().setColor((brandBlue & 0x00FFFFFF) | 0xAA000000);
            circle.getOutlinePaint().setStrokeWidth(3f);
            circle.setTitle(place.name + " (" + String.format(Locale.US, "%.1f km", place.radiusKm) + " alert zone)");
            circle.setInfoWindow(null);
            circle.setOnClickListener((polygon, mv, eventPos) -> false);
            mapView.getOverlays().add(circle);
        }

        // 2. Evacuation Shelters (when toggled on)
        if (showShelters) {
            for (EvacuationShelter shelter : BahaWatchRepository.getEvacuationShelters()) {
                Marker m = new Marker(mapView);
                m.setPosition(new GeoPoint(shelter.latitude, shelter.longitude));
                m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
                m.setIcon(MapMarkerFactory.shelterPin(requireContext()));
                m.setTitle(shelter.name);
                m.setInfoWindow(null);
                m.setOnMarkerClickListener((marker, mv) -> {
                    showShelterCard(shelter);
                    return true;
                });
                mapView.getOverlays().add(m);
            }
        }

        // 3. User GPS location marker
        Marker userMarker = new Marker(mapView);
        userMarker.setPosition(new GeoPoint(BahaWatchRepository.getUserLat(), BahaWatchRepository.getUserLng()));
        userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
        userMarker.setIcon(MapMarkerFactory.userLocationDot(requireContext()));
        userMarker.setTitle("Your Location");
        userMarker.setInfoWindow(null);
        mapView.getOverlays().add(userMarker);

        // 4. Flood Report markers (draw selected one last so it sits on top)
        FloodReport selectedOne = null;
        for (FloodReport report : shownReports) {
            if (selectedReportId != null && report.id == selectedReportId) {
                selectedOne = report;
                continue;
            }
            addReportMarker(report, false, shownReports);
        }
        if (selectedOne != null) {
            addReportMarker(selectedOne, true, shownReports);
        }

        mapView.invalidate();
    }

    private void addReportMarker(FloodReport report, boolean isSelected, List<FloodReport> shownReports) {
        Marker m = new Marker(mapView);
        m.setPosition(new GeoPoint(report.latitude, report.longitude));
        m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        m.setIcon(MapMarkerFactory.floodPin(requireContext(), Depth.color(requireContext(), report.depth), isSelected));
        m.setTitle(report.street);
        m.setInfoWindow(null);
        m.setOnMarkerClickListener((marker, mv) -> {
            selectedShelter = null;
            shelterPreview.setVisibility(View.GONE);
            selectedReportId = report.id;
            previewHolder.bind(report);
            pinPreview.setOnClickListener(v -> openDetails(report));
            pinPreview.setVisibility(View.VISIBLE);
            syncFabVisibility(true);
            renderMapOverlays(shownReports);
            return true;
        });
        mapView.getOverlays().add(m);
    }

    private void showShelterCard(EvacuationShelter shelter) {
        selectedReportId = null;
        pinPreview.setVisibility(View.GONE);
        selectedShelter = shelter;

        tvShelterName.setText(shelter.name);
        tvShelterAddress.setText(shelter.address);
        tvShelterMeta.setText(shelter.capacity + " · " + shelter.facilities);
        double distKm = BahaWatchRepository.distanceFromUserKm(shelter);
        tvShelterDist.setText(GeoUtils.formatKm(distKm) + " away");

        btnShelterNavigate.setOnClickListener(v -> {
            String uri = String.format(Locale.US, "geo:%.5f,%.5f?q=%.5f,%.5f(%s)",
                    shelter.latitude, shelter.longitude,
                    shelter.latitude, shelter.longitude,
                    Uri.encode(shelter.name));
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            try {
                startActivity(mapIntent);
            } catch (Exception e) {
                Toast.makeText(requireContext(),
                        "No external maps app installed to launch directions.", Toast.LENGTH_SHORT).show();
            }
        });

        shelterPreview.setVisibility(View.VISIBLE);
        syncFabVisibility(true);
    }

    private void openDetails(FloodReport report) {
        Intent intent = new Intent(requireContext(), ReportDetailsActivity.class);
        intent.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.id);
        startActivity(intent);
    }

    private void buildLegend(LinearLayout row) {
        row.removeAllViews();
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
        com.google.android.material.materialswitch.MaterialSwitch swVerifiedOnly =
                v.findViewById(R.id.sw_verified_only);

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
        swVerifiedOnly.setChecked(FilterState.verifiedOnly);

        v.findViewById(R.id.btn_reset).setOnClickListener(b -> {
            for (Chip c : depthChips) c.setChecked(true);
            recency.check(R.id.chip_any);
            swVerifiedOnly.setChecked(false);
        });

        v.findViewById(R.id.btn_apply).setOnClickListener(b -> {
            for (int d = 0; d < Depth.COUNT; d++) FilterState.depths[d] = depthChips[d].isChecked();
            int checked = recency.getCheckedChipId();
            if (checked == R.id.chip_1h) FilterState.withinMinutes = 60;
            else if (checked == R.id.chip_3h) FilterState.withinMinutes = 180;
            else FilterState.withinMinutes = 0;
            FilterState.verifiedOnly = swVerifiedOnly.isChecked();
            sheet.dismiss();
            refresh();
        });

        sheet.getBehavior().setState(
                com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED);
        sheet.getBehavior().setSkipCollapsed(true);
        sheet.show();
    }
}
