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

        // 듀오 챌린지로 친구와 함께 달성한 배지인지 여부
        public boolean isDuo;

        // 함께한 듀오 파트너 (듀오가 아니면 null)
        public Friend duoPartner;
    }

    public static class Friend {
        public Long userId;
        public String nickname;
        public String profileImageUrl;
    }
}
