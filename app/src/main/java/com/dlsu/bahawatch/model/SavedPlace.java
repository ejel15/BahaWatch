package com.dlsu.bahawatch.model;

/**
 * A user-monitored location (e.g., Home, School, Office) with real geographic coordinates
 * and a configurable alert radius in kilometers.
 */
public class SavedPlace {

    public final int id;
    public final String userEmail;
    public String name;
    public String address;
    public float radiusKm;
    public boolean alertsOn;
    public double latitude;
    public double longitude;

    public SavedPlace(int id, String userEmail, String name, String address, float radiusKm,
                      boolean alertsOn, double latitude, double longitude) {
        this.id = id;
        this.userEmail = userEmail;
        this.name = name;
        this.address = address;
        this.radiusKm = radiusKm;
        this.alertsOn = alertsOn;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
