package com.example.footprint.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.footprint.data.model.BadgeItem;
import com.example.footprint.databinding.ItemBadgeSelectorBinding;

import java.util.List;

public class BadgeSelectorAdapter
        extends RecyclerView.Adapter<BadgeSelectorAdapter.BadgeViewHolder> {

    private final List<BadgeItem> badgeList;
    private final OnBadgeSelectedListener listener;

    // 아직 선택된 배지가 없는 상태
    private int selectedPosition = RecyclerView.NO_POSITION;

    // 배지 선택 이벤트 전달
    public interface OnBadgeSelectedListener {
        void onBadgeSelected(BadgeItem badge);
    }

    public BadgeSelectorAdapter(
            List<BadgeItem> badgeList,
            OnBadgeSelectedListener listener) {

        this.badgeList = badgeList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public BadgeViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        ItemBadgeSelectorBinding binding =
                ItemBadgeSelectorBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new BadgeViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull BadgeViewHolder holder, int position) {

        BadgeItem badge = badgeList.get(position);

        // 배지 이미지와 이름 표시
        holder.binding.ivBadgeImage.setImageResource(badge.imageResId);
        holder.binding.getRoot().setContentDescription(badge.name);

        // 선택된 배지에만 초록색 테두리 표시
        holder.binding.getRoot().setSelected(
                selectedPosition == position
        );

        // 배지 클릭 이벤트
        holder.binding.getRoot().setOnClickListener(v -> {

            int currentPosition = holder.getBindingAdapterPosition();

            if (currentPosition == RecyclerView.NO_POSITION) {
                return;
            }

            int previousPosition = selectedPosition;
            selectedPosition = currentPosition;

            // 이전에 선택했던 배지의 테두리 제거
            if (previousPosition != RecyclerView.NO_POSITION) {
                notifyItemChanged(previousPosition);
            }

            // 새롭게 선택한 배지의 테두리 표시
            notifyItemChanged(selectedPosition);

            // 선택한 배지 정보 전달
            if (listener != null) {
                listener.onBadgeSelected(
                        badgeList.get(selectedPosition)
                );
            }
        });
    }

    @Override
    public int getItemCount() {
        return badgeList.size();
    }

    // 기존에 선택했던 배지를 다시 표시할 때 사용
    public void setSelectedBadge(String badgeId) {

        int previousPosition = selectedPosition;
        selectedPosition = RecyclerView.NO_POSITION;

        for (int i = 0; i < badgeList.size(); i++) {
            if (badgeList.get(i).id.equals(badgeId)) {
                selectedPosition = i;
                break;
            }
        }

        if (previousPosition != RecyclerView.NO_POSITION) {
            notifyItemChanged(previousPosition);
        }

        if (selectedPosition != RecyclerView.NO_POSITION) {
            notifyItemChanged(selectedPosition);
        }
    }

    static class BadgeViewHolder extends RecyclerView.ViewHolder {

        private final ItemBadgeSelectorBinding binding;

        public BadgeViewHolder(ItemBadgeSelectorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
