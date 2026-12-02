package com.dlsu.bahawatch;

import android.app.Application;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.worker.FloodAlertWorker;

import org.osmdroid.config.Configuration;

import java.io.File;
import java.util.concurrent.TimeUnit;

/**
 * Custom Application entry point initializing osmdroid OpenStreetMap tile caching,
 * Room SQLite persistence, user session state, and WorkManager flood alert monitoring.
 */
public class BahaWatchApp extends Application {

    private static final String WORK_NAME = "bahawatch_periodic_flood_alerts";

    @Override
    public void onCreate() {
        super.onCreate();

        // Configure osmdroid user agent and internal tile cache (required by OpenStreetMap)
        Configuration.getInstance().setUserAgentValue(getPackageName());
        File osmdroidBase = new File(getCacheDir(), "osmdroid");
        Configuration.getInstance().setOsmdroidBasePath(osmdroidBase);
        Configuration.getInstance().setOsmdroidTileCache(new File(osmdroidBase, "tiles"));

        // Initialize persistent local auth & Room SQLite repository
        Session.init(this);
        BahaWatchRepository.init(this);

        // Schedule periodic background flood alert checks for saved places
        PeriodicWorkRequest alertWork = new PeriodicWorkRequest.Builder(
                FloodAlertWorker.class, 15, TimeUnit.MINUTES
        ).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                alertWork
        );
    }
}
