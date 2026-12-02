package com.dlsu.bahawatch.api;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.util.GeoUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Location & Geocoding service combining Android's LocationManager + Geocoder
 * with OpenStreetMap Nominatim REST fallback for reliable street lookup on emulators and devices.
 */
public final class LocationService {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public static final class LocationResult {
        public final double latitude;
        public final double longitude;
        public final String street;
        public final String area;
        public final float accuracyMeters;
        public final boolean liveGps;

        public LocationResult(double latitude, double longitude, String street, String area,
                              float accuracyMeters, boolean liveGps) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.street = street;
            this.area = area;
            this.accuracyMeters = accuracyMeters;
            this.liveGps = liveGps;
        }
    }

    public interface LocationCallback {
        void onLocationReady(LocationResult result);
    }

    public interface GeocodeCallback {
        void onGeocoded(double lat, double lng, String resolvedAddress);
    }

    public interface ReverseGeocodeCallback {
        void onResolved(String street, String area);
    }

    /** Reverse-geocodes arbitrary map coordinates into a street & area label asynchronously. */
    public static void reverseGeocodePoint(Context context, double lat, double lng,
                                           ReverseGeocodeCallback callback) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            String[] streetArea = reverseGeocodeSync(app, lat, lng);
            MAIN.post(() -> callback.onResolved(streetArea[0], streetArea[1]));
        });
    }

    private LocationService() { }

    public static boolean hasLocationPermission(Context context) {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Acquires the device's current GPS/network location and reverse-geocodes it into
     * a street + area label. Falls back cleanly to DLSU Manila if GPS is unavailable
     * or if an unconfigured emulator reports default non-Philippines coordinates.
     */
    @SuppressLint("MissingPermission")
    public static void fetchCurrentLocation(Context context, LocationCallback callback) {
        Context app = context.getApplicationContext();
        if (!hasLocationPermission(app)) {
            deliverFallback(callback);
            return;
        }

        LocationManager lm = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            deliverFallback(callback);
            return;
        }

        Location bestLast = getBestLastKnownLocation(lm);
        if (bestLast != null && isInsidePhilippines(bestLast.getLatitude(), bestLast.getLongitude())) {
            resolveAndCache(app, bestLast, callback);
            return;
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            String provider = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    ? LocationManager.GPS_PROVIDER
                    : (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ? LocationManager.NETWORK_PROVIDER : null);

            if (provider != null) {
                CancellationSignal signal = new CancellationSignal();
                MAIN.postDelayed(signal::cancel, 4500);
                try {
                    lm.getCurrentLocation(provider, signal, app.getMainExecutor(), location -> {
                        if (location != null && isInsidePhilippines(location.getLatitude(), location.getLongitude())) {
                            resolveAndCache(app, location, callback);
                        } else {
                            deliverFallback(callback);
                        }
                    });
                    return;
                } catch (Exception ignored) { }
            }
        }

        deliverFallback(callback);
    }

    @SuppressLint("MissingPermission")
    @Nullable
    private static Location getBestLastKnownLocation(LocationManager lm) {
        Location best = null;
        for (String provider : lm.getProviders(true)) {
            try {
                Location loc = lm.getLastKnownLocation(provider);
                if (loc != null && (best == null || loc.getAccuracy() < best.getAccuracy())) {
                    best = loc;
                }
            } catch (Exception ignored) { }
        }
        return best;
    }

    /** Checks if coordinates fall within the Philippine archipelago bounding box. */
    private static boolean isInsidePhilippines(double lat, double lng) {
        return lat >= 4.5 && lat <= 21.5 && lng >= 116.0 && lng <= 127.0;
    }

    private static void resolveAndCache(Context app, Location location, LocationCallback callback) {
        double lat = location.getLatitude();
        double lng = location.getLongitude();
        float acc = location.hasAccuracy() ? location.getAccuracy() : 15f;

        EXECUTOR.execute(() -> {
            String[] streetArea = reverseGeocodeSync(app, lat, lng);
            BahaWatchRepository.updateUserLocation(lat, lng, streetArea[0], streetArea[1], acc, true);
            LocationResult result = new LocationResult(lat, lng, streetArea[0], streetArea[1], acc, true);
            MAIN.post(() -> callback.onLocationReady(result));
        });
    }

    private static void deliverFallback(LocationCallback callback) {
        LocationResult fallback = new LocationResult(
                BahaWatchRepository.getUserLat(),
                BahaWatchRepository.getUserLng(),
                BahaWatchRepository.getUserStreet(),
                BahaWatchRepository.getUserArea(),
                BahaWatchRepository.getGpsAccuracyMeters(),
                BahaWatchRepository.isUsingLiveGps()
        );
        MAIN.post(() -> callback.onLocationReady(fallback));
    }

    /**
     * Forward-geocodes a user-entered address (e.g., "UST España" or "BGC Taguig")
     * using Android Geocoder with OpenStreetMap Nominatim fallback.
     */
    public static void geocodeAddress(Context context, String query, GeocodeCallback callback) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            double lat = BahaWatchRepository.getUserLat();
            double lng = BahaWatchRepository.getUserLng();
            String resolved = query;

            // 1. Try Android Geocoder first
            boolean found = false;
            if (Geocoder.isPresent()) {
                try {
                    Geocoder geocoder = new Geocoder(app, Locale.getDefault());
                    List<Address> matches = geocoder.getFromLocationName(query + ", Metro Manila, Philippines", 1);
                    if (matches != null && !matches.isEmpty()) {
                        Address a = matches.get(0);
                        lat = a.getLatitude();
                        lng = a.getLongitude();
                        if (a.getAddressLine(0) != null) resolved = a.getAddressLine(0);
                        found = true;
                    }
                } catch (Exception ignored) { }
            }

            // 2. Fallback to OpenStreetMap Nominatim search API
            if (!found) {
                double[] nom = nominatimSearchSync(query);
                if (nom != null) {
                    lat = nom[0];
                    lng = nom[1];
                }
            }

            final double fLat = lat;
            final double fLng = lng;
            final String fResolved = resolved;
            MAIN.post(() -> callback.onGeocoded(fLat, fLng, fResolved));
        });
    }

    private static String[] reverseGeocodeSync(Context app, double lat, double lng) {
        // 1. Try built-in Android Geocoder
        if (Geocoder.isPresent()) {
            try {
                Geocoder geocoder = new Geocoder(app, Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address a = addresses.get(0);
                    String street = a.getThoroughfare();
                    if (street == null || street.isEmpty()) street = a.getFeatureName();
                    if (street == null || street.isEmpty()) street = "Current Location";

                    String sub = a.getSubLocality();
                    String city = a.getLocality();
                    String area = buildArea(sub, city);
                    return new String[]{street, area};
                }
            } catch (Exception ignored) { }
        }

        // 2. Fallback to OpenStreetMap Nominatim reverse geocoding
        HttpURLConnection conn = null;
        try {
            String url = String.format(
                    Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?format=json&lat=%.5f&lon=%.5f&zoom=17",
                    lat, lng
            );
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("User-Agent", "BahaWatch-Android/1.0");
            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONObject obj = new JSONObject(sb.toString());
                JSONObject addr = obj.optJSONObject("address");
                if (addr != null) {
                    String road = addr.optString("road", addr.optString("neighbourhood", "Current Location"));
                    String suburb = addr.optString("suburb", addr.optString("quarter", ""));
                    String city = addr.optString("city", addr.optString("town", "Metro Manila"));
                    return new String[]{road, buildArea(suburb, city)};
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }

        return new String[]{GeoUtils.DEFAULT_STREET, GeoUtils.DEFAULT_AREA};
    }

    @Nullable
    private static double[] nominatimSearchSync(String query) {
        HttpURLConnection conn = null;
        try {
            String encoded = URLEncoder.encode(query + ", Philippines", StandardCharsets.UTF_8.name());
            String url = "https://nominatim.openstreetmap.org/search?format=json&limit=1&countrycodes=ph&q=" + encoded;
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.setRequestProperty("User-Agent", "BahaWatch-Android/1.0");
            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                    String line;
                    while ((line = r.readLine()) != null) sb.append(line);
                }
                JSONArray arr = new JSONArray(sb.toString());
                if (arr.length() > 0) {
                    JSONObject first = arr.getJSONObject(0);
                    return new double[]{
                            Double.parseDouble(first.getString("lat")),
                            Double.parseDouble(first.getString("lon"))
                    };
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private static String buildArea(@Nullable String sub, @Nullable String city) {
        if (sub != null && !sub.isEmpty() && city != null && !city.isEmpty()) {
            return sub + ", " + city;
        }
        if (city != null && !city.isEmpty()) return city;
        if (sub != null && !sub.isEmpty()) return sub;
        return "Metro Manila";
    }
}
