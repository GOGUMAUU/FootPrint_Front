package com.example.footprint.util;

import android.app.Activity;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.example.footprint.R;

/** 기본 토스트 대신 쓰는 작고 귀여운 안내 창. CuteToast.show(this, "프로필 저장 완료!") */
public final class CuteToast {
    private CuteToast() {}

    public static void show(Activity activity, String message) {
        if (activity == null || activity.isFinishing()) return;
        final FrameLayout root = activity.findViewById(android.R.id.content);
        if (root == null) return;
        float d = activity.getResources().getDisplayMetrics().density;

        final View v = LayoutInflater.from(activity).inflate(R.layout.toast_cute, root, false);
        ((TextView) v.findViewById(R.id.tvCuteToast)).setText(message);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.bottomMargin = (int) (110 * d);
        v.setLayoutParams(lp);
        v.setAlpha(0f);
        v.setTranslationY(20 * d);
        root.addView(v);

        v.animate().alpha(1f).translationY(0f).setDuration(180).withEndAction(() ->
                v.postDelayed(() -> v.animate().alpha(0f).setDuration(220)
                        .withEndAction(() -> root.removeView(v)).start(), 1400)).start();
    }
}
