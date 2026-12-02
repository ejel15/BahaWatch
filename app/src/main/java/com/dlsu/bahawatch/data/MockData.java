package com.dlsu.bahawatch.data;

import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.SavedPlace;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Fake data so every screen works without Firebase, GPS, or OpenWeatherMap.
 * When the backend is ready, replace the methods here with Firebase calls —
 * the screens only talk to this class, so they won't need big changes.
 */
public final class MockData {

    /** The prototype map is treated as roughly 10 km wide. */
    public static final float MAP_KM = 10f;
    /** Pretend GPS position: Taft Ave near DLSU Manila. */
    public static final float USER_X = 0.31f;
    public static final float USER_Y = 0.76f;
    public static final String USER_STREET = "Taft Ave near Vito Cruz St";
    public static final String USER_AREA = "Malate, Manila";
    /** Users must be this close to confirm or dispute a report. */
    public static final float CONFIRM_RADIUS_KM = 1f;

    // Pretend OpenWeatherMap values
    public static final int TEMP_C = 26;
    public static final String CONDITION = "Heavy rain";
    public static final float RAINFALL_MM_H = 18.4f;
    public static final int HUMIDITY = 94;
    public static final int WIND_KMH = 22;
    public static final int RAIN_CHANCE = 90;
    public static final float[] HOURLY_RAIN_MM = {16.2f, 12.5f, 9.8f, 6.1f, 3.4f, 1.2f};

    private static final List<FloodReport> REPORTS = new ArrayList<>();
    private static final List<SavedPlace> PLACES = new ArrayList<>();
    private static int nextReportId = 1;
    private static int nextPlaceId = 1;
    private static final Random RANDOM = new Random();

    static {
        seedReports();
        seedPlaces();
    }

    private MockData() { }

    private static void seedReports() {
        add("España Blvd cor. P. Noval St", "Sampaloc, Manila", 0.40f, 0.335f, Depth.KNEE, 25,
                "Jeepneys are still passing slowly. Water is rising near the university gates.",
                6, 0, "Marco R.", false);
        add("Araneta Ave cor. Quezon Ave", "Quezon City", 0.62f, 0.24f, Depth.WAIST, 15,
                "Several cars stalled. Please avoid this stretch.", 9, 0, "Bea S.", false);
        add("Quezon Blvd underpass", "Quiapo, Manila", 0.36f, 0.42f, Depth.IMPASSABLE, 50,
                "Underpass is fully submerged. Enforcers are rerouting vehicles.", 11, 1, "Paolo G.", false);
        add("Rizal Ave near Tayuman St", "Santa Cruz, Manila", 0.32f, 0.30f, Depth.KNEE, 70,
                "", 4, 1, "Anna L.", false);
        add("Maceda St", "Sampaloc, Manila", 0.47f, 0.23f, Depth.ANKLE, 110,
                "Gutter-deep near the market.", 0, 0, "Jessa M.", false);
        add("G. Tuazon St", "Sampaloc, Manila", 0.54f, 0.31f, Depth.WAIST, 130,
                "Tricycles have stopped operating.", 2, 0, "Rico D.", false);
        add("Taft Ave cor. Vito Cruz St", "Malate, Manila", 0.30f, 0.78f, Depth.ANKLE, 40,
                "Sidewalk by the LRT station is flooded. Road is still passable.", 3, 0, "Carla V.", false);
        add("Dagonoy St", "Malate, Manila", 0.36f, 0.80f, Depth.KNEE, 90,
                "Water is entering ground-floor stores.", 0, 0, "Noel T.", false);
        // The current user's own reports (shown under Me > My reports)
        add("Leveriza St", "Malate, Manila", 0.22f, 0.80f, Depth.KNEE, 160,
                "Knee-deep in front of the barangay hall.", 0, 0, null, true);
        add("Taft Ave cor. Estrada St", "Malate, Manila", 0.30f, 0.83f, Depth.ANKLE, 200,
                "", 1, 0, null, true);
        add("Pablo Ocampo St", "Malate, Manila", 0.27f, 0.74f, Depth.KNEE, 400,
                "", 0, 0, null, true); // already expired
    }

