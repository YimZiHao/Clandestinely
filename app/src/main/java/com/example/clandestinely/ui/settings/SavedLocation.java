package com.example.clandestinely.ui.settings;
public class SavedLocation {
    public String id;   // campus place id, e.g "KK5" (can be null for old entries)
    public String name;
    public double lat;
    public double lng;

    public SavedLocation(String name, double lat, double lng) {
        this.name = name;
        this.lat = lat;
        this.lng = lng;
    }

    public SavedLocation(String id, String name, double lat, double lng) {
        this.id = id;
        this.name = name;
        this.lat = lat;
        this.lng = lng;
    }
}