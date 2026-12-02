package com.dlsu.bahawatch.fragments;

import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.data.MockData;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * View Weather: current rainfall and advisories for the user's area.
 * TODO (OpenWeatherMap): call the current weather + forecast endpoints and fill these views.
 */
public class WeatherFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_weather, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        java.text.DateFormat timeFormat = DateFormat.getTimeFormat(requireContext());
        String now = timeFormat.format(new Date());

        text(view, R.id.tv_weather_loc, MockData.USER_AREA + " · Updated " + now);
        text(view, R.id.tv_advisory_time, "Issued by PAGASA · sample advisory");
        text(view, R.id.tv_temp, MockData.TEMP_C + "°");
        text(view, R.id.tv_condition, MockData.CONDITION);
        text(view, R.id.tv_rainfall, String.format(Locale.US, "%.1f mm/h rainfall", MockData.RAINFALL_MM_H));

        LayoutInflater inflater = getLayoutInflater();

        // Small stat cards
        LinearLayout stats = view.findViewById(R.id.stats_row);
        addStat(inflater, stats, MockData.HUMIDITY + "%", "Humidity");
        addStat(inflater, stats, MockData.WIND_KMH + " km/h", "Wind");
        addStat(inflater, stats, MockData.RAIN_CHANCE + "%", "Rain next hr");

        // Hourly rainfall bars
        LinearLayout hourly = view.findViewById(R.id.hourly_row);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.MINUTE, 0);
        float dp = getResources().getDisplayMetrics().density;
        float max = 0;
        for (float mm : MockData.HOURLY_RAIN_MM) max = Math.max(max, mm);

        for (float mm : MockData.HOURLY_RAIN_MM) {
            cal.add(Calendar.HOUR_OF_DAY, 1);
            View item = inflater.inflate(R.layout.item_hourly, hourly, false);
            ((TextView) item.findViewById(R.id.tv_hour)).setText(timeFormat.format(cal.getTime()));
            ((TextView) item.findViewById(R.id.tv_hour_mm)).setText(String.format(Locale.US, "%.1f mm", mm));

            View bar = item.findViewById(R.id.v_rain_bar);
            ViewGroup.LayoutParams lp = bar.getLayoutParams();
            lp.height = (int) (dp * (8 + 40 * (mm / max)));
            bar.setLayoutParams(lp);
            int color = mm >= 7.5f ? R.color.brand_blue : R.color.map_water; // heavier rain = darker
            bar.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), color));
            hourly.addView(item);
        }
    }

    private void addStat(LayoutInflater inflater, LinearLayout row, String value, String label) {
        View card = inflater.inflate(R.layout.item_weather_stat, row, false);
        ((TextView) card.findViewById(R.id.tv_stat_value)).setText(value);
        ((TextView) card.findViewById(R.id.tv_stat_label)).setText(label);
        row.addView(card);
    }

    private static void text(View root, int id, String value) {
        ((TextView) root.findViewById(id)).setText(value);
    }
}
