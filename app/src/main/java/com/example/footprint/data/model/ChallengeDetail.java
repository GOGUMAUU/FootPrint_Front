package com.example.footprint.data.model;

import java.util.List;

// 챌린지 상세 응답 (GET /api/challenges/{id})
public class ChallengeDetail {

    public long challengeId;
    public String title;
    public String description;
    public String region;
    public String questType;      // SINGLE, MULTI
    public String category;       // DEFAULT, MINE, FOLLOWING, OTHER
    public Long creatorId;
    public String creatorNickname;
    public String badgeIconUrl;
    public int totalSteps;
    public int completedSteps;
    public int progressPercent;
    public boolean isCompleted;
    public String completedAt;
    public long completedCount;
    public List<Step> steps;

    public static class Step {
        public long stepId;
        public int stepOrder;
        public String title;
        public String placeName;
        public String address;
        public double latitude;
        public double longitude;
        public int radiusMeters;
        public boolean completed;
        public String completedAt;
        public Long guestbookId;
    }
}
