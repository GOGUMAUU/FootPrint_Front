package com.example.footprint.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.footprint.R;
import com.example.footprint.api.ApiClient;
import com.example.footprint.data.model.ChallengeDetail;
import com.example.footprint.data.model.DuoStatus;
import com.example.footprint.data.model.StepGuestbookCandidates;
import com.example.footprint.data.model.StepVerifyResult;
import com.example.footprint.databinding.ActivityChallengeDetailBinding;
import com.example.footprint.databinding.DialogChCompleteBinding;
import com.example.footprint.databinding.DialogChGuestbookPickerBinding;
import com.example.footprint.databinding.ItemChGuestbookCandidateBinding;
import com.example.footprint.databinding.ItemChallengeStepDetailBinding;
import com.example.footprint.util.BadgeImages;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// 챌린지 상세 및 방명록 기반 차수 인증
public class ChallengeDetailActivity extends AppCompatActivity {

    private ActivityChallengeDetailBinding binding;

    private long challengeId = -1;

    // 인증 요청 중복 방지
    private boolean isVerifying = false;

    // 달성 팝업에 표시할 챌린지 제목
    private String currentTitle = "";

    // 내가 이미 완료한 챌린지인지 (듀오 초대 가능 여부 판단용)
    private boolean challengeCompletedByMe = false;

    // 이번 상세 화면의 듀오 진행 상태 (인증 전 확인용으로 보관)
    private DuoStatus duoStatus;

    // 전체/완료 차수 수 (마지막 차수 인증인지 판단용)
    private int totalStepsCount;
    private int completedStepsCount;

    // 듀오 보정 전, 내 개인 진행률(%) (듀오 진행률 계산용으로 보관)
    private int myProgressPercent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityChallengeDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnDeleteChallenge.setOnClickListener(v -> confirmDelete());

        // 듀오 초대 대상 선택 결과 수신
        getSupportFragmentManager().setFragmentResultListener(
                RecipientPickerSheet.RESULT_KEY,
                this,
                (requestKey, bundle) -> sendDuoInvite(
                        bundle.getLong(RecipientPickerSheet.RESULT_ID),
                        bundle.getString(RecipientPickerSheet.RESULT_NAME)
                )
        );

        // 목록 화면에서 String으로 전달됨
        String idExtra = getIntent().getStringExtra("challengeId");

        try {
            challengeId = idExtra == null ? -1 : Long.parseLong(idExtra);
        } catch (NumberFormatException e) {
            challengeId = -1;
        }

        if (challengeId < 0) {
            showToast("챌린지 정보를 불러올 수 없어요.");
            finish();
            return;
        }

        binding.swipeRefresh.setColorSchemeColors(0xFF287D46);
        binding.swipeRefresh.setOnRefreshListener(this::loadDetail);

