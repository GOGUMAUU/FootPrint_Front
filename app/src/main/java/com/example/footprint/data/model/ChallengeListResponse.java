package com.example.footprint.data.model;

import java.util.List;

public class ChallengeListResponse {

    public int LocalChallenges_totalCount;

    public List<ChallengeItem> challenges;

    public static class ChallengeItem {
        public Long challengeId;
        public String title;
        public String region;
        public String category;
        public String iconUrl;
        public boolean isCompleted;

        // 챌린지 달성 인원
        public long completedCount;

        // 챌린지 목표 좌표
        public double latitude;
        public double longitude;

        // 챌린지 생성자 ID
        public Long creatorId;

        // 챌린지 유형
        public String questType;

        // 전체 차수 / 내가 인증한 차수
        public int totalSteps;
        public int completedSteps;
    }
}