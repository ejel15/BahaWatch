package com.dlsu.bahawatch.data.db;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity persisting crowdsourced flood reports with WGS-84 coordinates,
 * photo provenance (live CameraX vs gallery), weather cross-check, and anti-fake-news flag counts.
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

    /** True when captured directly via live CameraX (harder to spoof than gallery uploads). */
    public boolean liveCameraPhoto;

    /** Rainfall (mm/h) recorded by Open-Meteo at submission time for weather cross-checking. */
    public float rainfallAtReportMmH;

    @NonNull
    public String reporterEmail;

    @NonNull
    public String reporterName;

    public int confirmations;
    public int clears;
    public int flags;

    @NonNull
    public String lastFlagReason;

    public FloodReportEntity(@NonNull String street, @NonNull String area,
                             double latitude, double longitude, int depth, long postedAt,
                             @NonNull String note, @Nullable String photoPath,
                             boolean liveCameraPhoto, float rainfallAtReportMmH,
                             @NonNull String reporterEmail, @NonNull String reporterName,
                             int confirmations, int clears, int flags,
                             @NonNull String lastFlagReason) {
        this.street = street;
        this.area = area;
        this.latitude = latitude;
        this.longitude = longitude;
        this.depth = depth;
        this.postedAt = postedAt;
        this.note = note;
        this.photoPath = photoPath;
        this.liveCameraPhoto = liveCameraPhoto;
        this.rainfallAtReportMmH = rainfallAtReportMmH;
        this.reporterEmail = reporterEmail;
        this.reporterName = reporterName;
        this.confirmations = confirmations;
        this.clears = clears;
        this.flags = flags;
        this.lastFlagReason = lastFlagReason;
    }
}
