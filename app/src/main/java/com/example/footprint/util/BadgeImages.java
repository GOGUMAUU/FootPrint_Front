package com.example.footprint.util;

import com.example.footprint.R;

import java.util.HashMap;
import java.util.Map;

// 배지 ID(badge:heritage 형식)를 drawable 리소스로 변환
public final class BadgeImages {

    private static final String PREFIX = "badge:";

    private static final Map<String, Integer> BADGES = new HashMap<>();

    static {
        BADGES.put("mountain", R.drawable.badge_mountain);
        BADGES.put("ocean", R.drawable.badge_ocean);
        BADGES.put("forest", R.drawable.badge_forest);
        BADGES.put("flower", R.drawable.badge_flower);
        BADGES.put("sunset", R.drawable.badge_sunset);
        BADGES.put("camping", R.drawable.badge_camping);
        BADGES.put("camera", R.drawable.badge_camera);
        BADGES.put("aquarium", R.drawable.badge_aquarium);
        BADGES.put("animal", R.drawable.badge_animal);
        BADGES.put("walking", R.drawable.badge_walking);
        BADGES.put("heritage", R.drawable.badge_heritage);
        BADGES.put("amusement", R.drawable.badge_amusement);
        BADGES.put("library", R.drawable.badge_library);
        BADGES.put("performance", R.drawable.badge_performance);
        BADGES.put("museum", R.drawable.badge_museum);
        BADGES.put("night", R.drawable.badge_night);
        BADGES.put("snow", R.drawable.badge_snow);
        BADGES.put("fitness", R.drawable.badge_fitness);
        BADGES.put("cafe", R.drawable.badge_cafe);
        BADGES.put("dessert", R.drawable.badge_dessert);
        BADGES.put("food", R.drawable.badge_food);
        BADGES.put("shopping", R.drawable.badge_shopping);
        BADGES.put("gift", R.drawable.badge_gift);
        BADGES.put("trophy", R.drawable.badge_trophy);
        BADGES.put("mascot1", R.drawable.badge_mascot1);
        BADGES.put("mascot2", R.drawable.badge_mascot2);
        BADGES.put("mascot3", R.drawable.badge_mascot3);
        BADGES.put("mascot4", R.drawable.badge_mascot4);
    }

    private BadgeImages() {
    }

    // badge:xxx 형식이면 drawable ID, 아니면 0 (이미지 URL은 Glide로 처리)
    public static int resolve(String iconUrl) {
        if (iconUrl == null || !iconUrl.startsWith(PREFIX)) {
            return 0;
        }
        Integer res = BADGES.get(iconUrl.substring(PREFIX.length()));
        return res == null ? 0 : res;
    }
}
