package com.example.footprint.ui;

import android.content.Context;
import android.view.View;
import android.widget.*;
import com.example.footprint.R;
import de.hdodenhof.circleimageview.CircleImageView;

/** Shared rounded row for search results and relationship lists. */
final class FriendCard extends LinearLayout {
    final CircleImageView avatar;
    final TextView name, subtitle;
    final LinearLayout actions;
    FriendCard(Context context) {
        super(context); setOrientation(VERTICAL);
        setLayoutParams(new androidx.recyclerview.widget.RecyclerView.LayoutParams(-1,-2));
        android.view.LayoutInflater.from(context).inflate(R.layout.item_friend_card,this,true);
        avatar=findViewById(R.id.friendAvatar); name=findViewById(R.id.friendName);
        subtitle=findViewById(R.id.friendSubtitle); actions=findViewById(R.id.friendActions);
    }
    Button action(String label, boolean primary) {
        androidx.appcompat.widget.AppCompatButton b = new androidx.appcompat.widget.AppCompatButton(getContext());
        b.setText(label); b.setAllCaps(false); b.setTextSize(14);
        b.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(getContext(), R.font.jua));
        b.setMinHeight(0); b.setMinimumHeight(0); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setBackgroundResource(primary ? R.drawable.bg_fp_btn_green : R.drawable.bg_fp_btn_sky);
        b.setTextColor(android.graphics.Color.parseColor(primary ? "#FFFFFF" : "#143F58"));
        b.setPadding(dp(14), 0, dp(14), dp(4));
        LayoutParams params = new LayoutParams(-2, dp(42));
        params.setMarginStart(actions.getChildCount() == 0 ? 0 : dp(8));
        b.setLayoutParams(params); actions.addView(b); return b;
    }
    int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
}
