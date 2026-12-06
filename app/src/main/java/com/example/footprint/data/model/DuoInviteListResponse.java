package com.example.footprint.data.model;

import java.util.List;

// 내가 받은 듀오 챌린지 초대 목록 (GET /api/challenges/duo/invites)
public class DuoInviteListResponse {

    public int totalCount;
    public List<InviteItem> invites;

    public static class InviteItem {
        public Long inviteId;
        public Long questId;
        public String questTitle;
        public String badgeImageUrl;
        public Long inviterId;
        public String inviterNickname;
        public String inviterProfileImageUrl;
        public String createdAt;
    }
}
