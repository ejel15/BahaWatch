package com.dlsu.bahawatch.data.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity persisting crowdsourced flood reports with real WGS-84 coordinates and photo paths.
 */
@Entity(tableName = "flood_reports")
public class FloodReportEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String street;

    @NonNull
    public String area;

    public double latitude;
    public double longitude;
    public int depth;
    public long postedAt;

    @NonNull
    public String note;

    @Nullable
    public String photoPath;

    @NonNull
    public String reporterEmail;

    @NonNull
    public String reporterName;

    public int confirmations;
    public int clears;

    public FloodReportEntity(@NonNull String street, @NonNull String area,
                             double latitude, double longitude, int depth, long postedAt,
                             @NonNull String note, @Nullable String photoPath,
                             @NonNull String reporterEmail, @NonNull String reporterName,
                             int confirmations, int clears) {
        this.street = street;
        this.area = area;
        this.latitude = latitude;
        this.longitude = longitude;
        this.depth = depth;
        this.postedAt = postedAt;
        this.note = note;
        this.photoPath = photoPath;
        this.reporterEmail = reporterEmail;
        this.reporterName = reporterName;
        this.confirmations = confirmations;
        this.clears = clears;
    }
}
