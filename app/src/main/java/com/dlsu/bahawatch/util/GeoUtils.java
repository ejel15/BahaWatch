package com.dlsu.bahawatch.util;

import java.util.Locale;

/**
 * Geographic utility functions for real-world Haversine distance calculations
 * and default Metro Manila (DLSU Taft Ave) fallback coordinates.
 */
public final class GeoUtils {

    private static final double EARTH_RADIUS_KM = 6371.0;

    /** Default fallback coordinates: De La Salle University, Taft Ave, Malate, Manila. */
    public static final double DEFAULT_LAT = 14.5648;
    public static final double DEFAULT_LNG = 120.9932;
    public static final String DEFAULT_STREET = "Taft Ave near Vito Cruz St";
    public static final String DEFAULT_AREA = "Malate, Manila";

    /** Users must be within 1.5 km of a report to cast a proximity-verified vote. */
    public static final double CONFIRM_RADIUS_KM = 1.5;

    private GeoUtils() { }

    /**
     * Computes great-circle distance in kilometers between two WGS-84 coordinates
     * using the Haversine formula.
     */
    public static double distanceKm(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(radLat1) * Math.cos(radLat2)
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_KM * c;
    }

    /** Formats a distance cleanly as meters (< 1 km) or kilometers. */
    public static String formatKm(double km) {
        if (km < 1.0) {
            long meters = Math.round(km * 1000 / 10.0) * 10;
            return Math.max(10, meters) + " m";
        }
        return String.format(Locale.US, "%.1f km", km);
    }
}
