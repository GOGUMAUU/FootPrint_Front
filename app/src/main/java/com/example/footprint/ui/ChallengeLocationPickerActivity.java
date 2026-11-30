package com.example.footprint.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.footprint.api.ApiClient;
import com.example.footprint.databinding.ActivityChallengeLocationPickerBinding;
import com.example.footprint.map.FootprintMapController;
import com.kakao.vectormap.LatLng;

import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import android.content.Context;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.footprint.data.model.ApiResponse;
import com.example.footprint.data.model.PlaceSearchResult;

import java.util.ArrayList;
import java.util.List;
import android.util.Log;

public class ChallengeLocationPickerActivity
        extends AppCompatActivity {

    private ActivityChallengeLocationPickerBinding binding;

    private FootprintMapController map;

    private Call<Map<String, String>> reverseCall;

    // 장소 검색 요청
    private Call<ApiResponse<List>> searchCall;

    // 검색 결과 Adapter
    private PlaceSearchAdapter searchAdapter;

    private double selectedLatitude;
    private double selectedLongitude;

    private String selectedPlaceName = "";
    private String selectedAddress = "";

    private boolean locationReady = false;

    private static final int CHALLENGE_RADIUS_METERS = 200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityChallengeLocationPickerBinding.inflate(
                getLayoutInflater()
        );

        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnConfirmLocation.setOnClickListener(
                v -> confirmLocation()
        );

        binding.btnConfirmLocation.setOnClickListener(
                v -> confirmLocation()
        );

        setupSearch();

        setupMap();
    }

    // 장소 검색 기능 초기화
    private void setupSearch() {

        searchAdapter = new PlaceSearchAdapter(
                place -> selectSearchPlace(place)
        );

        binding.rvPlaceSearchResults.setLayoutManager(
                new LinearLayoutManager(this)
        );

        binding.rvPlaceSearchResults.setAdapter(searchAdapter);

        // 검색 버튼 클릭
        binding.btnSearchPlace.setOnClickListener(
                v -> searchPlaces()
        );

        // 키보드의 검색 버튼 클릭
        binding.etPlaceSearch.setOnEditorActionListener(
                (v, actionId, event) -> {

                    if (actionId == EditorInfo.IME_ACTION_SEARCH) {

                        searchPlaces();
                        return true;
                    }

                    return false;
                }
        );
    }

    // 장소 검색 API 호출
    private void searchPlaces() {

        String keyword = binding.etPlaceSearch
                .getText()
                .toString()
                .trim();

        if (keyword.isEmpty()) {

            Toast.makeText(
                    this,
                    "검색어를 입력해 주세요.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        hideKeyboard();

        // 이전 검색 요청 취소
        if (searchCall != null) {
            searchCall.cancel();
        }

        // 이전 검색 결과 숨기기
        binding.rvPlaceSearchResults.setVisibility(View.GONE);

        searchAdapter.setPlaces(new ArrayList<>());

        searchCall = ApiClient.get().searchPlaces(keyword);

        searchCall.enqueue(new Callback<ApiResponse<List>>() {

            @Override
            public void onResponse(
                    @NonNull Call<ApiResponse<List>> call,
                    @NonNull Response<ApiResponse<List>> response
            ) {

                if (isDestroyed()
                        || isFinishing()
                        || call.isCanceled()
                        || call != searchCall) {
                    return;
                }

                Log.d("PlaceSearch", "HTTP 상태 코드: " + response.code());

                if (response.body() != null) {
                    Log.d("PlaceSearch", "success: " + response.body().isSuccess());
                    Log.d("PlaceSearch", "message: " + response.body().getMessage());
                    Log.d("PlaceSearch", "data: " + response.body().getData());
                }

                if (response.errorBody() != null) {
                    try {
                        Log.e("PlaceSearch",
                                "오류 응답: " + response.errorBody().string());
                    } catch (Exception e) {
                        Log.e("PlaceSearch", "오류 응답 읽기 실패", e);
                    }
                }

                if (!response.isSuccessful()
                        || response.body() == null
                        || !response.body().isSuccess()) {

                    Toast.makeText(
                            ChallengeLocationPickerActivity.this,
                            "장소 검색에 실패했어요.",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                List rawPlaces = response.body().getData();

                List<PlaceSearchResult> places =
                        new ArrayList<>();

                if (rawPlaces != null) {

                    for (Object item : rawPlaces) {

                        if (!(item instanceof Map)) {
                            continue;
                        }

                        Map<?, ?> data = (Map<?, ?>) item;

                        try {

                            double latitude = Double.parseDouble(
                                    String.valueOf(data.get("latitude"))
                            );

                            double longitude = Double.parseDouble(
                                    String.valueOf(data.get("longitude"))
                            );

                            // 잘못된 좌표 제외
                            if (Double.isNaN(latitude)
                                    || Double.isNaN(longitude)
                                    || Math.abs(latitude) > 90
                                    || Math.abs(longitude) > 180) {
                                continue;
                            }

                            PlaceSearchResult place =
                                    new PlaceSearchResult(
                                            getSearchString(data, "placeName"),
                                            getSearchString(data, "addressName"),
                                            getSearchString(data, "roadAddressName"),
                                            latitude,
                                            longitude,
                                            getSearchString(data, "categoryName")
                                    );

                            if (!isEmpty(place.placeName)) {
                                places.add(place);
                            }

                        } catch (NumberFormatException e) {

                            // 좌표가 잘못된 검색 결과는 제외
                        }
                    }
                }

                if (places.isEmpty()) {

                    binding.rvPlaceSearchResults
                            .setVisibility(View.GONE);

                    Toast.makeText(
                            ChallengeLocationPickerActivity.this,
                            "검색 결과가 없어요.",
                            Toast.LENGTH_SHORT
                    ).show();

                    return;
                }

                searchAdapter.setPlaces(places);

                binding.rvPlaceSearchResults
                        .setVisibility(View.VISIBLE);

                binding.rvPlaceSearchResults.scrollToPosition(0);
            }

            @Override
            public void onFailure(
                    @NonNull Call<ApiResponse<List>> call,
                    @NonNull Throwable t
            ) {

                if (isDestroyed()
                        || isFinishing()
                        || call.isCanceled()
                        || call != searchCall) {
                    return;
                }

                Toast.makeText(
                        ChallengeLocationPickerActivity.this,
                        "장소 검색 중 오류가 발생했어요.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    // 검색 결과의 문자열 필드 가져오기
    private String getSearchString(
            Map<?, ?> data,
            String key
    ) {

        Object value = data.get(key);

        if (value == null) {
            return "";
        }

        String text = String.valueOf(value);

        return "null".equals(text) ? "" : text;
    }

    // 검색 결과에서 장소 선택
    private void selectSearchPlace(PlaceSearchResult place) {

        if (map == null || !map.isReady()) {

            Toast.makeText(
                    this,
                    "지도를 불러오는 중이에요.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // 이전 주소 조회 요청 취소
        if (reverseCall != null) {

            reverseCall.cancel();
            reverseCall = null;
        }

        // 검색 결과 목록 숨기기
        binding.rvPlaceSearchResults.setVisibility(View.GONE);

        binding.etPlaceSearch.setText(place.placeName);

        binding.etPlaceSearch.clearFocus();

        hideKeyboard();

        // 검색 결과의 좌표로 지도 이동
        map.moveCamera(place.latitude, place.longitude, 16);

        // 검색한 장소 기준으로 인증 범위 갱신
        map.showChallengeRadius(
                place.latitude,
                place.longitude,
                CHALLENGE_RADIUS_METERS
        );

        // 선택한 장소 정보 저장
        selectedLatitude = place.latitude;
        selectedLongitude = place.longitude;

        selectedPlaceName = place.placeName;
        selectedAddress = place.getDisplayAddress();

        // 하단 선택 장소 정보 갱신
        binding.tvSelectedPlaceName.setText(
                selectedPlaceName
        );

        binding.tvSelectedPlaceAddress.setText(
                selectedAddress
        );

        locationReady = true;

        binding.btnConfirmLocation.setEnabled(true);
        binding.btnConfirmLocation.setAlpha(1.0f);
    }

    // 검색 후 키보드 숨기기
    private void hideKeyboard() {

        InputMethodManager imm =
                (InputMethodManager) getSystemService(
                        Context.INPUT_METHOD_SERVICE
                );

        if (imm != null) {

            imm.hideSoftInputFromWindow(
                    binding.etPlaceSearch.getWindowToken(),
                    0
            );
        }
    }
    // 지도 초기화
    private void setupMap() {

        map = new FootprintMapController(
                this,
                binding.challengeMapView
        );

        // 지도 이동 완료 시 주소 조회
        map.setOnCameraIdleListener((center, zoom) -> {

            loadPlaceInformation(
                    center.getLatitude(),
                    center.getLongitude()
            );
        });

        map.start(() -> {

            map.resetZoomRange();
            map.clearRadiusLimit();

            // 초기 지도 중심 위치
            double latitude = getIntent().getDoubleExtra(
                    "latitude", 37.5665
            );

            double longitude = getIntent().getDoubleExtra(
                    "longitude", 126.9780
            );

            map.moveCamera(latitude, longitude, 16);

            // moveCamera는 idle 이벤트를 무시하므로
            // 최초 주소를 직접 조회
            loadPlaceInformation(latitude, longitude);
        });
    }

    // 좌표를 장소명 및 주소로 변환
    private void loadPlaceInformation(
            double latitude, double longitude) {

        selectedLatitude = latitude;
        selectedLongitude = longitude;

        // 인증 반경 200m 표시
        if (map != null && map.isReady()) {
            map.showChallengeRadius(
                    latitude,
                    longitude,
                    CHALLENGE_RADIUS_METERS
            );
        }

        locationReady = false;

        binding.btnConfirmLocation.setEnabled(false);
        binding.btnConfirmLocation.setAlpha(0.5f);

        binding.tvSelectedPlaceName.setText(
                "장소 정보를 불러오는 중..."
        );

        binding.tvSelectedPlaceAddress.setText("");

        // 이전 주소 조회 요청 취소
        if (reverseCall != null) {
            reverseCall.cancel();
        }

        reverseCall = ApiClient.get().reverseGeocode(
                latitude,
                longitude
        );

        reverseCall.enqueue(new Callback<Map<String, String>>() {

            @Override
            public void onResponse(
                    @NonNull Call<Map<String, String>> call,
                    @NonNull Response<Map<String, String>> response
            ) {

                if (isDestroyed()
                        || isFinishing()
                        || call.isCanceled()
                        || call != reverseCall) {
                    return;
                }

                if (!response.isSuccessful()
                        || response.body() == null) {

                    showLocationError();
                    return;
                }

                Map<String, String> result = response.body();

                selectedPlaceName = result.get("name");
                selectedAddress = result.get("roadAddress");

                // 도로명 주소가 없으면 지번 주소 사용
                if (isEmpty(selectedAddress)) {
                    selectedAddress = result.get("address");
                }

                // 장소명이 없으면 display 사용
                if (isEmpty(selectedPlaceName)) {
                    selectedPlaceName = result.get("display");
                }

                if (isEmpty(selectedPlaceName)) {
                    selectedPlaceName = selectedAddress;
                }

                if (isEmpty(selectedPlaceName)) {
                    showLocationError();
                    return;
                }

                if (isEmpty(selectedAddress)) {
                    selectedAddress = "";
                }

                binding.tvSelectedPlaceName.setText(
                        selectedPlaceName
                );

                binding.tvSelectedPlaceAddress.setText(
                        selectedAddress
                );

                locationReady = true;

                binding.btnConfirmLocation.setEnabled(true);
                binding.btnConfirmLocation.setAlpha(1.0f);
            }

            @Override
            public void onFailure(
                    @NonNull Call<Map<String, String>> call,
                    @NonNull Throwable t
            ) {

                if (isDestroyed()
                        || isFinishing()
                        || call.isCanceled()
                        || call != reverseCall) {
                    return;
                }

                showLocationError();
            }
        });
    }

    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    // 장소 조회 실패 처리
    private void showLocationError() {

        locationReady = false;

        binding.tvSelectedPlaceName.setText(
                "장소 정보를 찾을 수 없어요"
        );

        binding.tvSelectedPlaceAddress.setText(
                "지도를 움직여 다른 장소를 선택해 주세요."
        );

        binding.btnConfirmLocation.setEnabled(false);
        binding.btnConfirmLocation.setAlpha(0.5f);
    }

    // 선택한 장소를 이전 화면으로 전달
    private void confirmLocation() {

        if (!locationReady || !map.isReady()) {
            return;
        }

        LatLng center = map.getCenter();

        if (center == null) {
            return;
        }

        // 지도 중심과 조회한 좌표가 일치하는지 확인
        if (Math.abs(center.getLatitude()
                - selectedLatitude) > 0.000001
                || Math.abs(center.getLongitude()
                - selectedLongitude) > 0.000001) {

            loadPlaceInformation(
                    center.getLatitude(),
                    center.getLongitude()
            );

            Toast.makeText(
                    this,
                    "장소 정보를 확인하고 다시 선택해 주세요.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent result = new Intent();

        result.putExtra("placeName", selectedPlaceName);
        result.putExtra("address", selectedAddress);
        result.putExtra("latitude", selectedLatitude);
        result.putExtra("longitude", selectedLongitude);

        setResult(RESULT_OK, result);

        finish();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (map != null) {
            map.resume();
        }
    }

    @Override
    protected void onPause() {

        if (map != null) {
            map.pause();
        }

        super.onPause();
    }

    @Override
    protected void onDestroy() {

        // 장소 검색 요청 취소
        if (searchCall != null) {
            searchCall.cancel();
        }

        // 주소 조회 요청 취소
        if (reverseCall != null) {
            reverseCall.cancel();
        }

        if (map != null) {
            map.setOnCameraIdleListener(null);
        }

        super.onDestroy();
    }
}
