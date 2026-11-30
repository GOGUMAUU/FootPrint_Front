package com.example.footprint.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import com.example.footprint.R;

final class FollowActionDialog {
    private FollowActionDialog() {}

    static void show(Activity activity, String message, Runnable confirm) {
        Dialog dialog = new Dialog(activity);
        View content = activity.getLayoutInflater().inflate(R.layout.dialog_follow_action, null);
        ((TextView) content.findViewById(R.id.followActionMessage)).setText(message);
        content.findViewById(R.id.followActionCancel).setOnClickListener(v -> dialog.dismiss());
        content.findViewById(R.id.followActionConfirm).setOnClickListener(v -> {
            dialog.dismiss();
            confirm.run();
        });
        dialog.setContentView(content);
        Window window = dialog.getWindow();
        if (window != null) window.setBackgroundDrawableResource(android.R.color.transparent);
        dialog.show();
        if (window != null) window.setLayout((int) (activity.getResources().getDisplayMetrics().widthPixels * 0.88f), WindowManager.LayoutParams.WRAP_CONTENT);
    }
}
