package com.example.footprint.data.model;

public class PlaceSearchResult {

    public final String placeName;
    public final String addressName;
    public final String roadAddressName;
    public final double latitude;
    public final double longitude;
    public final String categoryName;

    public PlaceSearchResult(
            String placeName,
            String addressName,
            String roadAddressName,
            double latitude,
            double longitude,
            String categoryName
    ) {
        this.placeName = placeName;
        this.addressName = addressName;
        this.roadAddressName = roadAddressName;
        this.latitude = latitude;
        this.longitude = longitude;
        this.categoryName = categoryName;
    }

    // 도로명 주소가 있으면 우선 사용
    public String getDisplayAddress() {

        if (roadAddressName != null
                && !roadAddressName.trim().isEmpty()) {

            return roadAddressName;
        }

        return addressName == null ? "" : addressName;
    }
}