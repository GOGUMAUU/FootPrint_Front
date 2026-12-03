package com.example.footprint.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.InsetDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.example.footprint.R;

/**
 * 기본 흰색 AlertDialog 를 앱 카드 스타일로 (글자·버튼 내용은 그대로, 모양만).
 * 사용: FpDialog.show(new AlertDialog.Builder(ctx).setMessage(..)...)  ← .show() 대신
 */
public final class FpDialog {
    private FpDialog() {}

    public static AlertDialog show(AlertDialog.Builder builder) {
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> style(dialog));
        dialog.show();
        return dialog;
    }

    public static void style(AlertDialog dialog) {
        Context c = dialog.getContext();
        float dp = c.getResources().getDisplayMetrics().density;
        Typeface jua = ResourcesCompat.getFont(c, R.font.jua);
        Typeface body = ResourcesCompat.getFont(c, R.font.gowun_dodum);

        if (dialog.getWindow() != null) {
            int inset = (int) (20 * dp);
            dialog.getWindow().setBackgroundDrawable(new InsetDrawable(
                    ContextCompat.getDrawable(c, R.drawable.bg_fp_card_detail), inset, 0, inset, 0));
        }

        TextView title = dialog.findViewById(androidx.appcompat.R.id.alertTitle);
        if (title != null) {
            title.setTypeface(jua);
            title.setTextColor(Color.parseColor("#2F7A44"));
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        }
        TextView message = dialog.findViewById(android.R.id.message);
        if (message != null) {
            message.setTypeface(body);
            message.setTextColor(Color.parseColor("#5E4128"));
            message.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            message.setLineSpacing(0, 1.15f);
        }
        styleButton(dialog.getButton(AlertDialog.BUTTON_POSITIVE), jua, "#2F7D46");
        styleButton(dialog.getButton(AlertDialog.BUTTON_NEGATIVE), jua, "#80684C");
        styleButton(dialog.getButton(AlertDialog.BUTTON_NEUTRAL), jua, "#80684C");

        // setItems 목록 글자도 같은 글꼴로
        if (dialog.getListView() != null) {
            dialog.getListView().setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
                @Override public void onChildViewAdded(View parent, View child) {
                    if (child instanceof TextView) {
                        ((TextView) child).setTypeface(jua);
                        ((TextView) child).setTextColor(Color.parseColor("#2F5E35"));
                    }
                }
                @Override public void onChildViewRemoved(View parent, View child) {}
            });
        }
    }

    private static void styleButton(Button b, Typeface font, String color) {
        if (b == null) return;
        b.setTypeface(font);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor(color));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
    }
}
