package com.dlsu.bahawatch.adapters;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.model.SavedPlace;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** RecyclerView adapter displaying saved places with live nearby flood count and alert switches. */
public class PlaceAdapter extends RecyclerView.Adapter<PlaceAdapter.Holder> {

    public interface Listener {
        void onPlaceClick(SavedPlace place);
        void onAlertsToggled(SavedPlace place, boolean on);
    }

    private final List<SavedPlace> places = new ArrayList<>();
    private final Listener listener;

    public PlaceAdapter(Listener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<SavedPlace> updated) {
        places.clear();
        places.addAll(updated);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_place, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        SavedPlace p = places.get(position);
        h.tvName.setText(p.name);
        h.tvAddress.setText(p.address);
        h.tvRadius.setText(String.format(Locale.US, "Alert radius: %.1f km", p.radiusKm));

        String lower = p.name.toLowerCase(Locale.ROOT);
        h.icon.setImageResource(lower.contains("home") ? R.drawable.ic_home : R.drawable.ic_place);

        int nearby = BahaWatchRepository.countReportsNear(p);
        if (nearby == 0) {
            h.tvNearby.setText("No active floods nearby");
            h.tvNearby.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.success));
        } else {
            h.tvNearby.setText(nearby + (nearby == 1 ? " active flood report nearby" : " active flood reports nearby"));
            h.tvNearby.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.depth_waist));
        }

        h.swAlerts.setOnCheckedChangeListener(null);
        h.swAlerts.setChecked(p.alertsOn);
        h.swAlerts.setOnCheckedChangeListener((b, checked) -> listener.onAlertsToggled(p, checked));
        h.itemView.setOnClickListener(v -> listener.onPlaceClick(p));
    }

    @Override
    public int getItemCount() {
        return places.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvName, tvAddress, tvRadius, tvNearby;
        final ImageView icon;
        final MaterialSwitch swAlerts;

        Holder(@NonNull View v) {
            super(v);
            tvName = v.findViewById(R.id.tv_place_name);
            tvAddress = v.findViewById(R.id.tv_place_address);
            tvRadius = v.findViewById(R.id.tv_place_radius);
            tvNearby = v.findViewById(R.id.tv_place_nearby);
            icon = v.findViewById(R.id.iv_place_icon);
            swAlerts = v.findViewById(R.id.sw_alerts);
        }
    }
}
