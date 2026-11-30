package com.example.footprint.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.footprint.R;

// 챌린지 화면에서 쓰는 공용 팝업 (앱 디자인에 맞춘 카드형)
public final class ChallengeDialogs {

    private ChallengeDialogs() {
    }

    // 배경을 투명하게 한 팝업 생성
    public static AlertDialog create(Context context, View view) {

        AlertDialog dialog = new AlertDialog.Builder(context)
                .setView(view)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(
                    android.R.color.transparent
            );
        }

        return dialog;
    }

    // 확인/취소 팝업
    // danger = true 이면 확인 버튼이 주황색(삭제 등)
    public static void confirm(
            Context context,
            String title,
            String message,
            String okText,
            boolean danger,
            Runnable onOk
    ) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.dialog_ch_confirm, null);

        AlertDialog dialog = create(context, view);

        ((TextView) view.findViewById(R.id.tvDialogTitle)).setText(title);
        setMessage(view, message);

        TextView ok = view.findViewById(R.id.btnDialogOk);
        ok.setText(okText);

        if (danger) {
            ok.setBackgroundResource(R.drawable.bg_fp_btn_peach);
            ok.setTextColor(0xFF6A2A16);
        }

        view.findViewById(R.id.btnDialogCancel)
                .setOnClickListener(v -> dialog.dismiss());

        ok.setOnClickListener(v -> {
            dialog.dismiss();
            if (onOk != null) {
                onOk.run();
            }
        });

        dialog.show();
    }

    // 버튼 하나짜리 안내 팝업
    public static void notice(Context context, String title, String message) {

        View view = LayoutInflater.from(context)
                .inflate(R.layout.dialog_ch_confirm, null);

        AlertDialog dialog = create(context, view);

        ((TextView) view.findViewById(R.id.tvDialogTitle)).setText(title);
        setMessage(view, message);

        view.findViewById(R.id.btnDialogCancel).setVisibility(View.GONE);

        TextView ok = view.findViewById(R.id.btnDialogOk);
        ok.setText("확인");
        ok.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private static void setMessage(View view, String message) {

        TextView tv = view.findViewById(R.id.tvDialogMessage);

        if (message == null || message.isEmpty()) {
            tv.setVisibility(View.GONE);
        } else {
            tv.setText(message);
        }
    }
}
