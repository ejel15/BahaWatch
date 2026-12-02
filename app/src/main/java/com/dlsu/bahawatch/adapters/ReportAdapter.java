package com.dlsu.bahawatch.adapters;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.util.ImageLoader;
import com.dlsu.bahawatch.views.FloodPhotoView;

import java.util.ArrayList;
import java.util.List;

/** RecyclerView adapter for flood reports (Floods list view, pin preview card, and Profile history). */
public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.Holder> {

    public interface OnReportClickListener {
        void onReportClick(FloodReport report);
    }

    private final List<FloodReport> items = new ArrayList<>();
    private final OnReportClickListener listener;

    public ReportAdapter(OnReportClickListener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void submit(List<FloodReport> reports) {
        items.clear();
        items.addAll(reports);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_report, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        FloodReport report = items.get(position);
        holder.bind(report);
        holder.itemView.setOnClickListener(v -> listener.onReportClick(report));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    /** Reusable ViewHolder also used by HomeFragment's map pin preview card. */
    public static class Holder extends RecyclerView.ViewHolder {
        final FloodPhotoView thumb;
        final ImageView thumbReal;
        final TextView tvStreet, tvArea, tvDepth, tvTrustBadge, tvTime, tvExpiry, tvConfirms;
        final View depthDot;

        public Holder(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.iv_thumb);
            thumbReal = itemView.findViewById(R.id.iv_thumb_real);
            tvStreet = itemView.findViewById(R.id.tv_street);
            tvArea = itemView.findViewById(R.id.tv_area);
            tvDepth = itemView.findViewById(R.id.tv_depth);
            tvTrustBadge = itemView.findViewById(R.id.tv_trust_badge);
            tvTime = itemView.findViewById(R.id.tv_time);
            tvExpiry = itemView.findViewById(R.id.tv_expiry);
            tvConfirms = itemView.findViewById(R.id.tv_confirms);
            depthDot = itemView.findViewById(R.id.v_depth_dot);
        }

        public void bind(FloodReport r) {
            int color = Depth.color(itemView.getContext(), r.depth);

            if (thumbReal != null && ImageLoader.hasValidPhoto(r.photoPath)) {
                thumb.setVisibility(View.GONE);
                thumbReal.setVisibility(View.VISIBLE);
                ImageLoader.loadInto(thumbReal, r.photoPath, 240, 240);
            } else {
                if (thumbReal != null) thumbReal.setVisibility(View.GONE);
                thumb.setVisibility(View.VISIBLE);
                thumb.setSeed(r.id);
                thumb.setDepth(r.depth);
            }

            tvStreet.setText(r.street);
            tvArea.setText(r.mine ? r.area + " · by you" : r.area);
            tvDepth.setText(Depth.label(r.depth));
            tvDepth.setTextColor(color);
            depthDot.setBackgroundTintList(ColorStateList.valueOf(color));

            if (tvTrustBadge != null) {
                tvTrustBadge.setText(r.getTrustLabel());
                int trustStatus = r.getTrustStatus();
                if (trustStatus == FloodReport.TRUST_VERIFIED) {
                    tvTrustBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.success));
                    tvTrustBadge.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(itemView.getContext(), R.color.success_bg)));
                } else if (trustStatus == FloodReport.TRUST_DISPUTED) {
                    tvTrustBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.danger));
                    tvTrustBadge.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(itemView.getContext(), R.color.danger_bg)));
                } else {
                    tvTrustBadge.setTextColor(ContextCompat.getColor(itemView.getContext(), R.color.text_secondary));
                    tvTrustBadge.setBackgroundTintList(ColorStateList.valueOf(
                            ContextCompat.getColor(itemView.getContext(), R.color.surface_raised)));
                }
            }

            tvTime.setText(r.timeAgo());
            tvConfirms.setText("✓ " + r.confirmations);
            if (r.isUnconfirmed() || r.isSuppressedAsFakeOrCleared()) {
                tvExpiry.setVisibility(View.VISIBLE);
                tvExpiry.setText(r.expiryText());
            } else {
                tvExpiry.setVisibility(View.GONE);
            }
        }
    }
}
