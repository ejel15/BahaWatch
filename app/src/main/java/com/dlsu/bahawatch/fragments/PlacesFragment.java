package com.dlsu.bahawatch.fragments;

import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.adapters.PlaceAdapter;
import com.dlsu.bahawatch.api.LocationService;
import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.model.SavedPlace;
import com.dlsu.bahawatch.util.MapMarkerFactory;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polygon;

import java.util.List;
import java.util.Locale;

/**
 * Saved Places tab: lets logged-in users pick places directly on an interactive OpenStreetMap
 * or enter an address to geocode, adjust alert radii with a live radius circle preview,
 * toggle alerts, and delete places stored in Room SQLite.
 */
public class PlacesFragment extends Fragment {

    private PlaceAdapter adapter;
    private TextView tvNoPlaces;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        if (Session.isGuest()) {
            return GuestViews.inflate(this, inflater, container, R.drawable.ic_place,
                    "Log in to save places like your home or school and get alerted when floods are reported nearby.");
        }
        return inflater.inflate(R.layout.fragment_places, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (Session.isGuest()) return;

        tvNoPlaces = view.findViewById(R.id.tv_no_places);
        RecyclerView rv = view.findViewById(R.id.rv_places);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new PlaceAdapter(new PlaceAdapter.Listener() {
            @Override
            public void onPlaceClick(SavedPlace place) {
                showPlaceDialog(place);
            }

            @Override
            public void onAlertsToggled(SavedPlace place, boolean on) {
                place.alertsOn = on;
                BahaWatchRepository.updatePlace(place);
                Snackbar.make(view, (on ? "Alerts on for " : "Alerts off for ") + place.name,
                        Snackbar.LENGTH_SHORT).show();
            }
        });
        rv.setAdapter(adapter);

        view.findViewById(R.id.btn_add_place).setOnClickListener(v -> showPlaceDialog(null));
        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) refresh();
    }

    private void refresh() {
        List<SavedPlace> places = BahaWatchRepository.getSavedPlaces();
        adapter.submit(places);
        tvNoPlaces.setVisibility(places.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Opens dialog with interactive map picker to add or edit/delete a saved place. */
    @SuppressLint("ClickableViewAccessibility")
    private void showPlaceDialog(@Nullable SavedPlace existing) {
        View form = getLayoutInflater().inflate(R.layout.dialog_place, null);
        TextInputLayout tilName = form.findViewById(R.id.til_place_name);
        TextInputEditText etName = form.findViewById(R.id.et_place_name);
        TextInputEditText etAddress = form.findViewById(R.id.et_place_address);
        TextView tvRadius = form.findViewById(R.id.tv_radius_value);
        TextView tvPickerHint = form.findViewById(R.id.tv_picker_hint);
        Slider slider = form.findViewById(R.id.slider_radius);
        ChipGroup types = form.findViewById(R.id.cg_place_type);
        MapView pickerMap = form.findViewById(R.id.map_place_picker);

        final double[] pickedLat = {existing != null ? existing.latitude : BahaWatchRepository.getUserLat()};
        final double[] pickedLng = {existing != null ? existing.longitude : BahaWatchRepository.getUserLng()};
        final boolean[] pickedByMapTap = {false};
        final boolean[] updatingAddressFromMap = {false};
        final String[] initialAddress = {existing != null ? existing.address : ""};

        if (existing != null) {
            etName.setText(existing.name);
            etAddress.setText(existing.address);
            slider.setValue(Math.max(slider.getValueFrom(), Math.min(slider.getValueTo(), existing.radiusKm)));
            types.setVisibility(View.GONE);
        }
        tvRadius.setText(String.format(Locale.US, "%.1f km", slider.getValue()));

        // If the user manually edits the address field, treat it as a typed address to forward-geocode
        etAddress.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (!updatingAddressFromMap[0]) {
                    pickedByMapTap[0] = false;
                }
            }
        });

        // Configure interactive mini OpenStreetMap picker
        pickerMap.setTileSource(TileSourceFactory.MAPNIK);
        pickerMap.setMultiTouchControls(true);
        pickerMap.setBuiltInZoomControls(false);
        pickerMap.getController().setZoom(13.5);
        pickerMap.getController().setCenter(new GeoPoint(pickedLat[0], pickedLng[0]));
        pickerMap.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });

        int brandBlue = ContextCompat.getColor(requireContext(), R.color.brand_blue);
        MapEventsReceiver receiver = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                pickedLat[0] = p.getLatitude();
                pickedLng[0] = p.getLongitude();
                pickedByMapTap[0] = true;
                tvPickerHint.setText(String.format(Locale.US, "Pinned: %.4f, %.4f", pickedLat[0], pickedLng[0]));
                LocationService.reverseGeocodePoint(requireContext(), pickedLat[0], pickedLng[0],
                        (street, area) -> {
                            if (isAdded()) {
                                updatingAddressFromMap[0] = true;
                                etAddress.setText(street + ", " + area);
                                updatingAddressFromMap[0] = false;
                            }
                        });
                redrawPickerOverlay(pickerMap, pickedLat[0], pickedLng[0], slider.getValue(), brandBlue, this);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        };
        redrawPickerOverlay(pickerMap, pickedLat[0], pickedLng[0], slider.getValue(), brandBlue, receiver);

        types.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            if (id == R.id.chip_type_home) etName.setText("Home");
            else if (id == R.id.chip_type_school) etName.setText("School");
            else if (id == R.id.chip_type_work) etName.setText("Office");
        });

        slider.addOnChangeListener((s, value, fromUser) -> {
            tvRadius.setText(String.format(Locale.US, "%.1f km", value));
            redrawPickerOverlay(pickerMap, pickedLat[0], pickedLng[0], value, brandBlue, receiver);
        });

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "Add a Saved Place" : "Edit Saved Place")
                .setView(form)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null);
        if (existing != null) {
            builder.setNeutralButton("Delete", (d, w) -> {
                BahaWatchRepository.removePlace(existing);
                refresh();
                Snackbar.make(requireView(), existing.name + " removed", Snackbar.LENGTH_SHORT).show();
            });
        }

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            pickerMap.onResume();
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(b -> {
                String name = etName.getText() == null ? "" : etName.getText().toString().trim();
                String rawAddress = etAddress.getText() == null ? "" : etAddress.getText().toString().trim();
                if (name.isEmpty()) {
                    tilName.setError("Give this place a name");
                    return;
                }
                String finalAddress = rawAddress.isEmpty() ? BahaWatchRepository.getUserArea() : rawAddress;
                float radius = slider.getValue();

                boolean userTypedNewAddress = !rawAddress.isEmpty()
                        && !rawAddress.equalsIgnoreCase(initialAddress[0])
                        && !pickedByMapTap[0];

                if (userTypedNewAddress) {
                    b.setEnabled(false);
                    LocationService.geocodeAddress(requireContext(), finalAddress, (lat, lng, resolved) -> {
                        if (!isAdded()) return;
                        savePlace(existing, name, finalAddress, radius, lat, lng);
                        dialog.dismiss();
                    });
                } else {
                    savePlace(existing, name, finalAddress, radius, pickedLat[0], pickedLng[0]);
                    dialog.dismiss();
                }
            });
        });
        dialog.setOnDismissListener(d -> {
            pickerMap.onPause();
            pickerMap.onDetach();
        });
        dialog.show();
    }

    private void redrawPickerOverlay(MapView pickerMap, double lat, double lng,
                                     float radiusKm, int brandBlue, MapEventsReceiver receiver) {
        if (!isAdded()) return;
        pickerMap.getOverlays().clear();
        pickerMap.getOverlays().add(new MapEventsOverlay(receiver));

        GeoPoint pt = new GeoPoint(lat, lng);
        Polygon circle = new Polygon(pickerMap);
        circle.setPoints(Polygon.pointsAsCircle(pt, radiusKm * 1000.0));
        circle.getFillPaint().setColor((brandBlue & 0x00FFFFFF) | 0x24000000);
        circle.getOutlinePaint().setColor((brandBlue & 0x00FFFFFF) | 0xCC000000);
        circle.getOutlinePaint().setStrokeWidth(3f);
        circle.setInfoWindow(null);
        circle.setOnClickListener((polygon, mv, eventPos) -> false);
        pickerMap.getOverlays().add(circle);

        Marker pin = new Marker(pickerMap);
        pin.setPosition(pt);
        pin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        pin.setIcon(MapMarkerFactory.floodPin(requireContext(), brandBlue, false));
        pin.setInfoWindow(null);
        pickerMap.getOverlays().add(pin);

        pickerMap.invalidate();
    }

    private void savePlace(@Nullable SavedPlace existing, String name, String address,
                           float radius, double lat, double lng) {
        if (existing == null) {
            BahaWatchRepository.addPlace(name, address, radius, lat, lng);
        } else {
            existing.name = name;
            existing.address = address;
            existing.radiusKm = radius;
            existing.latitude = lat;
            existing.longitude = lng;
            BahaWatchRepository.updatePlace(existing);
        }
        refresh();
        if (getView() != null) {
            Snackbar.make(getView(), name + " pinned on flood map", Snackbar.LENGTH_SHORT).show();
        }
    }
}
