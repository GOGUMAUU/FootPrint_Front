package com.example.footprint.data.model;

public class Challenge {
    public String id;
    public String title;
    public String description;
    public String regionName;
    public boolean locationVerified;
    public boolean isCompleted;

    // 챌린지를 달성한 전체 인원 수
    public long completedCount;

    // 챌린지 목표 위치
    public double latitude;
    public double longitude;

    // 현재 위치에서 챌린지까지의 거리 (미터)
    public float distanceMeters = Float.MAX_VALUE;

    // 챌린지 카테고리
    public String category;

    // 챌린지 생성자 ID
    public Long creatorId;

    // 챌린지 유형
    public String questType;

    // 배지 이미지 ("badge:<id>" 또는 이미지 주소)
    public String iconUrl;

    // 전체 차수 / 내가 인증한 차수
    public int totalSteps = 1;
    public int completedSteps;

    // 듀오 챌린지 여부 및 파트너 완료 여부 (목록 진행률을 50%로 보정하기 위함)
    public boolean isDuo;
    public boolean duoPartnerCompleted;
}