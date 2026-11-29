package com.example.footprint.data.model;

import java.util.List;

// 챌린지 생성 요청 (POST /api/challenges)
public class CreateChallengeRequest {

    private final String badgeId;
    private final String region;
    private final String title;
    private final String description;
    private final List<Step> steps;

    public CreateChallengeRequest(
            String badgeId,
            String region,
            String title,
            String description,
            List<Step> steps
    ) {
        this.badgeId = badgeId;
        this.region = region;
        this.title = title;
        this.description = description;
        this.steps = steps;
    }

    // 차수별 정보
    public static class Step {

        private final String title;
        private final String placeName;
        private final String address;
        private final double latitude;
        private final double longitude;

        public Step(
                String title,
                String placeName,
                String address,
                double latitude,
                double longitude
        ) {
            this.title = title;
            this.placeName = placeName;
            this.address = address;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
}
