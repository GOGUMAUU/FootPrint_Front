package com.example.footprint.util;

import android.content.Context;
import android.content.SharedPreferences;

/** 배지 화면에서 한 줄에 몇 개씩 보여줄지 (2 / 3 / 4), 기기별로 마지막 선택을 기억함 */
public final class BadgeGridSpan {
    private BadgeGridSpan() {}

    private static final String FILE = "badge_prefs";
    private static final String KEY_SPAN = "badge_grid_span";

    public static final int DEFAULT_SPAN = 2;

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** 마지막으로 선택한 한 줄 개수 (기본 2개) */
    public static int span(Context c) {
        int v = sp(c).getInt(KEY_SPAN, DEFAULT_SPAN);
        return (v == 2 || v == 3 || v == 4) ? v : DEFAULT_SPAN;
    }

    public static void setSpan(Context c, int span) {
        sp(c).edit().putInt(KEY_SPAN, span).apply();
    }

    /** 한 줄 개수에 맞춘 배지 아이콘 크기 (px) */
    public static int iconSizePx(Context c, int span) {
        int dp;
        switch (span) {
            case 4:
                dp = 60;
                break;
            case 3:
                dp = 76;
                break;
            default:
                dp = 96;
                break;
        }
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }
}
