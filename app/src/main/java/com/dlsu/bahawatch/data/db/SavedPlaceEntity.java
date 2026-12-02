package com.dlsu.bahawatch.data.db;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Room entity storing user-saved places (Home, School, Office) with alert radii and GPS coordinates.
 */
@Entity(tableName = "saved_places")
public class SavedPlaceEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    public String userEmail;

    @NonNull
    public String name;

    @NonNull
    public String address;

    public float radiusKm;
    public boolean alertsOn;
    public double latitude;
    public double longitude;

    public SavedPlaceEntity(@NonNull String userEmail, @NonNull String name,
                            @NonNull String address, float radiusKm, boolean alertsOn,
                            double latitude, double longitude) {
        this.userEmail = userEmail;
        this.name = name;
        this.address = address;
        this.radiusKm = radiusKm;
        this.alertsOn = alertsOn;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
