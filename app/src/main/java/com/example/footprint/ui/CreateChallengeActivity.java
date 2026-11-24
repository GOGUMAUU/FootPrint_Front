package com.example.footprint.ui;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ArrayAdapter;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.footprint.databinding.ItemCreateChallengeStepBinding;
import com.example.footprint.R;
import com.example.footprint.data.model.BadgeItem;
import com.example.footprint.databinding.ActivityCreateChallengeBinding;
import com.example.footprint.databinding.DialogBadgeSelectorBinding;
import com.example.footprint.ui.BadgeSelectorAdapter;


import java.util.ArrayList;
import java.util.List;

public class CreateChallengeActivity extends AppCompatActivity {

    private ActivityCreateChallengeBinding binding;
    private static final int MAX_CHALLENGE_STEPS = 5;

    // 선택이 완료된 배지
    private BadgeItem selectedBadge;

    // 팝업에서 임시로 선택한 배지
    private BadgeItem temporaryBadge;
    // 추가된 챌린지 단계 목록
    private final List<ItemCreateChallengeStepBinding> additionalSteps =
            new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityCreateChallengeBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        // 뒤로가기
        binding.btnBack.setOnClickListener(v -> finish());

        // 지역 선택 목록 초기화
        setupRegionSpinner();

        // 배지 선택 팝업 열기
        binding.btnSelectBadge.setOnClickListener(v ->showBadgeSelector() );

        // 챌린지 단계 추가 버튼
        binding.btnAddStep.setOnClickListener(v -> addChallengeStep());

