package com.example.footprint.data.model;

// 챌린지 상세 화면용 듀오 진행 상태 (GET /api/challenges/{id}/duo/status)
public class DuoStatus {
    public String state; // NONE, PENDING_SENT, PENDING_RECEIVED, ACCEPTED
    public Long inviteId;
    public Long partnerId;
    public String partnerNickname;
    public String partnerProfileImageUrl;
    public boolean partnerCompleted;
}
