package com.dlsu.bahawatch.model;

/** A place the user visits often (home, school, office) with an alert radius. */
public class SavedPlace {

    public final int id;
    public String name;
    public String address;
    public float radiusKm;
    public boolean alertsOn;
    public final float mapX;
    public final float mapY;

    public SavedPlace(int id, String name, String address, float radiusKm, boolean alertsOn,
                      float mapX, float mapY) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.radiusKm = radiusKm;
        this.alertsOn = alertsOn;
        this.mapX = mapX;
        this.mapY = mapY;
    }
}
