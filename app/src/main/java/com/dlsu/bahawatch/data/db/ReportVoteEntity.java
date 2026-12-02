package com.dlsu.bahawatch.data.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;

/**
 * Room entity tracking per-user votes (+1 = still flooded, -1 = cleared) so each user
 * can vote once per flood report and votes persist across app sessions.
 */
@Entity(tableName = "report_votes", primaryKeys = {"reportId", "userEmail"})
public class ReportVoteEntity {

    public int reportId;

    @NonNull
    public String userEmail;

    /** +1 for "Still Flooded", -1 for "Cleared". */
    public int vote;

    public long votedAt;

    public ReportVoteEntity(int reportId, @NonNull String userEmail, int vote, long votedAt) {
        this.reportId = reportId;
        this.userEmail = userEmail;
        this.vote = vote;
        this.votedAt = votedAt;
    }
}
