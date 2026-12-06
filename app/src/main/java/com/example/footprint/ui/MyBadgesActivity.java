package com.example.footprint.ui;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.footprint.data.model.Badge;
import com.example.footprint.databinding.ActivityMyBadgesBinding;

import java.util.ArrayList;
import java.util.List;

import com.example.footprint.api.ApiClient;
import com.example.footprint.api.ApiService;
import com.example.footprint.data.model.BadgeListResponse;

import android.util.Log;
import android.widget.Toast;

import com.example.footprint.util.BadgeGridSpan;
import com.example.footprint.R;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;


public class MyBadgesActivity extends AppCompatActivity {

    private ActivityMyBadgesBinding binding;
    private BadgeAdapter badgeAdapter;
    private GridLayoutManager gridLayoutManager;

    // 0이면 내 배지, 그 외에는 해당 사용자(친구)의 배지
    private long targetUserId = 0;

    // 현재 획득한 배지 목록
    private final List<Badge> earnedBadges = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMyBadgesBinding.inflate(
                getLayoutInflater()
        );
        setContentView(binding.getRoot());

        // 뒤로가기
        binding.btnBack.setOnClickListener(v -> finish());

        // 배지 목록 어댑터 생성
        badgeAdapter = new BadgeAdapter();

        // 마지막으로 골랐던 한 줄 개수(기본 2개)를 기억해서 격자로 표시
        int savedSpan = BadgeGridSpan.span(this);

        gridLayoutManager = new GridLayoutManager(this, savedSpan);
        binding.rvMyBadges.setLayoutManager(gridLayoutManager);
        badgeAdapter.setSpanCount(savedSpan);

        binding.rvMyBadges.setAdapter(badgeAdapter);

        setupBadgeColumnFilter(savedSpan);

        // 친구 프로필에서 들어온 경우 해당 사용자의 ID와 닉네임을 전달받음
        targetUserId = getIntent().getLongExtra("userId", 0);
        String nickname = getIntent().getStringExtra("nickname");

        if (targetUserId != 0 && nickname != null) {
            binding.tvBadgeTitle.setText(nickname + "님의 배지");
        }

        // 내 배지 화면에서만 선택 삭제 버튼을 보여줌 (친구 배지는 삭제 불가)
        binding.btnBadgeSelectMode.setVisibility(
                targetUserId == 0 ? View.VISIBLE : View.GONE
        );
        binding.btnBadgeSelectMode.setOnClickListener(v -> toggleSelectionMode());
        badgeAdapter.setOnSelectionChangedListener(this::updateSelectionBar);
        binding.btnBadgeDeleteSelected.setOnClickListener(
                v -> confirmDeleteSelectedBadges()
        );

