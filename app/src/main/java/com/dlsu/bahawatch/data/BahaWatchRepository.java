package com.dlsu.bahawatch.data;

import android.content.Context;

import androidx.annotation.Nullable;

import com.dlsu.bahawatch.data.db.BahaWatchDatabase;
import com.dlsu.bahawatch.data.db.FloodReportDao;
import com.dlsu.bahawatch.data.db.FloodReportEntity;
import com.dlsu.bahawatch.data.db.ReportFlagDao;
import com.dlsu.bahawatch.data.db.ReportFlagEntity;
import com.dlsu.bahawatch.data.db.ReportVoteDao;
import com.dlsu.bahawatch.data.db.ReportVoteEntity;
import com.dlsu.bahawatch.data.db.SavedPlaceDao;
import com.dlsu.bahawatch.data.db.SavedPlaceEntity;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.EvacuationShelter;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.SavedPlace;
import com.dlsu.bahawatch.util.GeoUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Single source of truth for BahaWatch data: manages persistent Room SQLite flood reports,
 * per-user votes, anti-fake-news flags, spam cooldowns, saved places, shelters, and GPS cache.
 */
public final class BahaWatchRepository {

    /** Minimum seconds between consecutive reports from the same user to deter spam trolls. */
    public static final int REPORT_COOLDOWN_SECONDS = 30;

    private static BahaWatchDatabase db;

    // Live GPS cache (defaults to DLSU Manila until a real GPS fix arrives)
    private static double userLat = GeoUtils.DEFAULT_LAT;
    private static double userLng = GeoUtils.DEFAULT_LNG;
    private static String userStreet = GeoUtils.DEFAULT_STREET;
    private static String userArea = GeoUtils.DEFAULT_AREA;
    private static boolean usingLiveGps = false;
    private static float gpsAccuracyMeters = 12f;

    private static final List<EvacuationShelter> SHELTERS = new ArrayList<>();

    static {
        SHELTERS.add(new EvacuationShelter(
                1, "Rizal Memorial Sports Complex",
                "Pablo Ocampo St, Malate, Manila",
                14.5633, 120.9922, "Up to 1,200 evacuees",
                "Covered courts · Medical station · Relief water & power"
        ));
        SHELTERS.add(new EvacuationShelter(
                2, "San Andres Sports Complex",
                "San Andres St cor. Ma. Orosa, Malate, Manila",
                14.5718, 120.9906, "Up to 800 evacuees",
                "Elevated gymnasium · First-aid team · Drinking water"
        ));
        SHELTERS.add(new EvacuationShelter(
                3, "Delpan Evacuation Center",
                "Delpan St, Tondo, Manila",
                14.5975, 120.9648, "Up to 1,500 evacuees",
                "Multi-level shelter · Kitchen · Standby rescue boats"
        ));
        SHELTERS.add(new EvacuationShelter(
                4, "Baseco Evacuation Center",
                "Baseco Compound, Port Area, Manila",
                14.5887, 120.9615, "Up to 1,000 evacuees",
                "Elevated multi-purpose hall · City DRRMO outpost"
        ));
        SHELTERS.add(new EvacuationShelter(
                5, "Amoranto Sports Complex",
                "Roces Ave, Diliman, Quezon City",
                14.6295, 121.0217, "Up to 2,000 evacuees",
                "Covered arena · Rescue dispatch · Relief distribution"
        ));
        SHELTERS.add(new EvacuationShelter(
                6, "UST Plaza Mayor High Ground Hub",
                "España Blvd, Sampaloc, Manila",
                14.6097, 120.9896, "Up to 600 evacuees",
                "Elevated campus buildings · Charging & first aid"
        ));
    }

    private BahaWatchRepository() { }

    /** Initializes Room DB and seeds initial Metro Manila flood reports on first launch. */
    public static void init(Context context) {
        db = BahaWatchDatabase.getInstance(context.getApplicationContext());
        seedInitialReportsIfEmpty();
        ensureDefaultPlacesForCurrentUser();
    }

