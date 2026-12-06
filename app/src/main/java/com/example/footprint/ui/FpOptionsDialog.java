package com.example.footprint.ui;

import android.app.Activity;
import android.graphics.Color;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.res.ResourcesCompat;
import com.example.footprint.R;

/** 동숲 카드 스타일 선택 팝업. 기본 AlertDialog.setItems 대신 사용 */
public final class FpOptionsDialog {
    private FpOptionsDialog() {}

    public static final class Option {
        final String title, desc; final boolean danger; final Runnable action;
        public Option(String title, String desc, Runnable action) { this(title, desc, false, action); }
        public Option(String title, String desc, boolean danger, Runnable action) {
            this.title = title; this.desc = desc; this.danger = danger; this.action = action;
        }
    }

    public static void show(Activity activity, String title, String subtitle, Option... options) {
        View v = activity.getLayoutInflater().inflate(R.layout.dialog_fp_options, null);
        AlertDialog dlg = new AlertDialog.Builder(activity).setView(v).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        ((TextView) v.findViewById(R.id.optTitle)).setText(title);
        TextView sub = v.findViewById(R.id.optSubtitle);
        if (subtitle == null || subtitle.isEmpty()) sub.setVisibility(View.GONE); else sub.setText(subtitle);

        LinearLayout list = v.findViewById(R.id.optList);
        float dp = activity.getResources().getDisplayMetrics().density;
        for (Option o : options) {
            LinearLayout row = new LinearLayout(activity);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackgroundResource(R.drawable.bg_fp_pick_normal);
            row.setClickable(true); row.setFocusable(true);
            row.setPadding((int) (18 * dp), (int) (12 * dp), (int) (18 * dp), (int) (12 * dp));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.topMargin = (int) (8 * dp);
            row.setLayoutParams(lp);

            TextView t = new TextView(activity);
            t.setText(o.title);
            t.setTypeface(ResourcesCompat.getFont(activity, R.font.jua));
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
            t.setTextColor(Color.parseColor(o.danger ? "#A65540" : "#2F5E35"));
            row.addView(t);
            if (o.desc != null && !o.desc.isEmpty()) {
                TextView d = new TextView(activity);
                d.setText(o.desc);
                d.setTypeface(ResourcesCompat.getFont(activity, R.font.gowun_dodum));
                d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                d.setTextColor(Color.parseColor("#80684C"));
                d.setPadding(0, (int) (2 * dp), 0, 0);
                row.addView(d);
            }
            row.setOnClickListener(x -> { dlg.dismiss(); if (o.action != null) o.action.run(); });
            list.addView(row);
        }
        // 닫기 버튼 없음: 바깥 탭/뒤로가기로 닫힘
        dlg.show();
    }
}