    private static void seedPlaces() {
        PLACES.add(new SavedPlace(nextPlaceId++, "Home", "Sampaloc, Manila", 1.0f, true, 0.46f, 0.29f));
        PLACES.add(new SavedPlace(nextPlaceId++, "School", "DLSU Manila, Taft Ave", 0.5f, true, 0.30f, 0.77f));
    }

    private static void add(String street, String area, float x, float y, int depth, int minutesAgo,
                            String note, int confirms, int clears, String reporter, boolean mine) {
        long postedAt = System.currentTimeMillis() - minutesAgo * 60000L;
        REPORTS.add(new FloodReport(nextReportId++, street, area, x, y, depth, postedAt, note,
                confirms, clears, reporter, mine));
    }

    // ---------------------------------------------------------------- reports

    /** Non-expired reports, newest first. */
    public static List<FloodReport> getActiveReports() {
        List<FloodReport> list = new ArrayList<>();
        for (FloodReport r : REPORTS) {
            if (!r.isExpired()) list.add(r);
        }
        sortNewestFirst(list);
        return list;
    }

    /** All of the current user's reports, including expired ones. */
    public static List<FloodReport> getMyReports() {
        List<FloodReport> list = new ArrayList<>();
        for (FloodReport r : REPORTS) {
            if (r.mine) list.add(r);
        }
        sortNewestFirst(list);
        return list;
    }

    public static FloodReport findReport(int id) {
        for (FloodReport r : REPORTS) {
            if (r.id == id) return r;
        }
        return null;
    }

    /** Creates a report at the user's (pretend) current location. */
    public static FloodReport submitReport(int depth, String note) {
        float x = USER_X + (RANDOM.nextFloat() - 0.5f) * 0.02f;
        float y = USER_Y + (RANDOM.nextFloat() - 0.5f) * 0.02f;
        FloodReport r = new FloodReport(nextReportId++, USER_STREET, USER_AREA, x, y, depth,
                System.currentTimeMillis(), note, 0, 0, null, true);
        REPORTS.add(r);
        return r;
    }

    public static double distanceFromUserKm(FloodReport r) {
        return distanceKm(USER_X, USER_Y, r.mapX, r.mapY);
    }

    // ----------------------------------------------------------- saved places

    public static List<SavedPlace> getSavedPlaces() {
        return PLACES;
    }

    public static SavedPlace addPlace(String name, String address, float radiusKm) {
        float x = USER_X + (RANDOM.nextFloat() - 0.5f) * 0.2f;
        float y = USER_Y - RANDOM.nextFloat() * 0.3f;
        SavedPlace p = new SavedPlace(nextPlaceId++, name, address, radiusKm, true, x, y);
        PLACES.add(p);
        return p;
    }

    public static void removePlace(SavedPlace place) {
        PLACES.remove(place);
    }

    public static int countReportsNear(SavedPlace p) {
        int count = 0;
        for (FloodReport r : getActiveReports()) {
            if (distanceKm(p.mapX, p.mapY, r.mapX, r.mapY) <= p.radiusKm) count++;
        }
        return count;
    }

    /** Closest active report to a saved place, or null if there are none. */
    public static FloodReport nearestReportTo(SavedPlace p) {
        FloodReport best = null;
        double bestDist = Double.MAX_VALUE;
        for (FloodReport r : getActiveReports()) {
            double d = distanceKm(p.mapX, p.mapY, r.mapX, r.mapY);
            if (d < bestDist) {
                bestDist = d;
                best = r;
            }
        }
        return best;
    }

    public static double distanceKm(SavedPlace p, FloodReport r) {
        return distanceKm(p.mapX, p.mapY, r.mapX, r.mapY);
    }

    // ---------------------------------------------------------------- helpers

    private static double distanceKm(float x1, float y1, float x2, float y2) {
        return Math.hypot(x2 - x1, y2 - y1) * MAP_KM;
    }

    private static void sortNewestFirst(List<FloodReport> list) {
        Collections.sort(list, (a, b) -> Long.compare(b.postedAt, a.postedAt));
    }

    public static String formatKm(double km) {
        if (km < 1) return Math.round(km * 1000 / 10.0) * 10 + " m";
        return String.format(java.util.Locale.US, "%.1f km", km);
    }
}