        loadDetail();
    }

    // 상세 조회
    private void loadDetail() {

        ApiClient.get().getChallengeDetail(challengeId).enqueue(
                new Callback<ChallengeDetail>() {

                    @Override
                    public void onResponse(
                            Call<ChallengeDetail> call,
                            Response<ChallengeDetail> response
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        binding.progressLoading.setVisibility(View.GONE);
                        binding.swipeRefresh.setRefreshing(false);

                        if (!response.isSuccessful() || response.body() == null) {
                            showToast(parseErrorMessage(response,
                                    "챌린지 정보를 불러오지 못했어요."));

                            if (binding.layoutContent.getVisibility() != View.VISIBLE) {
                                finish();
                            }
                            return;
                        }

                        render(response.body());
                    }

                    @Override
                    public void onFailure(Call<ChallengeDetail> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        binding.progressLoading.setVisibility(View.GONE);
                        binding.swipeRefresh.setRefreshing(false);
                        showToast("네트워크 오류가 발생했어요.");
                    }
                }
        );
    }

    // 화면 표시
    private void render(ChallengeDetail detail) {

        binding.layoutContent.setVisibility(View.VISIBLE);

        currentTitle = safe(detail.title);

        // 내가 만든 챌린지만 삭제 버튼 표시
        binding.btnDeleteChallenge.setVisibility(
                "MINE".equals(detail.category) ? View.VISIBLE : View.INVISIBLE
        );

        setBadgeImage(binding.ivBadge, detail.badgeIconUrl);

        String type = "MULTI".equals(detail.questType)
                ? detail.totalSteps + "차 챌린지"
                : "단일 챌린지";

        binding.tvChallengeCategory.setText(
                categoryLabel(detail) + " · " + safe(detail.region) + " · " + type
        );

        binding.tvChallengeTitle.setText(safe(detail.title));

        if (detail.description == null || detail.description.trim().isEmpty()) {
            binding.tvChallengeDescription.setVisibility(View.GONE);
        } else {
            binding.tvChallengeDescription.setVisibility(View.VISIBLE);
            binding.tvChallengeDescription.setText(detail.description);
        }

        binding.tvCompletedBanner.setVisibility(
                detail.isCompleted ? View.VISIBLE : View.GONE
        );
        binding.tvCompletedBanner.setText("🎉 달성한 챌린지예요!");

        totalStepsCount = detail.totalSteps;
        completedStepsCount = detail.completedSteps;
        myProgressPercent = detail.progressPercent;

        binding.tvProgressText.setText(
                detail.completedSteps + " / " + detail.totalSteps
                        + " (" + detail.progressPercent + "%)"
        );

        binding.progressChallenge.setProgress(detail.progressPercent);

        binding.tvCompletedCount.setText(
                detail.completedCount + "명이 달성했어요"
        );

        challengeCompletedByMe = detail.isCompleted;
        loadDuoStatus();

        renderSteps(detail);
    }

    // 차수 목록 표시
    private void renderSteps(ChallengeDetail detail) {

        binding.containerSteps.removeAllViews();

        List<ChallengeDetail.Step> steps = detail.steps == null
                ? Collections.emptyList()
                : detail.steps;

        boolean multi = steps.size() > 1;

        for (ChallengeDetail.Step step : steps) {

            ItemChallengeStepDetailBinding item =
                    ItemChallengeStepDetailBinding.inflate(
                            getLayoutInflater(),
                            binding.containerSteps,
                            false
                    );

            item.tvStepOrder.setText(multi ? step.stepOrder + "차" : "인증");
            item.tvStepTitle.setText(safe(step.title));
            item.tvStepPlace.setText(
                    step.placeName == null || step.placeName.isEmpty()
                            ? "인증 장소"
                            : step.placeName
            );

            if (step.address == null || step.address.isEmpty()) {
                item.tvStepAddress.setVisibility(View.GONE);
            } else {
                item.tvStepAddress.setText(step.address);
            }

            if (step.completed) {
                item.tvStepStatus.setVisibility(View.VISIBLE);
                item.tvStepStatus.setText("✓ 인증 완료" + formatDate(step.completedAt));
                item.btnVerifyStep.setVisibility(View.GONE);
            } else {
                item.tvStepStatus.setVisibility(View.GONE);
                item.btnVerifyStep.setVisibility(View.VISIBLE);
                item.btnVerifyStep.setOnClickListener(
                        v -> openGuestbookPicker(step)
                );
            }

            binding.containerSteps.addView(item.getRoot());
        }
    }

    // 인증할 방명록 선택
    private void openGuestbookPicker(ChallengeDetail.Step step) {

        if (isVerifying) {
            return;
        }

        isVerifying = true;

        ApiClient.get().getStepGuestbooks(challengeId, step.stepId).enqueue(
                new Callback<StepGuestbookCandidates>() {

                    @Override
                    public void onResponse(
                            Call<StepGuestbookCandidates> call,
                            Response<StepGuestbookCandidates> response
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        isVerifying = false;

                        if (!response.isSuccessful() || response.body() == null) {
                            showToast(parseErrorMessage(response,
                                    "방명록 목록을 불러오지 못했어요."));
                            return;
                        }

                        showCandidates(step, response.body());
                    }

                    @Override
                    public void onFailure(
                            Call<StepGuestbookCandidates> call,
                            Throwable t
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        isVerifying = false;
                        showToast("네트워크 오류가 발생했어요.");
                    }
                }
        );
    }

    private void showCandidates(
            ChallengeDetail.Step step,
            StepGuestbookCandidates result
    ) {
        List<StepGuestbookCandidates.Candidate> list =
                result.guestbooks == null
                        ? Collections.emptyList()
                        : result.guestbooks;

        String placeName = step.placeName == null ? "인증 장소" : step.placeName;

        if (list.isEmpty()) {
            ChallengeDialogs.notice(
                    this,
                    "인증할 방명록이 없어요",
                    placeName + " " + result.radiusMeters
                            + "m 안에서\n방명록을 먼저 남겨 주세요!"
            );
            return;
        }

        DialogChGuestbookPickerBinding picker =
                DialogChGuestbookPickerBinding.inflate(getLayoutInflater());

        AlertDialog dialog = ChallengeDialogs.create(this, picker.getRoot());

        picker.tvPickerTitle.setText(currentTitle + " 인증하기");
        picker.tvPickerSubtitle.setText(
                result.radiusMeters + "m 안에서 쓴 내 방명록이 " + list.size()
                        + "개 있어요.\n인증에 쓸 방명록을 골라 주세요!"
        );
        picker.btnPickerClose.setOnClickListener(v -> dialog.dismiss());

        for (StepGuestbookCandidates.Candidate c : list) {

            ItemChGuestbookCandidateBinding item =
                    ItemChGuestbookCandidateBinding.inflate(
                            getLayoutInflater(),
                            picker.containerCandidates,
                            false
                    );

            item.tvCandPlace.setText(locationName(c));
            item.tvCandDistance.setText(Math.round(c.distanceMeters) + "m");

            String content = c.content == null ? "" : c.content.trim();

            if (content.isEmpty()) {
                item.tvCandContent.setVisibility(View.GONE);
            } else {
                item.tvCandContent.setText(content);
            }

            String date = formatDate(c.createdAt);

            if (date.isEmpty()) {
                item.tvCandDate.setVisibility(View.GONE);
            } else {
                item.tvCandDate.setText(date.substring(3) + " 작성");
            }

            item.getRoot().setOnClickListener(v -> {
                dialog.dismiss();
                confirmVerify(step, c);
            });

            picker.containerCandidates.addView(item.getRoot());
        }

        // 방명록이 많으면 목록 높이 제한 (스크롤)
        if (list.size() > 3) {
            picker.scrollCandidates.getLayoutParams().height =
                    (int) (330 * getResources().getDisplayMetrics().density);
        }

        dialog.show();
    }

    private String locationName(StepGuestbookCandidates.Candidate c) {
        return c.locationName == null || c.locationName.isEmpty()
                ? "이름 없는 장소"
                : c.locationName;
    }

    private void confirmVerify(
            ChallengeDetail.Step step,
            StepGuestbookCandidates.Candidate candidate
    ) {
        // 이번 인증으로 챌린지가 끝나는데, 아직 응답 없는 듀오 초대를 내가 보낸 상태라면
        // 그대로 두면 혼자 배지를 받아버리니 먼저 확인을 받는다.
        boolean wouldComplete = totalStepsCount > 0
                && completedStepsCount + 1 >= totalStepsCount;

        if (wouldComplete && duoStatus != null
                && "PENDING_SENT".equals(duoStatus.state)) {

            ChallengeDialogs.confirm(
                    this,
                    "듀오 챌린지 신청 중이에요",
                    safe(duoStatus.partnerNickname)
                            + "님에게 보낸 듀오 초대가 취소돼요.\n"
                            + "취소하고 인증할까요?",
                    "취소하고 인증",
                    true,
                    () -> cancelDuoInviteThenVerify(
                            step, candidate, duoStatus.inviteId
                    )
            );
            return;
        }

        ChallengeDialogs.confirm(
                this,
                "이 방명록으로 인증할까요?",
                "'" + locationName(candidate) + "'에서 쓴 방명록으로\n인증해요.",
                "인증하기",
                false,
                () -> verify(step, candidate.guestbookId)
        );
    }

    // 듀오 초대를 취소한 뒤 인증 진행 (취소 요청이 실패해도 사용자 의도대로 인증은 진행)
    private void cancelDuoInviteThenVerify(
            ChallengeDetail.Step step,
            StepGuestbookCandidates.Candidate candidate,
            Long inviteId
    ) {
        if (inviteId == null) {
            verify(step, candidate.guestbookId);
            return;
        }

        ApiClient.get().cancelDuoInvite(inviteId).enqueue(new Callback<Void>() {

            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                verify(step, candidate.guestbookId);
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                verify(step, candidate.guestbookId);
            }
        });
    }

    // 방명록으로 차수 인증
    private void verify(ChallengeDetail.Step step, long guestbookId) {

        if (isVerifying) {
            return;
        }

        isVerifying = true;

        ApiClient.get().verifyChallengeStep(
                challengeId,
                step.stepId,
                Collections.singletonMap("guestbookId", guestbookId)
        ).enqueue(new Callback<StepVerifyResult>() {

            @Override
            public void onResponse(
                    Call<StepVerifyResult> call,
                    Response<StepVerifyResult> response
            ) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                isVerifying = false;

                if (!response.isSuccessful() || response.body() == null) {
                    showToast(parseErrorMessage(response, "인증하지 못했어요."));
                    loadDetail();
                    return;
                }

                StepVerifyResult result = response.body();

                // 듀오 챌린지는 "좋아요" 확인 버튼이 있는 일반 배지 팝업 대신,
                // 챌린지 목록 화면에서 뜨는 듀오 전용 축하 팝업으로 안내함
                // (그렇지 않으면 두 번째로 완료한 사람에게 팝업이 중복으로 떠버림)
                boolean isDuoChallenge = duoStatus != null
                        && "ACCEPTED".equals(duoStatus.state);

                if (result.challengeCompleted && !isDuoChallenge) {
                    showBadgeDialog(result.badgeIconUrl);
                } else if (result.challengeCompleted) {
                    showToast(
                            duoStatus.partnerCompleted
                                    ? "🎉 듀오 챌린지 성공! 챌린지 목록에서 확인해 보세요."
                                    : safe(duoStatus.partnerNickname)
                                    + "님이 완료하면 함께 배지를 받아요!"
                    );
                } else {
                    showToast("인증 완료! (" + result.completedSteps
                            + "/" + result.totalSteps + ")");
                }

                loadDetail();
            }

            @Override
            public void onFailure(Call<StepVerifyResult> call, Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                isVerifying = false;
                showToast("네트워크 오류가 발생했어요.");
            }
        });
    }

    // 챌린지 달성 및 배지 획득 팝업
    private void showBadgeDialog(String badgeIconUrl) {

        DialogChCompleteBinding view =
                DialogChCompleteBinding.inflate(getLayoutInflater());

        AlertDialog dialog = ChallengeDialogs.create(this, view.getRoot());

        setBadgeImage(view.ivCompleteBadge, badgeIconUrl);

        view.tvCompleteName.setText(
                "'" + currentTitle + "'\n모든 장소를 인증해서 배지를 받았어요."
        );

        view.btnCompleteOk.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    // ===== 듀오 챌린지 =====

    // 상세 화면용 듀오 진행 상태 조회
    private void loadDuoStatus() {

        ApiClient.get().getDuoStatus(challengeId).enqueue(new Callback<DuoStatus>() {

            @Override
            public void onResponse(Call<DuoStatus> call, Response<DuoStatus> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful() && response.body() != null) {
                    renderDuo(response.body());
                } else {
                    binding.layoutDuo.setVisibility(View.GONE);
                }
            }

            @Override
            public void onFailure(Call<DuoStatus> call, Throwable t) {
                // 듀오 상태는 보조 정보라 실패해도 조용히 넘어감
            }
        });
    }

    private void renderDuo(DuoStatus status) {

        duoStatus = status;

        if (status == null || status.state == null) {
            binding.layoutDuo.setVisibility(View.GONE);
            return;
        }

        binding.btnDuoPrimary.setVisibility(View.VISIBLE);
        binding.btnDuoSecondary.setVisibility(View.GONE);

        switch (status.state) {

            case "NONE":
                if (challengeCompletedByMe) {
                    binding.layoutDuo.setVisibility(View.GONE);
                    return;
                }
                binding.layoutDuo.setVisibility(View.VISIBLE);
                binding.tvDuoMessage.setText(
                        "맞팔로우한 친구를 초대해서 같이 깨 보세요!\n"
                                + "둘 다 완료하면 특별한 배지를 받아요."
                );
                binding.btnDuoPrimary.setText("친구와 함께하기");
                binding.btnDuoPrimary.setOnClickListener(v -> openInvitePicker());
                break;

            case "PENDING_SENT":
                binding.layoutDuo.setVisibility(View.VISIBLE);
                binding.tvDuoMessage.setText(
                        safe(status.partnerNickname)
                                + "님에게 초대를 보냈어요.\n응답을 기다리는 중이에요."
                );
                binding.btnDuoPrimary.setText("초대 취소");
                binding.btnDuoPrimary.setOnClickListener(
                        v -> cancelDuoInvite(status.inviteId)
                );
                break;

            case "PENDING_RECEIVED":
                binding.layoutDuo.setVisibility(View.VISIBLE);
                binding.tvDuoMessage.setText(
                        safe(status.partnerNickname)
                                + "님이 이 챌린지를 같이 하자고 초대했어요!"
                );
                binding.btnDuoPrimary.setText("수락");
                binding.btnDuoPrimary.setOnClickListener(
                        v -> respondDuoInvite(status.inviteId, true)
                );
                binding.btnDuoSecondary.setVisibility(View.VISIBLE);
                binding.btnDuoSecondary.setOnClickListener(
                        v -> respondDuoInvite(status.inviteId, false)
                );
                break;

            case "ACCEPTED":
                binding.layoutDuo.setVisibility(View.VISIBLE);
                binding.btnDuoPrimary.setVisibility(View.GONE);
                binding.tvDuoMessage.setText(
                        status.partnerCompleted
                                ? safe(status.partnerNickname)
                                + "님도 완료했어요! 🎉 함께 배지를 받았어요."
                                : safe(status.partnerNickname)
                                + "님과 함께 진행 중이에요.\n"
                                + "둘 다 완료하면 특별한 배지를 받아요."
                );

                // 듀오 챌린지는 나 혼자 다 해도 파트너가 끝나야 100%:
                // 내 진행률의 절반 + (파트너 완료 시 나머지 절반)으로 표시
                int duoPercent = Math.min(
                        100,
                        (status.partnerCompleted ? 50 : 0) + myProgressPercent / 2
                );
                binding.tvProgressText.setText(
                        completedStepsCount + " / " + totalStepsCount
                                + " (듀오 " + duoPercent + "%)"
                );
                binding.progressChallenge.setProgress(duoPercent);

                // 내가 이미 완료했다면, 상단 배너도 파트너 상태에 맞게 바꿔줌
                if (challengeCompletedByMe) {
                    binding.tvCompletedBanner.setVisibility(View.VISIBLE);
                    binding.tvCompletedBanner.setText(
                            status.partnerCompleted
                                    ? "🎉 듀오 챌린지 성공!"
                                    : "⏳ 아직 친구가 달성하지 않았어요!"
                    );
                }
                break;

            default:
                binding.layoutDuo.setVisibility(View.GONE);
        }
    }

    // 함께할 친구 고르기 (편지 받는 친구 고르기와 같은 바텀시트 재사용)
    private void openInvitePicker() {
        RecipientPickerSheet.show(getSupportFragmentManager());
    }

    private void sendDuoInvite(long friendUserId, String friendNickname) {

        Map<String, Long> body = Collections.singletonMap("inviteeId", friendUserId);

        ApiClient.get().inviteDuo(challengeId, body).enqueue(new Callback<Void>() {

            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()) {
                    showToast(safe(friendNickname) + "님에게 초대를 보냈어요.");
                    loadDuoStatus();
                } else {
                    showToast(parseErrorMessage(response, "초대를 보내지 못했어요."));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showToast("네트워크 오류가 발생했어요.");
            }
        });
    }

    private void cancelDuoInvite(Long inviteId) {

        if (inviteId == null) {
            return;
        }

        ApiClient.get().cancelDuoInvite(inviteId).enqueue(new Callback<Void>() {

            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()) {
                    showToast("초대를 취소했어요.");
                    loadDuoStatus();
                } else {
                    showToast(parseErrorMessage(response, "초대를 취소하지 못했어요."));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showToast("네트워크 오류가 발생했어요.");
            }
        });
    }

    private void respondDuoInvite(Long inviteId, boolean accept) {

        if (inviteId == null) {
            return;
        }

        Call<Void> call = accept
                ? ApiClient.get().acceptDuoInvite(inviteId)
                : ApiClient.get().declineDuoInvite(inviteId);

        call.enqueue(new Callback<Void>() {

            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (response.isSuccessful()) {
                    showToast(accept ? "초대를 수락했어요!" : "초대를 거절했어요.");
                    loadDuoStatus();
                } else {
                    showToast(parseErrorMessage(response, "처리하지 못했어요."));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                showToast("네트워크 오류가 발생했어요.");
            }
        });
    }

    // ===== 유틸 =====

    private void setBadgeImage(ImageView view, String iconUrl) {

        int res = BadgeImages.resolve(iconUrl);

        if (res != 0) {
            view.setImageResource(res);
        } else if (iconUrl != null && !iconUrl.isEmpty()) {
            Glide.with(this).load(iconUrl).into(view);
        } else {
            view.setImageResource(R.drawable.ic_badge_default);
        }
    }

    private String categoryLabel(ChallengeDetail detail) {

        if (detail.category == null) {
            return "챌린지";
        }

        switch (detail.category) {
            case "DEFAULT":
                return "기본 챌린지";
            case "MINE":
                return "내가 만든 챌린지";
            default:
                return detail.creatorNickname == null
                        ? "사용자 챌린지"
                        : detail.creatorNickname + "님의 챌린지";
        }
    }

    // "2026-11-30T01:23:45" → " · 2026.11.30"
    private String formatDate(String dateTime) {
        if (dateTime == null || dateTime.length() < 10) {
            return "";
        }
        return " · " + dateTime.substring(0, 10).replace('-', '.');
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    // 삭제 확인
    private void confirmDelete() {

        ChallengeDialogs.confirm(
                this,
                "챌린지를 삭제할까요?",
                "목록에서 사라지고 되돌릴 수 없어요.\n이미 받은 배지는 그대로 남아요.",
                "삭제",
                true,
                this::deleteChallenge
        );
    }

    // 챌린지 삭제
    private void deleteChallenge() {

        binding.btnDeleteChallenge.setEnabled(false);
        binding.progressLoading.setVisibility(View.VISIBLE);

        ApiClient.get().deleteChallenge(challengeId).enqueue(
                new Callback<Void>() {
                    @Override
                    public void onResponse(Call<Void> call, Response<Void> response) {

                        binding.progressLoading.setVisibility(View.GONE);
                        binding.btnDeleteChallenge.setEnabled(true);

                        if (response.isSuccessful()) {
                            showToast("챌린지를 삭제했어요.");
                            setResult(RESULT_OK);
                            finish();
                            return;
                        }

                        showToast(parseErrorMessage(response, "챌린지를 삭제하지 못했어요."));
                    }

                    @Override
                    public void onFailure(Call<Void> call, Throwable t) {

                        binding.progressLoading.setVisibility(View.GONE);
                        binding.btnDeleteChallenge.setEnabled(true);
                        showToast("서버에 연결할 수 없어요.");
                    }
                }
        );
    }

    private String parseErrorMessage(Response<?> response, String fallback) {

        if (response.code() == 401) {
            return "로그인이 필요해요. 다시 로그인해 주세요.";
        }

        try {
            if (response.errorBody() != null) {
                JsonObject json = new Gson().fromJson(
                        response.errorBody().string(),
                        JsonObject.class
                );

                if (json != null && json.has("message")
                        && !json.get("message").isJsonNull()) {
                    return json.get("message").getAsString();
                }
            }
        } catch (Exception ignored) {
        }

        return fallback + " (" + response.code() + ")";
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
