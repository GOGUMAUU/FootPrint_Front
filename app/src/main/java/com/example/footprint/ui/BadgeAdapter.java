
package com.example.footprint.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.footprint.data.model.Badge;
import com.example.footprint.databinding.ItemBadgeBinding;

import java.util.ArrayList;
import java.util.List;

import com.bumptech.glide.Glide;
import com.example.footprint.R;
import com.example.footprint.util.BadgeImages;

public class BadgeAdapter
        extends RecyclerView.Adapter<BadgeAdapter.BadgeViewHolder> {

    private final List<Badge> badges = new ArrayList<>();

    // 배지 목록 업데이트
    public void setBadges(List<Badge> newBadges) {
        badges.clear();

        if (newBadges != null) {
            badges.addAll(newBadges);
        }

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BadgeViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        ItemBadgeBinding binding = ItemBadgeBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );

        return new BadgeViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BadgeViewHolder holder,
            int position
    ) {
        Badge badge = badges.get(position);

        // 배지 이름 표시
        holder.binding.tvBadgeName.setText(
                badge.name != null ? badge.name : "이름 없는 배지"
        );

        // 획득 날짜 표시
        String earnedDate = "";

        if (badge.earnedAt != null && badge.earnedAt.length() >= 10) {
            earnedDate = badge.earnedAt
                    .substring(0, 10)
                    .replace("-", ".");
        }

        if (earnedDate.isEmpty()) {
            holder.binding.tvBadgeDate.setVisibility(View.GONE);
        } else {
            holder.binding.tvBadgeDate.setVisibility(View.VISIBLE);
            holder.binding.tvBadgeDate.setText(earnedDate + " 획득");
        }

        // 같은 챌린지를 달성한 친구 (간단히)
        String friendsText = friendsText(badge.friendNames);

        if (friendsText == null) {
            holder.binding.tvBadgeFriends.setVisibility(View.GONE);
        } else {
            holder.binding.tvBadgeFriends.setVisibility(View.VISIBLE);
            holder.binding.tvBadgeFriends.setText(friendsText);
        }

        // 챌린지에 설정한 배지 ("badge:<id>")는 앱 안의 이미지로 표시
        int badgeRes = BadgeImages.resolve(badge.iconUrl);

        if (badgeRes != 0) {
            Glide.with(holder.itemView).clear(holder.binding.ivBadgeIcon);
            holder.binding.ivBadgeIcon.setImageResource(badgeRes);
            return;
        }

        // 그 외(이미지 주소 또는 없음)는 기존 방식
        Glide.with(holder.itemView)
                .load(badge.iconUrl)
                .placeholder(R.drawable.ic_badge_default)
                .error(R.drawable.ic_badge_default)
                .fallback(R.drawable.ic_badge_default)
                .into(holder.binding.ivBadgeIcon);

    }

    // "도토리도" / "도토리, 구름이도" / "도토리, 구름이 외 2명도" + " 달성했어요"
    private static String friendsText(List<String> names) {

        if (names == null || names.isEmpty()) {
            return null;
        }

        String text;

        if (names.size() == 1) {
            text = names.get(0);
        } else if (names.size() == 2) {
            text = names.get(0) + ", " + names.get(1);
        } else {
            text = names.get(0) + ", " + names.get(1)
                    + " 외 " + (names.size() - 2) + "명";
        }

        return text + "도 달성했어요";
    }

    @Override
    public int getItemCount() {
        return badges.size();
    }

    static class BadgeViewHolder
            extends RecyclerView.ViewHolder {

        final ItemBadgeBinding binding;

        BadgeViewHolder(ItemBadgeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