        // 서버에서 획득한 배지 목록 불러오기
        loadBadges();

    }

    // 서버에서 배지 목록 조회 (내 배지 또는 친구의 배지)
    private void loadBadges() {

        ApiService apiService = ApiClient.get();

        Call<BadgeListResponse> call = (targetUserId == 0)
                ? apiService.getMyBadges()
                : apiService.getUserBadges(targetUserId);

        call.enqueue(
                new Callback<BadgeListResponse>() {

                    @Override
                    public void onResponse(
                            Call<BadgeListResponse> call,
                            Response<BadgeListResponse> response
                    ) {

                        if (response.isSuccessful()
                                && response.body() != null) {

                            earnedBadges.clear();

                            // 서버에서 받은 배지를 Android Badge 객체로 변환
                            if (response.body().badges != null) {

                                for (BadgeListResponse.BadgeItem item
                                        : response.body().badges) {

                                    Badge badge = new Badge();

                                    badge.id = String.valueOf(item.questId);
                                    badge.name = item.badgeName;
                                    badge.iconUrl = item.badgeImageUrl;
                                    badge.earnedAt = item.earnedAt;
                                    badge.isDuo = item.isDuo;
                                    badge.duoPartnerNickname = item.duoPartner == null
                                            ? null
                                            : item.duoPartner.nickname;

                                    // 같은 챌린지를 달성한 친구
                                    if (item.friends != null) {
                                        for (BadgeListResponse.Friend friend
                                                : item.friends) {
                                            if (friend.nickname != null) {
                                                badge.friendNames.add(friend.nickname);
                                            }
                                        }
                                    }

                                    earnedBadges.add(badge);
                                }
                            }

                            // 배지 목록과 획득 개수 화면 갱신
                            updateBadgeList();

                            Log.d("BadgeAPI",
                                    "획득한 배지 수: " + earnedBadges.size());

                        } else {

                            Log.e("BadgeAPI",
                                    "배지 조회 실패: " + response.code());

                            Toast.makeText(
                                    MyBadgesActivity.this,
                                    "배지 목록을 불러오지 못했습니다.",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<BadgeListResponse> call,
                            Throwable t
                    ) {

                        Log.e("BadgeAPI", "서버 연결 실패", t);

                        Toast.makeText(
                                MyBadgesActivity.this,
                                "서버에 연결할 수 없습니다.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    // 배지 목록과 빈 상태 화면 업데이트
    private void updateBadgeList() {

        badgeAdapter.setBadges(earnedBadges);

        // 획득한 배지 개수
        binding.tvBadgeCount.setText(
                "배지 " + earnedBadges.size() + "개"
        );

        if (earnedBadges.isEmpty()) {

            // 배지가 없으면 안내 문구 표시
            binding.rvMyBadges.setVisibility(View.GONE);
            binding.layoutEmptyBadges.setVisibility(View.VISIBLE);

        } else {

            // 배지가 있으면 목록 표시
            binding.rvMyBadges.setVisibility(View.VISIBLE);
            binding.layoutEmptyBadges.setVisibility(View.GONE);
        }
    }

    // 한 줄에 2개/3개/4개 중 몇 개씩 보여줄지 고르는 필터 설정
    private void setupBadgeColumnFilter(int savedSpan) {

        if (savedSpan == 4) {
            binding.chipBadgeColumns4.setChecked(true);
        } else if (savedSpan == 3) {
            binding.chipBadgeColumns3.setChecked(true);
        } else {
            binding.chipBadgeColumns2.setChecked(true);
        }

        binding.chipBadgeColumns2.setOnClickListener(v -> applyBadgeColumns(2));
        binding.chipBadgeColumns3.setOnClickListener(v -> applyBadgeColumns(3));
        binding.chipBadgeColumns4.setOnClickListener(v -> applyBadgeColumns(4));
    }

    // 선택한 한 줄 개수를 격자/어댑터에 반영하고 다음에 또 쓰도록 저장
    private void applyBadgeColumns(int span) {
        gridLayoutManager.setSpanCount(span);
        badgeAdapter.setSpanCount(span);
        BadgeGridSpan.setSpan(this, span);
    }

    // 상단 휴지통 버튼: 선택 삭제 모드 켜고 끄기
    private void toggleSelectionMode() {

        boolean enabling = !badgeAdapter.isSelectionMode();

        badgeAdapter.setSelectionMode(enabling);

        binding.btnBadgeSelectMode.setImageResource(
                enabling ? R.drawable.ic_fp_close : R.drawable.ic_delete_challenge_step
        );

        binding.layoutBadgeDeleteBar.setVisibility(
                enabling ? View.VISIBLE : View.GONE
        );
    }

    // 선택된 배지 개수에 맞춰 하단 액션바 문구 갱신
    private void updateSelectionBar(int selectedCount) {
        binding.tvBadgeSelectedCount.setText(selectedCount + "개 선택됨");
    }

    // 선택한 배지들을 삭제하기 전 확인 팝업 (듀오 배지가 섞여 있으면 한 번만 경고)
    private void confirmDeleteSelectedBadges() {

        List<Badge> selected = badgeAdapter.getSelectedBadges();

        if (selected.isEmpty()) {
            Toast.makeText(this, "삭제할 배지를 선택해 주세요.", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean includesDuo = false;

        for (Badge badge : selected) {
            if (badge.isDuo) {
                includesDuo = true;
                break;
            }
        }

        String message = includesDuo
                ? "삭제하면 되돌릴 수 없어요.\n"
                + "선택한 배지 중 파트너와 함께 받은 듀오 배지가 있다면,\n"
                + "그 배지는 파트너 쪽에서도 함께 사라져요."
                : "삭제하면 되돌릴 수 없어요.\n"
                + "다시 모든 장소를 인증하면 배지를 새로 받을 수 있어요.";

        ChallengeDialogs.confirm(
                this,
                selected.size() + "개의 배지를 삭제할까요?",
                message,
                "삭제",
                true,
                () -> deleteSelectedBadges(selected)
        );
    }

    // 선택된 배지를 한 번에 삭제 (각 챌린지의 완료 기록을 초기화함)
    private void deleteSelectedBadges(List<Badge> toDelete) {

        int[] remaining = {toDelete.size()};
        boolean[] anyFailure = {false};

        for (Badge badge : toDelete) {

            long questId;

            try {
                questId = Long.parseLong(badge.id);
            } catch (NumberFormatException e) {
                remaining[0]--;
                continue;
            }

            ApiClient.get().deleteMyBadge(questId).enqueue(new Callback<Void>() {

                @Override
                public void onResponse(Call<Void> call, Response<Void> response) {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (response.isSuccessful()) {
                        earnedBadges.remove(badge);
                    } else {
                        anyFailure[0] = true;
                    }

                    remaining[0]--;

                    if (remaining[0] == 0) {
                        finishSelectedDelete(anyFailure[0]);
                    }
                }

                @Override
                public void onFailure(Call<Void> call, Throwable t) {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    anyFailure[0] = true;
                    remaining[0]--;

                    if (remaining[0] == 0) {
                        finishSelectedDelete(anyFailure[0]);
                    }
                }
            });
        }
    }

    // 선택 삭제가 모두 끝난 뒤 목록 갱신 및 선택 모드 종료
    private void finishSelectedDelete(boolean anyFailure) {

        toggleSelectionMode();
        updateBadgeList();

        Toast.makeText(
                this,
                anyFailure ? "일부 배지를 삭제하지 못했어요." : "선택한 배지를 삭제했어요.",
                Toast.LENGTH_SHORT
        ).show();
    }
}
