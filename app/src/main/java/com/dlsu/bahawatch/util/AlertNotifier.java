package com.dlsu.bahawatch.util;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.dlsu.bahawatch.R;
import com.dlsu.bahawatch.ReportDetailsActivity;
import com.dlsu.bahawatch.data.MockData;
import com.dlsu.bahawatch.model.Depth;
import com.dlsu.bahawatch.model.FloodReport;
import com.dlsu.bahawatch.model.SavedPlace;

/**
 * Shows a local "flood near your saved place" notification.
 * In the final app, Firebase Cloud Messaging would trigger this from the server.
 */
public final class AlertNotifier {

    public static final String CHANNEL_ID = "flood_alerts";

    private AlertNotifier() { }

    public static boolean hasPermission(Context context) {
        if (Build.VERSION.SDK_INT < 33) return true;
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private static void createChannel(Context context) {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, "Flood alerts", NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("New flood reports near your saved places");
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) manager.createNotificationChannel(channel);
    }

    @SuppressLint("MissingPermission") // checked with hasPermission() before calling
    public static void show(Context context, FloodReport report, SavedPlace place) {
        if (!hasPermission(context)) return;
        createChannel(context);

        Intent intent = new Intent(context, ReportDetailsActivity.class);
        intent.putExtra(ReportDetailsActivity.EXTRA_REPORT_ID, report.id);
        PendingIntent pending = PendingIntent.getActivity(context, report.id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String distance = MockData.formatKm(MockData.distanceKm(place, report));
        String title = Depth.label(report.depth) + " flood near " + place.name;
        String body = report.street + ", " + report.area + " · " + distance + " from " + place.name
                + ". Tap to see the photo and details.";

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_water_drop)
                .setColor(Depth.color(context, report.depth))
                .setContentTitle(title)
                .setContentText(report.street + " · " + distance + " away")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pending);

        NotificationManagerCompat.from(context).notify(report.id, builder.build());
    }
}
