package com.example.footprint.data.model;

public class ChallengeLocation {

    public final String placeName;
    public final String address;
    public final double latitude;
    public final double longitude;
    public final int radiusMeters;

    public ChallengeLocation(
            String placeName,
            String address,
            double latitude,
            double longitude
    ) {
        this.placeName = placeName;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.radiusMeters = 200;
    }
}
