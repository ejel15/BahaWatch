package com.dlsu.bahawatch.data.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;

/**
 * Room entity tracking per-user fake-report flags so each user can flag a report once
 * with an explicit reason (e.g., no flood, recycled photo, exaggerated depth, spam).
 */
@Entity(tableName = "report_flags", primaryKeys = {"reportId", "userEmail"})
public class ReportFlagEntity {

    public int reportId;

    @NonNull
    public String userEmail;

    @NonNull
    public String reason;

    public long flaggedAt;

    public ReportFlagEntity(int reportId, @NonNull String userEmail,
                            @NonNull String reason, long flaggedAt) {
        this.reportId = reportId;
        this.userEmail = userEmail;
        this.reason = reason;
        this.flaggedAt = flaggedAt;
    }
}