        // 초기 단계 표시 설정
        updateChallengeSteps();
    }

    // 지역 선택 Spinner
    private void setupRegionSpinner() {

        String[] regions = {
                "지역을 선택해 주세요",
                "서울", "경기", "인천", "강원",
                "충북", "충남", "대전", "세종",
                "전북", "전남", "광주",
                "경북", "경남", "대구", "울산",
                "부산", "제주"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                regions
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        binding.spinnerRegion.setAdapter(adapter);
    }

    // 배지 24종 데이터 생성
    private List<BadgeItem> getBadgeList() {

        List<BadgeItem> badges = new ArrayList<>();

        badges.add(new BadgeItem("mountain", "산",
                R.drawable.badge_mountain));

        badges.add(new BadgeItem("ocean", "바다",
                R.drawable.badge_ocean));

        badges.add(new BadgeItem("forest", "숲",
                R.drawable.badge_forest));

        badges.add(new BadgeItem("flower", "꽃",
                R.drawable.badge_flower));

        badges.add(new BadgeItem("sunset", "일몰",
                R.drawable.badge_sunset));

        badges.add(new BadgeItem("camping", "캠핑",
                R.drawable.badge_camping));

        badges.add(new BadgeItem("camera", "사진",
                R.drawable.badge_camera));

        badges.add(new BadgeItem("aquarium", "수족관",
                R.drawable.badge_aquarium));

        badges.add(new BadgeItem("animal", "동물",
                R.drawable.badge_animal));

        badges.add(new BadgeItem("walking", "산책",
                R.drawable.badge_walking));

        badges.add(new BadgeItem("heritage", "문화유적",
                R.drawable.badge_heritage));

        badges.add(new BadgeItem("amusement", "놀이공원",
                R.drawable.badge_amusement));

        badges.add(new BadgeItem("library", "도서관",
                R.drawable.badge_library));

        badges.add(new BadgeItem("performance", "공연",
                R.drawable.badge_performance));

        badges.add(new BadgeItem("museum", "미술관",
                R.drawable.badge_museum));

        badges.add(new BadgeItem("night", "야경",
                R.drawable.badge_night));

        badges.add(new BadgeItem("snow", "눈",
                R.drawable.badge_snow));

        badges.add(new BadgeItem("fitness", "운동",
                R.drawable.badge_fitness));

        badges.add(new BadgeItem("cafe", "카페",
                R.drawable.badge_cafe));

        badges.add(new BadgeItem("dessert", "디저트",
                R.drawable.badge_dessert));

        badges.add(new BadgeItem("food", "맛집",
                R.drawable.badge_food));

        badges.add(new BadgeItem("shopping", "쇼핑",
                R.drawable.badge_shopping));

        badges.add(new BadgeItem("gift", "선물",
                R.drawable.badge_gift));

        badges.add(new BadgeItem("trophy", "트로피",
                R.drawable.badge_trophy));

        return badges;
    }

    // 배지 선택 팝업
    private void showBadgeSelector() {

        Dialog dialog = new Dialog(this);

        DialogBadgeSelectorBinding dialogBinding =
                DialogBadgeSelectorBinding.inflate(
                        getLayoutInflater()
                );

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(dialogBinding.getRoot());

        // 이전에 선택한 배지가 있다면 유지
        temporaryBadge = selectedBadge;

        // 배지를 한 줄에 4개씩 표시
        dialogBinding.rvBadgeList.setLayoutManager(
                new GridLayoutManager(this, 4)
        );

        BadgeSelectorAdapter adapter =
                new BadgeSelectorAdapter(
                        getBadgeList(),
                        badge -> {

                            temporaryBadge = badge;

                            dialogBinding.btnConfirmBadge
                                    .setEnabled(true);

                            dialogBinding.btnConfirmBadge
                                    .setText(
                                            " 배지 선택하기"
                                    );
                        }
                );

        dialogBinding.rvBadgeList.setAdapter(adapter);

        // 기존 배지 선택 상태 복원
        if (selectedBadge != null) {

            adapter.setSelectedBadge(selectedBadge.id);

            dialogBinding.btnConfirmBadge.setEnabled(true);

            dialogBinding.btnConfirmBadge.setText(
                    " 배지 선택하기"
            );
        }

        // 닫기 버튼
        dialogBinding.btnCloseBadgeDialog
                .setOnClickListener(v -> dialog.dismiss());

        // 배지 선택 확정
        dialogBinding.btnConfirmBadge.setOnClickListener(v -> {

            if (temporaryBadge == null) {
                return;
            }

            selectedBadge = temporaryBadge;

            // 챌린지 만들기 화면에 배지 표시
            binding.btnSelectBadge.setText("");

            binding.btnSelectBadge.setBackgroundResource(
                    selectedBadge.imageResId
            );

            dialog.dismiss();
        });

        dialog.show();

        // 팝업 크기 및 배경 설정
        Window window = dialog.getWindow();

        if (window != null) {

            window.setBackgroundDrawable(
                    new ColorDrawable(Color.TRANSPARENT)
            );

            int width = (int) (
                    getResources().getDisplayMetrics().widthPixels
                            * 0.92
            );

            window.setLayout(
                    width,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }
    }


    // 챌린지 단계 추가
    private void addChallengeStep() {
        // 최대 5단계 제한
        if (1 + additionalSteps.size() >= MAX_CHALLENGE_STEPS) {
            Toast.makeText(
                    this,
                    "더이상 추가할 수 없어요!",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // 추가 단계 XML을 실제 화면으로 생성
        ItemCreateChallengeStepBinding stepBinding =
                ItemCreateChallengeStepBinding.inflate(
                        getLayoutInflater(),
                        binding.containerChallengeSteps,
                        false
                );

        // 추가 단계 목록에 저장
        additionalSteps.add(stepBinding);

        // 챌린지 만들기 화면에 추가
        binding.containerChallengeSteps.addView(
                stepBinding.getRoot()
        );

        // 삭제 버튼 클릭 이벤트
        stepBinding.btnDeleteStep.setOnClickListener(v ->
                removeChallengeStep(stepBinding)
        );

        // 단계 번호 및 제목 갱신
        updateChallengeSteps();
    }


    // 챌린지 단계 삭제
    private void removeChallengeStep(
            ItemCreateChallengeStepBinding stepBinding) {

        // 화면에서 해당 단계 제거
        binding.containerChallengeSteps.removeView(
                stepBinding.getRoot()
        );

        // 추가 단계 목록에서도 제거
        additionalSteps.remove(stepBinding);

        // 남은 단계 번호 갱신
        updateChallengeSteps();
    }


    // 챌린지 단계 번호 및 유형 갱신
    private void updateChallengeSteps() {

        // 첫 번째 단계 + 추가 단계 개수
        int totalSteps = 1 + additionalSteps.size();

        boolean isMultiChallenge = totalSteps > 1;

        // 첫 번째 단계 제목 변경
        if (isMultiChallenge) {

            binding.tvFirstStepHeader.setText(
                    "1차 챌린지 정보"
            );

            binding.etFirstStepTitle.setVisibility(
                    View.VISIBLE
            );

            binding.etFirstStepTitle.setHint(
                    "1차 챌린지 제목"
            );

        } else {

            binding.tvFirstStepHeader.setText(
                    "챌린지 정보"
            );

            binding.etFirstStepTitle.setVisibility(
                    View.GONE
            );
        }

        // 추가 단계 번호 자동 재정렬
        for (int i = 0; i < additionalSteps.size(); i++) {

            ItemCreateChallengeStepBinding stepBinding =
                    additionalSteps.get(i);

            int stepNumber = i + 2;

            stepBinding.tvStepHeader.setText(
                    stepNumber + "차 챌린지 정보"
            );

            stepBinding.etStepTitle.setHint(
                    stepNumber + "차 챌린지 제목"
            );
        }
    }

}
