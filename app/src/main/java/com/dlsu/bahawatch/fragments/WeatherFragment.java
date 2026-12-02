package com.dlsu.bahawatch.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.SafetyGuideActivity;
import com.dlsu.bahawatch.api.OpenMeteoService;
import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.model.WeatherData;
import com.google.android.material.card.MaterialCardView;

import java.util.Date;
import java.util.Locale;

/**
 * Weather Center tab: displays live Open-Meteo rainfall, temperature, wind, humidity,
 * a 6-hour rainfall bar chart, and dynamic PAGASA-threshold rainfall advisories.
 */
public class WeatherFragment extends Fragment {

    private SwipeRefreshLayout swipeRefresh;
    private View root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_weather, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        root = view;
        swipeRefresh = view.findViewById(R.id.swipe_weather);
        swipeRefresh.setColorSchemeResources(R.color.brand_blue, R.color.brand_teal);
        swipeRefresh.setOnRefreshListener(() -> loadWeather(true));

        view.findViewById(R.id.btn_refresh_weather).setOnClickListener(v -> loadWeather(true));
        view.findViewById(R.id.btn_open_safety_guide).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), SafetyGuideActivity.class)));

        WeatherData cached = OpenMeteoService.getCachedWeather();
        if (cached != null) {
            bindWeather(cached);
        }
        loadWeather(false);
    }

    private void loadWeather(boolean forceRefresh) {
        swipeRefresh.setRefreshing(true);
        OpenMeteoService.fetchWeather(
                BahaWatchRepository.getUserLat(),
                BahaWatchRepository.getUserLng(),
                BahaWatchRepository.getUserArea(),
                forceRefresh,
                data -> {
                    if (!isAdded() || root == null) return;
                    swipeRefresh.setRefreshing(false);
                    bindWeather(data);
                }
        );
    }

    private void bindWeather(WeatherData data) {
        java.text.DateFormat timeFormat = DateFormat.getTimeFormat(requireContext());
        String updated = timeFormat.format(new Date(data.fetchedAtMillis));

        text(R.id.tv_weather_loc, data.locationLabel + " · Updated " + updated);
        text(R.id.tv_weather_source_badge, data.live ? "LIVE · OPEN-METEO API" : "OFFLINE CACHE");
        text(R.id.tv_temp, data.temperatureC + "°");
        text(R.id.tv_condition, data.condition);
        text(R.id.tv_rainfall, String.format(Locale.US, "%.1f mm/h rainfall", data.rainfallMmH));

        bindAdvisoryCard(data, updated);

        LayoutInflater inflater = getLayoutInflater();

        // Weather detail cards
        LinearLayout stats = root.findViewById(R.id.stats_row);
        stats.removeAllViews();
        addStat(inflater, stats, data.humidityPct + "%", "Humidity");
        addStat(inflater, stats, data.windKmh + " km/h", "Wind");
        addStat(inflater, stats, data.rainChancePct + "%", "Rain chance");

        // 6-hour rainfall bars
        LinearLayout hourly = root.findViewById(R.id.hourly_row);
        hourly.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        float max = 1f;
        for (float mm : data.hourlyRainMm) max = Math.max(max, mm);

        for (int i = 0; i < data.hourlyRainMm.length; i++) {
            float mm = data.hourlyRainMm[i];
            View item = inflater.inflate(R.layout.item_hourly, hourly, false);
            ((TextView) item.findViewById(R.id.tv_hour)).setText(data.hourlyLabels[i]);
            ((TextView) item.findViewById(R.id.tv_hour_mm)).setText(String.format(Locale.US, "%.1f mm", mm));

            View bar = item.findViewById(R.id.v_rain_bar);
            ViewGroup.LayoutParams lp = bar.getLayoutParams();
            lp.height = (int) (dp * (8 + 44 * (mm / max)));
            bar.setLayoutParams(lp);
            int colorRes = mm >= 15f ? R.color.danger
                    : (mm >= 7.5f ? R.color.warning : R.color.brand_blue);
            bar.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), colorRes));
            hourly.addView(item);
        }
    }

    private void bindAdvisoryCard(WeatherData data, String updated) {
        MaterialCardView card = root.findViewById(R.id.card_advisory);
        ImageView icon = root.findViewById(R.id.iv_advisory_icon);
        TextView tvTitle = root.findViewById(R.id.tv_advisory_title);
        TextView tvBody = root.findViewById(R.id.tv_advisory_body);
        TextView tvTime = root.findViewById(R.id.tv_advisory_time);

        tvTitle.setText(data.getAdvisoryTitle());
        tvBody.setText(data.getAdvisoryMessage());
        tvTime.setText("Derived from PAGASA rainfall thresholds · " + updated);

        int bgRes;
        int fgRes;
        switch (data.getAdvisoryLevel()) {
            case WeatherData.ADVISORY_RED:
                bgRes = R.color.danger_bg;
                fgRes = R.color.danger;
                break;
            case WeatherData.ADVISORY_ORANGE:
                bgRes = R.color.orange_bg;
                fgRes = R.color.orange_fg;
                break;
            case WeatherData.ADVISORY_YELLOW:
                bgRes = R.color.warning_bg;
                fgRes = R.color.warning_fg;
                break;
            default:
                bgRes = R.color.success_bg;
                fgRes = R.color.success;
                break;
        }

        int fgColor = ContextCompat.getColor(requireContext(), fgRes);
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), bgRes));
        card.setStrokeColor(fgColor);
        tvTitle.setTextColor(fgColor);
        icon.setColorFilter(fgColor);
    }

    private void addStat(LayoutInflater inflater, LinearLayout row, String value, String label) {
        View card = inflater.inflate(R.layout.item_weather_stat, row, false);
        ((TextView) card.findViewById(R.id.tv_stat_value)).setText(value);
        ((TextView) card.findViewById(R.id.tv_stat_label)).setText(label);
        row.addView(card);
    }

    private void text(int id, String value) {
        ((TextView) root.findViewById(id)).setText(value);
    }
}
