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
import android.content.Intent;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.footprint.data.model.ChallengeLocation;
import com.example.footprint.databinding.ItemCreateChallengeStepBinding;
import com.example.footprint.R;
import com.example.footprint.data.model.BadgeItem;
import com.example.footprint.databinding.ActivityCreateChallengeBinding;
import com.example.footprint.databinding.DialogBadgeSelectorBinding;
import com.example.footprint.ui.BadgeSelectorAdapter;
import com.example.footprint.api.ApiClient;
import com.example.footprint.data.model.CreateChallengeRequest;
import com.example.footprint.data.model.CreateChallengeResponse;
import com.google.gson.JsonObject;
import com.google.gson.Gson;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;



import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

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
    // 첫 번째 챌린지 인증 장소
    private ChallengeLocation firstStepLocation;
    // 추가 단계별 인증 장소 저장
    private final Map<ItemCreateChallengeStepBinding, ChallengeLocation>
            additionalStepLocations = new HashMap<>();

    // 현재 펼쳐진 단계 (0: 첫 번째, -1: 모두 접힘)
    private int expandedStep = 0;

    // 현재 지도에서 장소를 선택 중인 추가 단계
// null이면 첫 번째 단계
    private ItemCreateChallengeStepBinding pickingStep = null;

    // 생성 요청 중복 방지
    private boolean isSubmitting = false;

    // 장소 선택 화면의 결과 받기
    private final ActivityResultLauncher<Intent> locationPickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        ItemCreateChallengeStepBinding targetStep = pickingStep;
                        pickingStep = null;

                        if (result.getResultCode() != RESULT_OK
                                || result.getData() == null) {
                            return;
                        }

                        Intent data = result.getData();

                        ChallengeLocation location = new ChallengeLocation(
                                data.getStringExtra("placeName"),
                                data.getStringExtra("address"),
                                data.getDoubleExtra("latitude", 0),
                                data.getDoubleExtra("longitude", 0)
                        );

                        if (targetStep == null) {

                            // 첫 번째 단계
                            firstStepLocation = location;

                            binding.tvFirstStepLocation.setText(
                                    location.placeName + "\n" + location.address
                            );

                            binding.btnSelectFirstLocation.setText(
                                    "인증 장소 변경"
                            );

                            binding.layoutFirstLocationName.setVisibility(
                                    View.VISIBLE
                            );

                            binding.etFirstLocationName.setText(
                                    location.placeName
                            );

                            // 지역을 아직 안 골랐으면 첫 장소 주소로 자동 선택
                            autoSelectRegion(location.address);

                        } else if (additionalSteps.contains(targetStep)) {

                            // 추가 단계
                            additionalStepLocations.put(targetStep, location);

                            targetStep.tvStepLocation.setText(
                                    location.placeName + "\n" + location.address
                            );

                            targetStep.btnSelectStepLocation.setText(
                                    "인증 장소 변경"
                            );

                            targetStep.layoutStepLocationName.setVisibility(
                                    View.VISIBLE
                            );

                            targetStep.etStepLocationName.setText(
                                    location.placeName
                            );
                        }

                        updateExpandedSteps();
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityCreateChallengeBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        // 뒤로가기
        binding.btnBack.setOnClickListener(v -> finish());

        // 지역 선택
        setupRegionSpinner();

        // 배지 선택
        binding.btnSelectBadge.setOnClickListener(
                v -> showBadgeSelector()
        );

        // 챌린지 단계 추가
        binding.btnAddStep.setOnClickListener(
                v -> addChallengeStep()
        );

        // 첫 번째 단계 토글
        binding.layoutFirstStepHeader.setOnClickListener(
                v -> toggleStep(0)
        );

        binding.tvFirstStepSummary.setOnClickListener(
                v -> toggleStep(0)
        );

        // 인증 장소 선택 버튼
        binding.btnSelectFirstLocation.setOnClickListener(
                v -> openLocationPicker(null)
        );

        // 인증 장소 표시 영역
        binding.layoutFirstStepLocation.setOnClickListener(
                v -> openLocationPicker(null)
        );

        // 인증 장소 이름 수정
        binding.etFirstLocationName.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start,
                            int count, int after
                    ) {}

                    @Override
                    public void onTextChanged(
                            CharSequence s, int start,
                            int before, int count
                    ) {
                        if (firstStepLocation == null) {
                            return;
                        }

                        firstStepLocation = new ChallengeLocation(
                                s.toString(),
                                firstStepLocation.address,
                                firstStepLocation.latitude,
                                firstStepLocation.longitude
                        );

                        binding.tvFirstStepLocation.setText(
                                firstStepLocation.placeName + "\n"
                                        + firstStepLocation.address
                        );
                    }

                    @Override
                    public void afterTextChanged(Editable s) {}
                }
        );

        updateChallengeSteps();

        // 챌린지 만들기 버튼
        binding.btnSubmitChallenge.setOnClickListener(
                v -> submitChallenge()
        );
    }
    private void openLocationPicker(
            ItemCreateChallengeStepBinding stepBinding
    ) {

        pickingStep = stepBinding;

        ChallengeLocation location;

        if (stepBinding == null) {
            location = firstStepLocation;
        } else {
            location = additionalStepLocations.get(stepBinding);
        }

        Intent intent = new Intent(
                CreateChallengeActivity.this,
                ChallengeLocationPickerActivity.class
        );

        // 기존에 선택한 장소가 있으면 해당 좌표에서 시작
        if (location != null) {
            intent.putExtra("latitude", location.latitude);
            intent.putExtra("longitude", location.longitude);
        }

        locationPickerLauncher.launch(intent);
    }

    /** "서울 성북구 …", "경기도 성남시 …", "전북특별자치도 …" → 스피너의 지역 */
    private void autoSelectRegion(String address) {
        if (address == null || binding.spinnerRegion.getSelectedItemPosition() > 0) return;
        String a = address.trim();
        String[][] map = {
                {"서울", "서울"}, {"경기", "경기"}, {"인천", "인천"}, {"강원", "강원"},
                {"충북", "충북"}, {"충청북", "충북"}, {"충남", "충남"}, {"충청남", "충남"},
                {"대전", "대전"}, {"세종", "세종"},
                {"전북", "전북"}, {"전라북", "전북"}, {"전남", "전남"}, {"전라남", "전남"}, {"광주", "광주"},
                {"경북", "경북"}, {"경상북", "경북"}, {"경남", "경남"}, {"경상남", "경남"},
                {"대구", "대구"}, {"울산", "울산"}, {"부산", "부산"}, {"제주", "제주"}
        };
        for (String[] m : map) {
            if (!a.startsWith(m[0])) continue;
            android.widget.SpinnerAdapter adapter = binding.spinnerRegion.getAdapter();
            for (int i = 1; i < adapter.getCount(); i++) {
                if (m[1].equals(adapter.getItem(i))) { binding.spinnerRegion.setSelection(i); return; }
            }
        }
    }

    /** 지역 칸이 화면 위로 스크롤돼 안 보일 때: 그 칸으로 올려 주고 목록을 펼침 */
    private void scrollToRegion() {
        android.view.ViewParent p = binding.spinnerRegion.getParent();
        while (p != null && !(p instanceof android.widget.ScrollView)) p = p.getParent();
        if (p != null) {
            int top = binding.spinnerRegion.getTop() - (int) (40 * getResources().getDisplayMetrics().density);
            ((android.widget.ScrollView) p).smoothScrollTo(0, Math.max(0, top));
        }
        binding.spinnerRegion.postDelayed(() -> binding.spinnerRegion.performClick(), 350);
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

    // 배지 28종 데이터 생성
    private List<BadgeItem> getBadgeList() {

        List<BadgeItem> badges = new ArrayList<>();

        badges.add(new BadgeItem("mascot1", "새싹이-반짝",
                R.drawable.badge_mascot1));

        badges.add(new BadgeItem("mascot2", "새싹이-쿨",
                R.drawable.badge_mascot2));

        badges.add(new BadgeItem("mascot3", "새싹이-사랑",
                R.drawable.badge_mascot3));

        badges.add(new BadgeItem("mascot4", "새싹이-잠",
                R.drawable.badge_mascot4));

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

        ItemCreateChallengeStepBinding stepBinding =
                ItemCreateChallengeStepBinding.inflate(
                        getLayoutInflater(),
                        binding.containerChallengeSteps,
                        false
                );

        additionalSteps.add(stepBinding);

        binding.containerChallengeSteps.addView(
                stepBinding.getRoot()
        );

        // 삭제 버튼
        stepBinding.btnDeleteStep.setOnClickListener(
                v -> removeChallengeStep(stepBinding)
        );

        // 단계 헤더 클릭
        stepBinding.layoutStepHeader.setOnClickListener(
                v -> toggleStep(additionalSteps.indexOf(stepBinding) + 1)
        );

        // 접힌 요약 영역 클릭
        stepBinding.tvStepSummary.setOnClickListener(
                v -> toggleStep(additionalSteps.indexOf(stepBinding) + 1)
        );

        // 지도 선택 버튼
        stepBinding.btnSelectStepLocation.setOnClickListener(
                v -> openLocationPicker(stepBinding)
        );

        // 인증 장소 영역
        stepBinding.layoutStepLocation.setOnClickListener(
                v -> openLocationPicker(stepBinding)
        );

        // 인증 장소 이름 수정
        stepBinding.etStepLocationName.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s, int start,
                            int count, int after
                    ) {}

                    @Override
                    public void onTextChanged(
                            CharSequence s, int start,
                            int before, int count
                    ) {

                        ChallengeLocation oldLocation =
                                additionalStepLocations.get(stepBinding);

                        if (oldLocation == null) {
                            return;
                        }

                        ChallengeLocation newLocation =
                                new ChallengeLocation(
                                        s.toString(),
                                        oldLocation.address,
                                        oldLocation.latitude,
                                        oldLocation.longitude
                                );

                        additionalStepLocations.put(
                                stepBinding,
                                newLocation
                        );

                        stepBinding.tvStepLocation.setText(
                                newLocation.placeName + "\n"
                                        + newLocation.address
                        );
                    }

                    @Override
                    public void afterTextChanged(Editable s) {}
                }
        );

        // 새로 추가한 단계 자동 펼치기
        expandedStep = additionalSteps.size();

        updateChallengeSteps();
    }


    // 챌린지 단계 삭제
    private void removeChallengeStep(
            ItemCreateChallengeStepBinding stepBinding
    ) {

        int removedIndex = additionalSteps.indexOf(stepBinding);

        if (removedIndex < 0) {
            return;
        }

        int removedStep = removedIndex + 1;

        binding.containerChallengeSteps.removeView(
                stepBinding.getRoot()
        );

        additionalSteps.remove(stepBinding);

        additionalStepLocations.remove(stepBinding);

        // 펼쳐진 단계가 삭제되면 이전 단계 펼치기
        if (expandedStep == removedStep) {

            expandedStep = removedStep - 1;

        } else if (expandedStep > removedStep) {

            expandedStep--;
        }

        // 첫 번째 단계만 남으면 자동으로 펼치기
        if (additionalSteps.isEmpty()) {
            expandedStep = 0;
        }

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
        updateExpandedSteps();
    }

    private void toggleStep(int stepIndex) {

        if (expandedStep == stepIndex) {

            // 이미 펼쳐진 단계를 누르면 접기
            expandedStep = -1;

        } else {

            // 다른 단계 펼치기
            expandedStep = stepIndex;
        }

        updateExpandedSteps();
    }
    private void updateExpandedSteps() {

        // 첫 번째 단계
        boolean firstExpanded = expandedStep == 0;

        binding.layoutFirstStepContent.setVisibility(
                firstExpanded ? View.VISIBLE : View.GONE
        );

        binding.tvFirstStepSummary.setVisibility(
                firstExpanded ? View.GONE : View.VISIBLE
        );

        binding.ivFirstStepToggle.setRotation(
                firstExpanded ? 180f : 0f
        );

        String firstTitle;

        if (additionalSteps.isEmpty()) {
            firstTitle = binding.etChallengeTitle.getText().toString();
        } else {
            firstTitle = binding.etFirstStepTitle.getText().toString();
        }

        binding.tvFirstStepSummary.setText(
                createStepSummary(firstTitle, firstStepLocation)
        );

        // 추가 단계
        for (int i = 0; i < additionalSteps.size(); i++) {

            ItemCreateChallengeStepBinding stepBinding =
                    additionalSteps.get(i);

            boolean expanded = expandedStep == i + 1;

            stepBinding.layoutStepContent.setVisibility(
                    expanded ? View.VISIBLE : View.GONE
            );

            stepBinding.tvStepSummary.setVisibility(
                    expanded ? View.GONE : View.VISIBLE
            );

            stepBinding.ivStepToggle.setRotation(
                    expanded ? 180f : 0f
            );

            ChallengeLocation location =
                    additionalStepLocations.get(stepBinding);

            stepBinding.tvStepSummary.setText(
                    createStepSummary(
                            stepBinding.etStepTitle.getText().toString(),
                            location
                    )
            );
        }
    }

    private String createStepSummary(
            String title,
            ChallengeLocation location
    ) {

        String summaryTitle = title.trim().isEmpty()
                ? "제목 미입력"
                : title.trim();

        String summaryLocation;

        if (location == null) {

            summaryLocation = "인증 장소 미선택";

        } else if (location.placeName == null
                || location.placeName.trim().isEmpty()) {

            summaryLocation = "인증 장소 이름 미입력";

        } else {

            summaryLocation = location.placeName;
        }

        return summaryTitle + "\n" + summaryLocation;
    }


    // 챌린지 생성 요청
    private void submitChallenge() {

        if (isSubmitting) {
            return;
        }

        CreateChallengeRequest request = buildCreateRequest();

        // 입력값 오류 (Toast는 buildCreateRequest에서 표시)
        if (request == null) {
            return;
        }

        setSubmitting(true);

        ApiClient.get().createChallenge(request).enqueue(
                new Callback<CreateChallengeResponse>() {

                    @Override
                    public void onResponse(
                            Call<CreateChallengeResponse> call,
                            Response<CreateChallengeResponse> response
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        if (response.isSuccessful()) {

                            Toast.makeText(
                                    CreateChallengeActivity.this,
                                    "챌린지를 만들었어요!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            // 목록 화면은 onResume에서 새로고침됨
                            setResult(RESULT_OK);
                            finish();
                            return;
                        }

                        setSubmitting(false);

                        Toast.makeText(
                                CreateChallengeActivity.this,
                                parseErrorMessage(response),
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onFailure(
                            Call<CreateChallengeResponse> call,
                            Throwable t
                    ) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        setSubmitting(false);

                        Toast.makeText(
                                CreateChallengeActivity.this,
                                "네트워크 오류가 발생했어요. 다시 시도해 주세요.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

    // 입력값 검증 후 요청 객체 생성 (오류 시 null)
    private CreateChallengeRequest buildCreateRequest() {

        if (selectedBadge == null) {
            showToast("보상 배지를 선택해 주세요.");
            return null;
        }

        if (binding.spinnerRegion.getSelectedItemPosition() <= 0
                && firstStepLocation != null) {
            autoSelectRegion(firstStepLocation.address);
        }
        if (binding.spinnerRegion.getSelectedItemPosition() <= 0) {
            showToast("지역을 선택해 주세요.");
            scrollToRegion();
            return null;
        }

        String region =
                binding.spinnerRegion.getSelectedItem().toString();

        String title =
                binding.etChallengeTitle.getText().toString().trim();

        if (title.isEmpty()) {
            showToast("챌린지 제목을 입력해 주세요.");
            return null;
        }

        if (title.length() > 100) {
            showToast("챌린지 제목은 100자 이하로 입력해 주세요.");
            return null;
        }

        String description =
                binding.etChallengeDescription.getText().toString().trim();

        boolean isMulti = !additionalSteps.isEmpty();

        List<CreateChallengeRequest.Step> steps = new ArrayList<>();

        // 1차
        String firstTitle = isMulti
                ? binding.etFirstStepTitle.getText().toString().trim()
                : title;

        CreateChallengeRequest.Step firstStep =
                createStep(1, isMulti, firstTitle, firstStepLocation);

        if (firstStep == null) {
            return null;
        }

        steps.add(firstStep);

        // 2차 이후
        for (int i = 0; i < additionalSteps.size(); i++) {

            ItemCreateChallengeStepBinding stepBinding =
                    additionalSteps.get(i);

            CreateChallengeRequest.Step step = createStep(
                    i + 2,
                    true,
                    stepBinding.etStepTitle.getText().toString().trim(),
                    additionalStepLocations.get(stepBinding)
            );

            if (step == null) {
                return null;
            }

            steps.add(step);
        }

        return new CreateChallengeRequest(
                selectedBadge.id,
                region,
                title,
                description.isEmpty() ? null : description,
                steps
        );
    }

    // 차수 검증 및 생성 (오류 시 해당 차수를 펼치고 null 반환)
    private CreateChallengeRequest.Step createStep(
            int stepNumber,
            boolean isMulti,
            String stepTitle,
            ChallengeLocation location
    ) {
        String prefix = isMulti ? stepNumber + "차 " : "";

        if (isMulti && stepTitle.isEmpty()) {
            openStepWithError(stepNumber, prefix + "챌린지 제목을 입력해 주세요.");
            return null;
        }

        if (stepTitle.length() > 100) {
            openStepWithError(stepNumber, prefix + "챌린지 제목은 100자 이하로 입력해 주세요.");
            return null;
        }

        if (location == null) {
            openStepWithError(stepNumber, prefix + "인증 장소를 선택해 주세요.");
            return null;
        }

        String placeName = location.placeName == null
                ? ""
                : location.placeName.trim();

        if (placeName.isEmpty()) {
            openStepWithError(stepNumber, prefix + "인증 장소 이름을 입력해 주세요.");
            return null;
        }

        String address = location.address == null
                ? ""
                : location.address.trim();

        if (address.isEmpty()) {
            openStepWithError(
                    stepNumber,
                    prefix + "주소를 확인할 수 없는 장소예요. 다른 위치를 선택해 주세요."
            );
            return null;
        }

        return new CreateChallengeRequest.Step(
                stepTitle,
                placeName,
                address,
                location.latitude,
                location.longitude
        );
    }

    private void openStepWithError(int stepNumber, String message) {
        expandedStep = stepNumber - 1;
        updateExpandedSteps();
        showToast(message);
    }

    private void setSubmitting(boolean submitting) {
        isSubmitting = submitting;
        binding.btnSubmitChallenge.setEnabled(!submitting);
        binding.btnSubmitChallenge.setAlpha(submitting ? 0.5f : 1f);
        binding.btnSubmitChallenge.setText(
                submitting ? "만드는 중..." : "챌린지 만들기"
        );
    }

    // 서버 오류 메시지 추출 ({"code": ..., "message": ...})
    private String parseErrorMessage(Response<?> response) {

        if (response.code() == 401) {
            return "로그인이 필요해요. 다시 로그인해 주세요.";
        }

        try {
            if (response.errorBody() != null) {
                JsonObject json = new Gson().fromJson(
                        response.errorBody().string(),
                        JsonObject.class
                );

                if (json.has("message")
                        && !json.get("message").isJsonNull()) {
                    return json.get("message").getAsString();
                }
            }
        } catch (Exception ignored) {
        }

        return "챌린지를 만들지 못했어요. (" + response.code() + ")";
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

}