    private static void seedInitialReportsIfEmpty() {
        FloodReportDao dao = db.floodReportDao();
        if (dao.count() > 0) return;

        long now = System.currentTimeMillis();
        dao.insert(new FloodReportEntity(
                "España Blvd cor. P. Noval St", "Sampaloc, Manila",
                14.6088, 120.9892, Depth.KNEE, now - 25 * 60000L,
                "Jeepneys are passing slowly. Water is rising near the university gates.",
                null, true, 16.4f, "marco.reyes@dlsu.edu.ph", "Marco R.", 6, 0, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "Araneta Ave cor. Quezon Ave", "Quezon City",
                14.6258, 121.0129, Depth.WAIST, now - 15 * 60000L,
                "Several sedans stalled in the gutter lane. Please reroute.",
                null, true, 22.1f, "bea.santos@dlsu.edu.ph", "Bea S.", 9, 0, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "Quezon Blvd Underpass", "Quiapo, Manila",
                14.5993, 120.9841, Depth.IMPASSABLE, now - 48 * 60000L,
                "Underpass is fully submerged. MMDA enforcers are diverting vehicles.",
                null, true, 28.5f, "paolo.garcia@dlsu.edu.ph", "Paolo G.", 11, 1, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "Rizal Ave near Tayuman St", "Santa Cruz, Manila",
                14.6167, 120.9828, Depth.KNEE, now - 70 * 60000L,
                "Northbound lane near LRT Tayuman station has standing floodwater.",
                null, true, 14.2f, "anna.lim@dlsu.edu.ph", "Anna L.", 4, 1, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "Maceda St near España", "Sampaloc, Manila",
                14.6143, 120.9968, Depth.ANKLE, now - 105 * 60000L,
                "Gutter-deep near the public market; still passable to light vehicles.",
                null, false, 8.0f, "jessa.mendoza@dlsu.edu.ph", "Jessa M.", 0, 0, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "G. Tuazon St", "Sampaloc, Manila",
                14.6062, 121.0018, Depth.WAIST, now - 125 * 60000L,
                "Tricycles have suspended trips along the low-lying stretch.",
                null, true, 19.0f, "rico.dizon@dlsu.edu.ph", "Rico D.", 2, 0, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "Taft Ave cor. Vito Cruz St", "Malate, Manila",
                14.5635, 120.9946, Depth.ANKLE, now - 35 * 60000L,
                "Sidewalk beside LRT Vito Cruz is flooded. Main road remains passable.",
                null, true, 12.6f, "carla.villanueva@dlsu.edu.ph", "Carla V.", 3, 0, 0, ""
        ));
        // Unconfirmed suspicious report near DLSU so users can test Flag as Fake / Verify right away
        dao.insert(new FloodReportEntity(
                "Dagonoy St", "Malate, Manila",
                14.5681, 120.9974, Depth.KNEE, now - 85 * 60000L,
                "Water reaching ground-floor storefronts near Singalong.",
                null, false, 0.0f, "noel.torres@dlsu.edu.ph", "Noel T.", 0, 0, 1,
                "No flood at this location"
        ));

        // Sample reports authored by the demo account (visible under Profile > My Report History)
        dao.insert(new FloodReportEntity(
                "Leveriza St", "Malate, Manila",
                14.5612, 120.9901, Depth.KNEE, now - 150 * 60000L,
                "Knee-deep in front of the barangay hall.",
                null, true, 15.0f, Session.DEMO_EMAIL, Session.DEMO_NAME, 0, 0, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "Taft Ave cor. Estrada St", "Malate, Manila",
                14.5666, 120.9924, Depth.ANKLE, now - 195 * 60000L,
                "Passable to jeepneys and SUVs, slow moving traffic.",
                null, true, 11.4f, Session.DEMO_EMAIL, Session.DEMO_NAME, 2, 0, 0, ""
        ));
        dao.insert(new FloodReportEntity(
                "Pablo Ocampo St", "Malate, Manila",
                14.5624, 120.9912, Depth.KNEE, now - 400 * 60000L,
                "Earlier downpour caused pooling near the intersection.",
                null, true, 14.0f, Session.DEMO_EMAIL, Session.DEMO_NAME, 0, 0, 0, ""
        ));
    }

