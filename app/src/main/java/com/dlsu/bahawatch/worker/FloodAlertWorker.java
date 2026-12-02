package com.dlsu.bahawatch.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.dlsu.bahawatch.data.BahaWatchRepository;
import com.dlsu.bahawatch.data.Session;
import com.dlsu.bahawatch.util.AlertNotifier;

/**
 * Periodic WorkManager task that cross-checks active flood reports in Room SQLite
 * against the logged-in user's alert-enabled saved places and posts Android notifications.
 */
public class FloodAlertWorker extends Worker {

    public FloodAlertWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context app = getApplicationContext();
        Session.init(app);
        BahaWatchRepository.init(app);
        AlertNotifier.checkAllSavedPlaces(app);
        return Result.success();
    }
}
