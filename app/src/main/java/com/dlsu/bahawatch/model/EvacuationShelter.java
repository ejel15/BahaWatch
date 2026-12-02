package com.dlsu.bahawatch.model;

/**
 * Curated Metro Manila evacuation shelter / safe zone displayed on the interactive map.
 */
public class EvacuationShelter {

    public final int id;
    public final String name;
    public final String address;
    public final double latitude;
    public final double longitude;
    public final String capacity;
    public final String facilities;

    public EvacuationShelter(int id, String name, String address, double latitude, double longitude,
                             String capacity, String facilities) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.capacity = capacity;
        this.facilities = facilities;
    }
}
