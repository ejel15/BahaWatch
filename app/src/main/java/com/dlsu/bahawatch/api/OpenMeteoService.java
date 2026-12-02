package com.dlsu.bahawatch.api;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import com.dlsu.bahawatch.model.WeatherData;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * REST client for the Open-Meteo Forecast API (free, open-source, no API key required).
 * Fetches real-time temperature, rainfall (mm/h), humidity, wind speed, rain probability,
 * and a 6-hour rainfall forecast for the user's current coordinates.
 */
public final class OpenMeteoService {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final long CACHE_TTL_MS = 10 * 60 * 1000L; // 10 minutes

    private static WeatherData cachedWeather;

    public interface Callback {
        void onWeatherLoaded(WeatherData data);
    }

    private OpenMeteoService() { }

    @Nullable
    public static WeatherData getCachedWeather() {
        return cachedWeather;
    }

    /**
     * Loads weather for the given coordinates, returning cached data if fresh unless forceRefresh is true.
     */
    public static void fetchWeather(double lat, double lng, String locationLabel,
                                    boolean forceRefresh, Callback callback) {
        if (!forceRefresh && cachedWeather != null
                && (System.currentTimeMillis() - cachedWeather.fetchedAtMillis) < CACHE_TTL_MS) {
            callback.onWeatherLoaded(cachedWeather);
            return;
        }

        EXECUTOR.execute(() -> {
            WeatherData data = fetchSync(lat, lng, locationLabel);
            if (data != null) {
                cachedWeather = data;
            } else if (cachedWeather == null) {
                cachedWeather = WeatherData.offlineFallback(locationLabel);
            }
            final WeatherData result = cachedWeather;
            MAIN.post(() -> callback.onWeatherLoaded(result));
        });
    }

    @Nullable
    private static WeatherData fetchSync(double lat, double lng, String locationLabel) {
        HttpURLConnection conn = null;
        try {
            String urlStr = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast"
                            + "?latitude=%.4f&longitude=%.4f"
                            + "&current=temperature_2m,relative_humidity_2m,rain,precipitation,weather_code,wind_speed_10m"
                            + "&hourly=rain,precipitation_probability"
                            + "&timezone=Asia%%2FManila&forecast_days=2",
                    lat, lng
            );
            conn = (HttpURLConnection) new URL(urlStr).openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(7000);
            conn.setReadTimeout(7000);
            conn.setRequestProperty("User-Agent", "BahaWatch-Android/1.0");

            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                return null;
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }

            JSONObject root = new JSONObject(sb.toString());
            JSONObject current = root.getJSONObject("current");
            int tempC = (int) Math.round(current.optDouble("temperature_2m", 28.0));
            int humidity = (int) Math.round(current.optDouble("relative_humidity_2m", 80.0));
            int windKmh = (int) Math.round(current.optDouble("wind_speed_10m", 12.0));
            float rain = (float) current.optDouble("rain", current.optDouble("precipitation", 0.0));
            int code = current.optInt("weather_code", 0);

            // Parse next 6 hourly slots starting from the next upcoming hour
            JSONObject hourly = root.getJSONObject("hourly");
            JSONArray times = hourly.getJSONArray("time");
            JSONArray rains = hourly.getJSONArray("rain");
            JSONArray probs = hourly.getJSONArray("precipitation_probability");

            SimpleDateFormat isoHour = new SimpleDateFormat("yyyy-MM-dd'T'HH:00", Locale.US);
            SimpleDateFormat labelFmt = new SimpleDateFormat("h a", Locale.US);
            String currentHourPrefix = isoHour.format(new Date());

            int startIdx = 0;
            for (int i = 0; i < times.length(); i++) {
                if (times.getString(i).compareTo(currentHourPrefix) >= 0) {
                    startIdx = i;
                    break;
                }
            }

            int nextHrProb = startIdx < probs.length() ? probs.optInt(startIdx, 0) : 0;
            float[] next6Mm = new float[6];
            String[] next6Labels = new String[6];
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.MINUTE, 0);

            for (int k = 0; k < 6; k++) {
                int idx = startIdx + k + 1;
                if (idx < rains.length()) {
                    next6Mm[k] = (float) rains.optDouble(idx, 0.0);
                    next6Labels[k] = formatIsoHourLabel(times.optString(idx, ""), labelFmt, cal, k + 1);
                } else {
                    cal.add(Calendar.HOUR_OF_DAY, 1);
                    next6Mm[k] = 0f;
                    next6Labels[k] = labelFmt.format(cal.getTime());
                }
            }

            return new WeatherData(
                    tempC, rain, humidity, windKmh, nextHrProb, code,
                    describeWmoCode(code), next6Mm, next6Labels,
                    locationLabel, System.currentTimeMillis(), true
            );
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String formatIsoHourLabel(String iso, SimpleDateFormat labelFmt,
                                             Calendar fallbackCal, int offsetHours) {
        try {
            SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            Date parsed = parser.parse(iso);
            if (parsed != null) return labelFmt.format(parsed);
        } catch (Exception ignored) { }
        Calendar copy = (Calendar) fallbackCal.clone();
        copy.add(Calendar.HOUR_OF_DAY, offsetHours);
        return labelFmt.format(copy.getTime());
    }

    /** Translates WMO weather interpretation codes to concise human-readable conditions. */
    public static String describeWmoCode(int code) {
        if (code == 0) return "Clear sky";
        if (code <= 2) return "Partly cloudy";
        if (code == 3) return "Overcast";
        if (code == 45 || code == 48) return "Foggy";
        if (code >= 51 && code <= 55) return "Drizzle";
        if (code == 61 || code == 80) return "Light rain";
        if (code == 63 || code == 81) return "Moderate rain";
        if (code == 65 || code == 82) return "Heavy rain";
        if (code >= 95) return "Thunderstorm";
        return "Cloudy";
    }
}
