package com.dlsu.bahawatch.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.ReportDetailsActivity;
import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.SavedPlace;

import java.util.List;

/**
 * Manages high-priority flood alert notifications for saved places.
 * Triggered immediately when a new report falls inside a monitored radius
 * and periodically via WorkManager (FloodAlertWorker).
 */
public final class AlertNotifier {

    public static final String CHANNEL_ID = "flood_alerts";
    private static final String PREFS_NOTIFIED = "bahawatch_notified_alerts";

    private AlertNotifier() { }

    public static boolean hasPermission(Context context) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Flood Alerts", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Alerts when active floods are reported near your saved places");
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) manager.createNotificationChannel(channel);
    }

    /** Posts a deep-linked notification opening ReportDetailsActivity for the given report. */
    @SuppressLint("MissingPermission")
    public static void show(Context context, FloodReport report, SavedPlace place) {
        if (!hasPermission(context)) return;
        createChannel(context);

        Intent intent = new Intent(context, ReportDetailsActivity.class);
        intent.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.id);
        PendingIntent pending = PendingIntent.getActivity(context, report.id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String distance = GeoUtils.formatKm(BahaWatchRepository.distanceKm(place, report));
        String title = Depth.label(report.depth) + " flood near " + place.name;
        String body = report.street + ", " + report.area + " · " + distance + " from " + place.name
                + ". " + Depth.vehicleGuide(report.depth);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_water_drop)
                .setColor(Depth.color(context, report.depth))
                .setContentTitle(title)
                .setContentText(report.street + " · " + distance + " away")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending);

        NotificationManagerCompat.from(context).notify(report.id * 100 + place.id, builder.build());
    }

    /** Checks whether a newly submitted report falls within any alert-enabled saved place. */
    public static void checkAndNotifyForReport(Context context, FloodReport report) {
        if (Session.isGuest() || !hasPermission(context)) return;
        for (SavedPlace place : BahaWatchRepository.getSavedPlaces()) {
            if (!place.alertsOn) continue;
            if (BahaWatchRepository.distanceKm(place, report) <= place.radiusKm) {
                show(context, report, place);
                markNotified(context, report.id, place.id);
            }
        }
    }

    /**
     * Scans all active flood reports against all alert-enabled saved places and fires
     * notifications for any nearby report not yet alerted for that place.
     */
    public static int checkAllSavedPlaces(Context context) {
        if (Session.isGuest() || !hasPermission(context)) return 0;
        List<SavedPlace> places = BahaWatchRepository.getSavedPlaces();
        List<FloodReport> active = BahaWatchRepository.getActiveReports();
        int sent = 0;

        for (SavedPlace place : places) {
            if (!place.alertsOn) continue;
            for (FloodReport report : active) {
                if (BahaWatchRepository.distanceKm(place, report) <= place.radiusKm
                        && !wasNotified(context, report.id, place.id)) {
                    show(context, report, place);
                    markNotified(context, report.id, place.id);
                    sent++;
                    break; // at most one alert per place per check cycle
                }
            }
        }
        return sent;
    }

    private static boolean wasNotified(Context context, int reportId, int placeId) {
        SharedPreferences sp = context.getSharedPreferences(PREFS_NOTIFIED, Context.MODE_PRIVATE);
        return sp.getBoolean(reportId + "_" + placeId, false);
    }

    private static void markNotified(Context context, int reportId, int placeId) {
        SharedPreferences sp = context.getSharedPreferences(PREFS_NOTIFIED, Context.MODE_PRIVATE);
        sp.edit().putBoolean(reportId + "_" + placeId, true).apply();
    }
}
