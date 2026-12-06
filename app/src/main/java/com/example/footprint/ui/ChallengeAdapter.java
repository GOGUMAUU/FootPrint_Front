package com.example.footprint.ui;

import android.content.Intent;
import android.widget.Toast;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.View;

import com.bumptech.glide.Glide;
import com.example.footprint.R;
import com.example.footprint.util.BadgeImages;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.footprint.data.model.Challenge;
import com.example.footprint.databinding.ItemAchievableChallengeBinding;

import java.util.ArrayList;
import java.util.List;

public class ChallengeAdapter
        extends RecyclerView.Adapter<ChallengeAdapter.ChallengeViewHolder> {

    private final List<Challenge> challenges = new ArrayList<>();

    public void setChallenges(List<Challenge> newChallenges) {
        challenges.clear();
        challenges.addAll(newChallenges);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ChallengeViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        ItemAchievableChallengeBinding binding =
                ItemAchievableChallengeBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new ChallengeViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ChallengeViewHolder holder, int position) {

        Challenge challenge = challenges.get(position);
        ItemAchievableChallengeBinding b = holder.binding;

        // 제목
        b.tvChallengeTitle.setText(challenge.title);

        // 지역 · 유형
        String type = "MULTI".equals(challenge.questType)
                ? challenge.totalSteps + "차 챌린지"
                : "단일 챌린지";

        String region = challenge.regionName == null || challenge.regionName.isEmpty()
                ? ""
                : challenge.regionName + " · ";

        b.tvChallengeMeta.setText(region + type);

        // 배지 이미지 (챌린지에 설정한 배지)
        int badgeRes = BadgeImages.resolve(challenge.iconUrl);

        if (badgeRes != 0) {
            Glide.with(b.ivChallengeBadge).clear(b.ivChallengeBadge);
            b.ivChallengeBadge.setImageResource(badgeRes);
        } else {
            Glide.with(b.ivChallengeBadge)
                    .load(challenge.iconUrl)
                    .placeholder(R.drawable.ic_badge_default)
                    .error(R.drawable.ic_badge_default)
                    .fallback(R.drawable.ic_badge_default)
                    .into(b.ivChallengeBadge);
        }

        // 현재 위치에서 챌린지까지의 거리
        if (challenge.distanceMeters == Float.MAX_VALUE) {
            b.tvChallengeDistance.setText("거리 확인 중");
        } else if (challenge.distanceMeters < 1000) {
            b.tvChallengeDistance.setText(Math.round(challenge.distanceMeters) + "m");
        } else {
            b.tvChallengeDistance.setText(String.format(
                    java.util.Locale.KOREA,
                    "%.1fkm",
                    challenge.distanceMeters / 1000
            ));
        }

        // 차수 진행률 (예: 2/3)
        int total = Math.max(1, challenge.totalSteps);
        int done = challenge.isCompleted
                ? total
                : Math.min(challenge.completedSteps, total);

        if (challenge.isDuo) {
            // 듀오 챌린지는 나 혼자 다 해도 파트너가 끝나야 100%:
            // 내 진행률의 절반 + (파트너 완료 시 나머지 절반)으로 표시
            int myPercent = done * 100 / total;
            int duoPercent = Math.min(
                    100,
                    (challenge.duoPartnerCompleted ? 50 : 0) + myPercent / 2
            );
            b.progressChallenge.setProgress(duoPercent);
            b.tvProgressPercent.setText(done + "/" + total + " (듀오 " + duoPercent + "%)");
        } else {
            b.progressChallenge.setProgress(done * 100 / total);
            b.tvProgressPercent.setText(done + "/" + total);
        }

        // 달성 인원
        b.tvChallengeCompletedCount.setText(
                "지금까지 " + challenge.completedCount + "명이 달성했어요"
        );

        // 달성 완료 카드 표시
        if (challenge.isCompleted) {
            b.layoutChallengeCard.setBackgroundResource(R.drawable.bg_ch_card_done);
            b.tvChallengeDone.setVisibility(View.VISIBLE);
        } else {
            b.layoutChallengeCard.setBackgroundResource(R.drawable.bg_ch_card);
            b.tvChallengeDone.setVisibility(View.GONE);
        }

        // 챌린지 카드 클릭 시 상세 화면으로 이동
        holder.binding.getRoot().setOnClickListener(v -> {

            // 완료한 챌린지도 상세 화면에서 인증 기록 확인 가능
            Intent intent = new Intent(
                    v.getContext(),
                    ChallengeDetailActivity.class
            );


            // 선택한 챌린지 정보 전달
            intent.putExtra("challengeId", challenge.id);
            intent.putExtra("challengeTitle", challenge.title);
            intent.putExtra("challengeDescription", challenge.description);
            intent.putExtra("challengeRegion", challenge.regionName);

            v.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return challenges.size();
    }

    static class ChallengeViewHolder extends RecyclerView.ViewHolder {

        ItemAchievableChallengeBinding binding;

        ChallengeViewHolder(ItemAchievableChallengeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
