package com.example.footprint.util;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.annotation.Nullable;

/**
 * 하단 탭(지도·내 지도·친구·챌린지·마이페이지) 이동 공통 처리.
 * 새 화면을 쌓지 않고 이미 열린 탭 화면을 앞으로 가져오며, 전환 애니메이션 없이 탭을 바꾼 것처럼 보이게 한다.
 */
public final class NavTabs {
    private NavTabs() {}

    public static final String EXTRA_MAP_MODE = "map_mode"; // MainActivity: "nearby" | "me"

    public static void go(Activity from, Class<? extends Activity> to) { go(from, to, null); }

    public static void go(Activity from, Class<? extends Activity> to, @Nullable String mapMode) {
        Intent it = new Intent(from, to);
        if (to == com.example.footprint.MainActivity.class) {
            it.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            if (mapMode != null) it.putExtra(EXTRA_MAP_MODE, mapMode);
        } else if (to != com.example.footprint.ui.UserProfileActivity.class) {
            // 프로필 화면은 다른 사람 프로필로도 쓰여서, 남이 열어 둔 프로필이 앞으로 오지 않게 재사용하지 않음
            it.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        }
        from.startActivity(it);
        from.overridePendingTransition(0, 0);
    }

    /** 지금 있는 탭 표시 (연두 배경 + 초록 글자) */
    public static void select(TextView item) {
        item.setSelected(true);
        item.setClickable(false);
        item.setTextColor(Color.parseColor("#2F7D46"));
        androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(item,
                android.content.res.ColorStateList.valueOf(Color.parseColor("#2F7D46")));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#DDF2CE"));
        bg.setCornerRadius(20 * item.getResources().getDisplayMetrics().density);
        item.setBackground(bg);
    }
}
