package com.example.footprint.data.model;

import java.util.List;

public class BadgeListResponse {

    public int totalCount;
    public List<BadgeItem> badges;

    public static class BadgeItem {
        public Long questId;
        public String badgeName;
        public String badgeImageUrl;
        public String earnedAt;

        // 같은 챌린지를 달성한 내 친구
        public List<Friend> friends;
    }

    public static class Friend {
        public Long userId;
        public String nickname;
        public String profileImageUrl;
    }
}
