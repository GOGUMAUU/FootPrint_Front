
package com.example.footprint.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.footprint.util.BadgeGridSpan;

import com.example.footprint.data.model.Badge;
import com.example.footprint.databinding.ItemBadgeBinding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import android.content.res.ColorStateList;

import com.bumptech.glide.Glide;
import com.example.footprint.R;
import com.example.footprint.util.BadgeImages;

public class BadgeAdapter
        extends RecyclerView.Adapter<BadgeAdapter.BadgeViewHolder> {

    private final List<Badge> badges = new ArrayList<>();

    // 한 줄에 몇 개씩 보여줄지 (2 / 3 / 4), 값에 따라 배지 아이콘 크기를 조절
    private int spanCount = 2;

    // 삭제할 배지를 여러 개 고르는 선택 모드 (상단 휴지통 버튼으로 켜고 끔)
    private boolean selectionMode = false;
    private final Set<String> selectedIds = new HashSet<>();
    private OnSelectionChangedListener selectionListener;

    // 선택된 배지 개수가 바뀔 때마다 알려줌 (하단 액션바 갱신용)
    public interface OnSelectionChangedListener {
        void onSelectionChanged(int selectedCount);
    }

    public void setOnSelectionChangedListener(OnSelectionChangedListener listener) {
        this.selectionListener = listener;
    }

    // 선택 모드 켜고 끄기 (끌 때는 선택 내역도 함께 초기화)
    public void setSelectionMode(boolean enabled) {
        if (this.selectionMode == enabled) {
            return;
        }
        this.selectionMode = enabled;
        selectedIds.clear();
        notifyDataSetChanged();
        notifySelectionChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    // 현재 선택된 배지 목록 반환
    public List<Badge> getSelectedBadges() {
        List<Badge> result = new ArrayList<>();
        for (Badge badge : badges) {
            if (selectedIds.contains(badge.id)) {
                result.add(badge);
            }
        }
        return result;
    }

    private void toggleSelection(Badge badge, int position) {
        if (selectedIds.contains(badge.id)) {
            selectedIds.remove(badge.id);
        } else {
            selectedIds.add(badge.id);
        }
        notifyItemChanged(position);
        notifySelectionChanged();
    }

    private void notifySelectionChanged() {
        if (selectionListener != null) {
            selectionListener.onSelectionChanged(selectedIds.size());
        }
    }

    // 배지 목록 업데이트
    public void setBadges(List<Badge> newBadges) {
        badges.clear();

        if (newBadges != null) {
            badges.addAll(newBadges);
        }

        notifyDataSetChanged();
    }

    // 한 줄에 보여줄 배지 개수 변경 (아이콘 크기도 함께 조절됨)
    public void setSpanCount(int spanCount) {
        if (this.spanCount == spanCount) {
            return;
        }
        this.spanCount = spanCount;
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

        // 듀오 챌린지로 함께 딴 배지는 금색 테두리 + 파트너 안내 표시
        holder.binding.cardBadge.setBackgroundResource(
                badge.isDuo
                        ? R.drawable.bg_fp_board_item_duo
                        : R.drawable.bg_fp_board_item
        );

        if (badge.isDuo) {
            holder.binding.tvBadgeDuo.setVisibility(View.VISIBLE);
            holder.binding.tvBadgeDuo.setText(
                    (badge.duoPartnerNickname == null
                            ? "친구"
                            : badge.duoPartnerNickname)
                            + "와 함께 완료한 배지예요"
            );
        } else {
            holder.binding.tvBadgeDuo.setVisibility(View.GONE);
        }

        // 삭제 선택 모드일 때만 선택 표시 보여주고, 카드를 누르면 선택/해제됨
        if (selectionMode) {
            boolean isSelected = selectedIds.contains(badge.id);

            holder.binding.ivBadgeSelectMark.setVisibility(View.VISIBLE);
            ImageViewCompat.setImageTintList(
                    holder.binding.ivBadgeSelectMark,
                    ColorStateList.valueOf(
                            isSelected ? 0xFF2F7A44 : 0xFFAAAAAA
                    )
            );

            holder.binding.cardBadge.setOnClickListener(
                    v -> toggleSelection(badge, holder.getBindingAdapterPosition())
            );
        } else {
            holder.binding.ivBadgeSelectMark.setVisibility(View.GONE);
            holder.binding.cardBadge.setOnClickListener(null);
        }

        // 한 줄에 보여줄 개수에 맞춰 배지 아이콘 크기 조절
        int iconSizePx = BadgeGridSpan.iconSizePx(
                holder.itemView.getContext(), spanCount
        );

        ViewGroup.LayoutParams iconParams =
                holder.binding.ivBadgeIcon.getLayoutParams();
        iconParams.width = iconSizePx;
        iconParams.height = iconSizePx;
        holder.binding.ivBadgeIcon.setLayoutParams(iconParams);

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
