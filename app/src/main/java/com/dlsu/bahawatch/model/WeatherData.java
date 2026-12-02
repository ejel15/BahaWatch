package com.dlsu.bahawatch.model;

/**
 * Live weather snapshot returned by the Open-Meteo REST API (with offline fallback support)
 * and mapped to official PAGASA rainfall advisory thresholds.
 */
public class WeatherData {

    public static final int ADVISORY_NONE = 0;
    public static final int ADVISORY_YELLOW = 1;  // 7.5 - 15 mm/h
    public static final int ADVISORY_ORANGE = 2;  // 15 - 30 mm/h
    public static final int ADVISORY_RED = 3;     // > 30 mm/h

    public final int temperatureC;
    public final float rainfallMmH;
    public final int humidityPct;
    public final int windKmh;
    public final int rainChancePct;
    public final int weatherCode;
    public final String condition;
    public final float[] hourlyRainMm;
    public final String[] hourlyLabels;
    public final String locationLabel;
    public final long fetchedAtMillis;
    public final boolean live;

    public WeatherData(int temperatureC, float rainfallMmH, int humidityPct, int windKmh,
                       int rainChancePct, int weatherCode, String condition,
                       float[] hourlyRainMm, String[] hourlyLabels, String locationLabel,
                       long fetchedAtMillis, boolean live) {
        this.temperatureC = temperatureC;
        this.rainfallMmH = rainfallMmH;
        this.humidityPct = humidityPct;
        this.windKmh = windKmh;
        this.rainChancePct = rainChancePct;
        this.weatherCode = weatherCode;
        this.condition = condition;
        this.hourlyRainMm = hourlyRainMm;
        this.hourlyLabels = hourlyLabels;
        this.locationLabel = locationLabel;
        this.fetchedAtMillis = fetchedAtMillis;
        this.live = live;
    }

    /** Computes the PAGASA rainfall warning level from current or peak 6-hour rainfall. */
    public int getAdvisoryLevel() {
        float peak = rainfallMmH;
        if (hourlyRainMm != null) {
            for (float mm : hourlyRainMm) {
                peak = Math.max(peak, mm);
            }
        }
        if (peak >= 30f) return ADVISORY_RED;
        if (peak >= 15f) return ADVISORY_ORANGE;
        if (peak >= 7.5f) return ADVISORY_YELLOW;
        return ADVISORY_NONE;
    }

    public String getAdvisoryTitle() {
        switch (getAdvisoryLevel()) {
            case ADVISORY_RED:
                return "Red Rainfall Warning";
            case ADVISORY_ORANGE:
                return "Orange Rainfall Warning";
            case ADVISORY_YELLOW:
                return "Yellow Rainfall Advisory";
            default:
                return "Normal Rainfall Conditions";
        }
    }

    public String getAdvisoryMessage() {
        switch (getAdvisoryLevel()) {
            case ADVISORY_RED:
                return "Serious flooding is expected in low-lying Metro Manila areas. Evacuate immediately if water rises.";
            case ADVISORY_ORANGE:
                return "Flooding is threatening in low-lying streets. Avoid crossing flooded roads and prepare to evacuate.";
            case ADVISORY_YELLOW:
                return "Flooding is possible in flood-prone areas. Monitor nearby flood reports and road passability.";
            default:
                return "Rainfall is currently below PAGASA warning thresholds (<7.5 mm/h). Stay alert for sudden downpours.";
        }
    }

    /** Fallback snapshot used only when the device is offline before any live fetch completes. */
    public static WeatherData offlineFallback(String locationLabel) {
        return new WeatherData(
                28,
                2.4f,
                84,
                14,
                55,
                61,
                "Light rain (offline cache)",
                new float[]{2.4f, 4.1f, 6.8f, 3.2f, 1.5f, 0.8f},
                new String[]{"+1h", "+2h", "+3h", "+4h", "+5h", "+6h"},
                locationLabel,
                System.currentTimeMillis(),
                false
        );
    }
}