    /** Seeds default Home & School places once for a logged-in user with no saved places yet. */
    public static void ensureDefaultPlacesForCurrentUser() {
        if (db == null || Session.isGuest() || Session.getEmail().isEmpty()) return;
        SavedPlaceDao dao = db.savedPlaceDao();
        String email = Session.getEmail();
        if (dao.countForUser(email) > 0) return;

        dao.insert(new SavedPlaceEntity(
                email, "School", "DLSU Manila, Taft Ave, Malate",
                1.0f, true, 14.5648, 120.9932
        ));
        dao.insert(new SavedPlaceEntity(
                email, "Home", "España Blvd, Sampaloc, Manila",
                1.5f, true, 14.6091, 120.9915
        ));
    }

    // --------------------------------------------------------- User Location Cache

    public static void updateUserLocation(double lat, double lng, String street, String area,
                                          float accuracyMeters, boolean live) {
        userLat = lat;
        userLng = lng;
        if (street != null && !street.trim().isEmpty()) userStreet = street.trim();
        if (area != null && !area.trim().isEmpty()) userArea = area.trim();
        gpsAccuracyMeters = accuracyMeters;
        usingLiveGps = live;
    }

    public static double getUserLat() { return userLat; }
    public static double getUserLng() { return userLng; }
    public static String getUserStreet() { return userStreet; }
    public static String getUserArea() { return userArea; }
    public static boolean isUsingLiveGps() { return usingLiveGps; }
    public static float getGpsAccuracyMeters() { return gpsAccuracyMeters; }

    public static double distanceFromUserKm(FloodReport report) {
        return GeoUtils.distanceKm(userLat, userLng, report.latitude, report.longitude);
    }

    public static double distanceFromUserKm(EvacuationShelter shelter) {
        return GeoUtils.distanceKm(userLat, userLng, shelter.latitude, shelter.longitude);
    }

    // --------------------------------------------------------------- Flood Reports

    /** Returns all non-expired, non-suppressed flood reports ordered newest first. */
    public static List<FloodReport> getActiveReports() {
        List<FloodReportEntity> entities = db.floodReportDao().getAllOrderedNewest();
        Map<Integer, Integer> votes = loadCurrentUserVotes();
        Set<Integer> flaggedIds = loadCurrentUserFlaggedIds();
        List<FloodReport> active = new ArrayList<>();
        for (FloodReportEntity e : entities) {
            FloodReport model = toModel(e, votes.getOrDefault(e.id, 0), flaggedIds.contains(e.id));
            if (!model.isExpired()) {
                active.add(model);
            }
        }
        return active;
    }

    /** Returns all reports created by the currently logged-in user (including expired/hidden). */
    public static List<FloodReport> getMyReports() {
        if (Session.isGuest() || Session.getEmail().isEmpty()) return new ArrayList<>();
        List<FloodReportEntity> entities = db.floodReportDao().getByReporter(Session.getEmail());
        Map<Integer, Integer> votes = loadCurrentUserVotes();
        Set<Integer> flaggedIds = loadCurrentUserFlaggedIds();
        List<FloodReport> result = new ArrayList<>();
        for (FloodReportEntity e : entities) {
            result.add(toModel(e, votes.getOrDefault(e.id, 0), flaggedIds.contains(e.id)));
        }
        return result;
    }

    @Nullable
    public static FloodReport findReport(int id) {
        FloodReportEntity e = db.floodReportDao().findById(id);
        if (e == null) return null;
        int vote = 0;
        boolean flagged = false;
        if (!Session.isGuest() && !Session.getEmail().isEmpty()) {
            ReportVoteEntity v = db.reportVoteDao().findVote(id, Session.getEmail());
            if (v != null) vote = v.vote;
            flagged = db.reportFlagDao().findFlag(id, Session.getEmail()) != null;
        }
        return toModel(e, vote, flagged);
    }

    /**
     * Checks anti-spam rate limiting: returns remaining cooldown seconds (> 0) if the
     * current user posted a report too recently, or 0 when submission is allowed.
     */
    public static long getRemainingCooldownSeconds() {
        if (Session.isGuest() || Session.getEmail().isEmpty()) return 0;
        List<FloodReportEntity> mine = db.floodReportDao().getByReporter(Session.getEmail());
        if (mine.isEmpty()) return 0;
        long elapsedSec = (System.currentTimeMillis() - mine.get(0).postedAt) / 1000L;
        long remaining = REPORT_COOLDOWN_SECONDS - elapsedSec;
        return Math.max(0, remaining);
    }

