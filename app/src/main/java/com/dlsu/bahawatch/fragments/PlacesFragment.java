package com.dlsu.bahawatch.fragments;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.adapters.PlaceAdapter;
import com.dlsu.bahawatch.api.LocationService;
import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.model.SavedPlace;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;
import java.util.Locale;

/**
 * Saved Places tab: lets logged-in users add, geocode, edit, toggle alerts, and delete
 * monitored locations stored in Room SQLite.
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

    /** Opens dialog to add a new geocoded saved place or edit/delete an existing one. */
    private void showPlaceDialog(@Nullable SavedPlace existing) {
        View form = getLayoutInflater().inflate(R.layout.dialog_place, null);
        TextInputLayout tilName = form.findViewById(R.id.til_place_name);
        TextInputEditText etName = form.findViewById(R.id.et_place_name);
        TextInputEditText etAddress = form.findViewById(R.id.et_place_address);
        TextView tvRadius = form.findViewById(R.id.tv_radius_value);
        Slider slider = form.findViewById(R.id.slider_radius);
        ChipGroup types = form.findViewById(R.id.cg_place_type);

        types.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            if (id == R.id.chip_type_home) etName.setText("Home");
            else if (id == R.id.chip_type_school) etName.setText("School");
            else if (id == R.id.chip_type_work) etName.setText("Office");
        });

        slider.addOnChangeListener((s, value, fromUser) ->
                tvRadius.setText(String.format(Locale.US, "%.1f km", value)));

        if (existing != null) {
            etName.setText(existing.name);
            etAddress.setText(existing.address);
            slider.setValue(Math.max(slider.getValueFrom(), Math.min(slider.getValueTo(), existing.radiusKm)));
            types.setVisibility(View.GONE);
        }
        tvRadius.setText(String.format(Locale.US, "%.1f km", slider.getValue()));

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "Add a place" : "Edit place")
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
        dialog.setOnShowListener(d -> dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(b -> {
            String name = etName.getText() == null ? "" : etName.getText().toString().trim();
            String rawAddress = etAddress.getText() == null ? "" : etAddress.getText().toString().trim();
            if (name.isEmpty()) {
                tilName.setError("Give this place a name");
                return;
            }
            String finalAddress = rawAddress.isEmpty() ? BahaWatchRepository.getUserArea() : rawAddress;
            float radius = slider.getValue();

            b.setEnabled(false);
            LocationService.geocodeAddress(requireContext(), finalAddress, (lat, lng, resolved) -> {
                if (!isAdded()) return;
                if (existing == null) {
                    BahaWatchRepository.addPlace(name, finalAddress, radius, lat, lng);
                } else {
                    existing.name = name;
                    existing.address = finalAddress;
                    existing.radiusKm = radius;
                    existing.latitude = lat;
                    existing.longitude = lng;
                    BahaWatchRepository.updatePlace(existing);
                }
                refresh();
                dialog.dismiss();
                if (getView() != null) {
                    Snackbar.make(getView(), name + " pinned on map", Snackbar.LENGTH_SHORT).show();
                }
            });
        }));
        dialog.show();
    }
}