    /** Inserts a new flood report into Room SQLite with photo provenance and weather snapshot. */
    public static FloodReport submitReport(int depth, String note, @Nullable String photoPath,
                                           boolean liveCameraPhoto, float rainfallAtReportMmH,
                                           double lat, double lng, String street, String area) {
        String reporterEmail = Session.getEmail();
        String reporterName = Session.getName();
        String cleanStreet = (street == null || street.trim().isEmpty()) ? userStreet : street.trim();
        String cleanArea = (area == null || area.trim().isEmpty()) ? userArea : area.trim();

        FloodReportEntity entity = new FloodReportEntity(
                cleanStreet, cleanArea, lat, lng, depth, System.currentTimeMillis(),
                note == null ? "" : note.trim(), photoPath,
                liveCameraPhoto, rainfallAtReportMmH,
                reporterEmail, reporterName, 0, 0, 0, ""
        );
        int newId = (int) db.floodReportDao().insert(entity);
        entity.id = newId;
        return toModel(entity, 0, false);
    }

    /** Updates depth and note for a report owned by the current user. */
    public static boolean updateReport(int reportId, int newDepth, String newNote) {
        FloodReportEntity entity = db.floodReportDao().findById(reportId);
        if (entity == null) return false;
        if (!entity.reporterEmail.equalsIgnoreCase(Session.getEmail())) return false;
        entity.depth = Depth.clamp(newDepth);
        entity.note = newNote == null ? "" : newNote.trim();
        db.floodReportDao().update(entity);
        return true;
    }

    /** Deletes a report owned by the current user, including votes, flags, and photo file. */
    public static boolean deleteReport(int reportId) {
        FloodReportEntity entity = db.floodReportDao().findById(reportId);
        if (entity == null) return false;
        if (!entity.reporterEmail.equalsIgnoreCase(Session.getEmail())) return false;

        if (entity.photoPath != null && !entity.photoPath.isEmpty()) {
            File file = new File(entity.photoPath);
            if (file.exists()) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
        db.reportVoteDao().deleteForReport(reportId);
        db.reportFlagDao().deleteForReport(reportId);
        db.floodReportDao().deleteById(reportId);
        return true;
    }

    /** Records a confirmation (+1) or cleared (-1) vote in Room SQLite. */
    public static boolean voteOnReport(int reportId, int vote) {
        if (Session.isGuest() || Session.getEmail().isEmpty()) return false;
        FloodReportEntity entity = db.floodReportDao().findById(reportId);
        if (entity == null) return false;

        ReportVoteDao voteDao = db.reportVoteDao();
        ReportVoteEntity existing = voteDao.findVote(reportId, Session.getEmail());
        if (existing != null) return false;

        voteDao.upsert(new ReportVoteEntity(reportId, Session.getEmail(), vote, System.currentTimeMillis()));
        if (vote > 0) entity.confirmations++;
        else entity.clears++;
        db.floodReportDao().update(entity);
        return true;
    }

    /**
     * Flags a flood report as fake or misleading. After AUTO_HIDE_FLAGS (3) flags,
     * the report is automatically hidden from the public flood map and list.
     */
    public static boolean flagReportAsFake(int reportId, String reason) {
        if (Session.isGuest() || Session.getEmail().isEmpty()) return false;
        FloodReportEntity entity = db.floodReportDao().findById(reportId);
        if (entity == null) return false;
        if (entity.reporterEmail.equalsIgnoreCase(Session.getEmail())) return false;

        ReportFlagDao flagDao = db.reportFlagDao();
        if (flagDao.findFlag(reportId, Session.getEmail()) != null) return false;

        flagDao.upsert(new ReportFlagEntity(reportId, Session.getEmail(), reason, System.currentTimeMillis()));
        entity.flags++;
        entity.lastFlagReason = reason;
        db.floodReportDao().update(entity);
        return true;
    }

    /** Computes a human-readable credibility tier for the logged-in reporter. */
    public static String getCurrentUserCredibilityBadge() {
        List<FloodReport> mine = getMyReports();
        int totalConfirms = 0;
        int totalFlags = 0;
        for (FloodReport r : mine) {
            totalConfirms += r.confirmations;
            totalFlags += r.flags;
        }
        if (totalFlags >= 2 && totalFlags > totalConfirms) {
            return "Under Review · Verify Reports Carefully";
        }
        if (totalConfirms >= 2 && totalFlags == 0) {
            return "✓ Trusted Community Reporter";
        }
        return "BahaWatch Verified Member";
    }

    // ---------------------------------------------------------------- Saved Places

    public static List<SavedPlace> getSavedPlaces() {
        if (Session.isGuest() || Session.getEmail().isEmpty()) return new ArrayList<>();
        return getSavedPlacesForEmail(Session.getEmail());
    }

    public static List<SavedPlace> getSavedPlacesForEmail(String email) {
        List<SavedPlaceEntity> entities = db.savedPlaceDao().getForUser(email);
        List<SavedPlace> result = new ArrayList<>();
        for (SavedPlaceEntity e : entities) {
            result.add(new SavedPlace(e.id, e.userEmail, e.name, e.address,
                    e.radiusKm, e.alertsOn, e.latitude, e.longitude));
        }
        return result;
    }

    public static SavedPlace addPlace(String name, String address, float radiusKm,
                                      double lat, double lng) {
        SavedPlaceEntity entity = new SavedPlaceEntity(
                Session.getEmail(), name.trim(), address.trim(), radiusKm, true, lat, lng
        );
        int id = (int) db.savedPlaceDao().insert(entity);
        return new SavedPlace(id, entity.userEmail, entity.name, entity.address,
                entity.radiusKm, entity.alertsOn, entity.latitude, entity.longitude);
    }

    public static void updatePlace(SavedPlace place) {
        SavedPlaceEntity entity = db.savedPlaceDao().findById(place.id);
        if (entity == null) return;
        entity.name = place.name;
        entity.address = place.address;
        entity.radiusKm = place.radiusKm;
        entity.alertsOn = place.alertsOn;
        entity.latitude = place.latitude;
        entity.longitude = place.longitude;
        db.savedPlaceDao().update(entity);
    }

    public static void removePlace(SavedPlace place) {
        db.savedPlaceDao().deleteById(place.id);
    }

    public static int countReportsNear(SavedPlace place) {
        int count = 0;
        for (FloodReport r : getActiveReports()) {
            if (distanceKm(place, r) <= place.radiusKm) count++;
        }
        return count;
    }

    @Nullable
    public static FloodReport nearestReportTo(SavedPlace place) {
        FloodReport best = null;
        double bestDist = Double.MAX_VALUE;
        for (FloodReport r : getActiveReports()) {
            double d = distanceKm(place, r);
            if (d < bestDist) {
                bestDist = d;
                best = r;
            }
        }
        return best;
    }

    public static double distanceKm(SavedPlace place, FloodReport report) {
        return GeoUtils.distanceKm(place.latitude, place.longitude, report.latitude, report.longitude);
    }

    // --------------------------------------------------------- Evacuation Shelters

    public static List<EvacuationShelter> getEvacuationShelters() {
        return SHELTERS;
    }

    // --------------------------------------------------------------------- Helpers

    private static Map<Integer, Integer> loadCurrentUserVotes() {
        Map<Integer, Integer> map = new HashMap<>();
        if (Session.isGuest() || Session.getEmail().isEmpty()) return map;
        for (ReportVoteEntity v : db.reportVoteDao().getVotesForUser(Session.getEmail())) {
            map.put(v.reportId, v.vote);
        }
        return map;
    }

    private static Set<Integer> loadCurrentUserFlaggedIds() {
        Set<Integer> set = new HashSet<>();
        if (Session.isGuest() || Session.getEmail().isEmpty()) return set;
        for (ReportFlagEntity f : db.reportFlagDao().getFlagsForUser(Session.getEmail())) {
            set.add(f.reportId);
        }
        return set;
    }

    private static FloodReport toModel(FloodReportEntity e, int userVote, boolean userFlagged) {
        boolean mine = !Session.isGuest()
                && !Session.getEmail().isEmpty()
                && e.reporterEmail.equalsIgnoreCase(Session.getEmail());
        return new FloodReport(
                e.id, e.street, e.area, e.latitude, e.longitude,
                e.depth, e.postedAt, e.note, e.photoPath,
                e.liveCameraPhoto, e.rainfallAtReportMmH,
                e.reporterEmail, e.reporterName, mine,
                e.confirmations, e.clears, e.flags, e.lastFlagReason,
                userVote, userFlagged
        );
    }
}
