package com.example.footprint.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.footprint.R;
import com.example.footprint.api.ApiClient;
import com.example.footprint.data.model.MapFilterState;
import com.example.footprint.databinding.ActivityProfileMapBinding;
import com.example.footprint.map.FootprintMapController;
import com.example.footprint.data.model.Guestbook;
import com.example.footprint.util.AppConfig;
import com.kakao.vectormap.KakaoMap;
import com.kakao.vectormap.KakaoMapReadyCallback;
import com.kakao.vectormap.LatLng;
import com.kakao.vectormap.MapLifeCycleCallback;
import com.kakao.vectormap.camera.CameraUpdateFactory;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileMapActivity extends AppCompatActivity {
    private ActivityProfileMapBinding binding;
    private FootprintMapController map;
    private MapFilterState filterState = new MapFilterState();

    private long targetUserId = -1L;
    private Call<List<Guestbook>> boundsCall;

    private final Handler reloadHandler = new Handler(Looper.getMainLooper());
    private final Runnable reloadRunnable = this::loadUserGuestbooks;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileMapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        targetUserId = getIntent().getLongExtra("TARGET_USER_ID", -1L);
        String nickname = getIntent().getStringExtra("TARGET_USER_NICKNAME");
        if (nickname != null && !nickname.isEmpty()) {
            setTitle(nickname + "님의 발자국");
            binding.tvTitle.setText(nickname + "님의 지도");
        }

        map = new FootprintMapController(this, binding.profileMapView);
        map.setOnGuestbookClickListener(this::openGuestbook);
        // 상세 열람은 서버가 현재 위치로 거리 검증 → 위치를 꼭 같이 보내야 함
        map.setOnClusterClickListener(cluster -> withCurrentLocation((lat, lng) ->
                GuestbookBoardSheet.show(getSupportFragmentManager(),
                        cluster.getClusterIds(), lat, lng, cluster.getLocationName(), false)));
        map.setOnCameraIdleListener((center, zoom) -> scheduleReload());
        map.start(() -> {
            map.resetZoomRange();
            map.clearRadiusLimit();
            map.moveCamera(36.35, 127.8, (int) Math.round(AppConfig.ZOOM_COUNTRY));
            loadUserGuestbooks();
        });
    }
    private void scheduleReload() {
        reloadHandler.removeCallbacks(reloadRunnable);
        reloadHandler.postDelayed(reloadRunnable, 250L);
    }

    private void loadUserGuestbooks() {
        if (!map.isReady() || targetUserId <= 0) return;

        double[] bounds = map.estimateVisibleBounds();
        if (bounds == null) return;
        int zoom = map.getZoomLevel();

        if (boundsCall != null && !boundsCall.isCanceled()) boundsCall.cancel();
        boundsCall = ApiClient.get().getGuestbooksInBounds(
                "user",
                targetUserId,
                zoom,
                bounds[0],
                bounds[1],
                bounds[2],
                bounds[3],
                filterState.getPeriod(),
                filterState.getAgeGroup(),
                com.example.footprint.util.MapPrefs.pick(this),
                null // 남의 지도에는 편지 필터 없음
        );

        boundsCall.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<List<Guestbook>> call, @NonNull Response<List<Guestbook>> response) {
                if (isDestroyed() || call.isCanceled()) return;
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(ProfileMapActivity.this, "방명록을 불러오지 못했습니다.", Toast.LENGTH_SHORT).show();
                    return;
                }
                map.showGuestbooks(response.body());
            }

            @Override
            public void onFailure(@NonNull Call<List<Guestbook>> call, @NonNull Throwable t) {
                if (isDestroyed() || call.isCanceled()) return;
                Toast.makeText(ProfileMapActivity.this, "조회 실패: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void openGuestbook(Guestbook g) {
        withCurrentLocation((lat, lng) -> com.example.footprint.ui.GuestbookDetailDialog.open(
                getSupportFragmentManager(), g.getId(), lat, lng,
                g.getLocationName(), g.getCreatedAt()));
    }

    private interface LocationReady { void run(Double lat, Double lng); }

    /** 현재 위치를 한 번 구해서 넘김. 권한/위치가 없으면 null (내 글은 서버가 위치 없이도 열어줌) */
    @android.annotation.SuppressLint("MissingPermission")
    private void withCurrentLocation(LocationReady then) {
        boolean granted = androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED
                || androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (!granted) { then.run(null, null); return; }
        com.google.android.gms.location.FusedLocationProviderClient client =
                com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(this);
        client.getCurrentLocation(com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener(this, loc -> {
                    if (isFinishing() || isDestroyed()) return;
                    if (loc != null) { then.run(loc.getLatitude(), loc.getLongitude()); return; }
                    client.getLastLocation().addOnSuccessListener(this, last -> {
                        if (isFinishing() || isDestroyed()) return;
                        if (last != null) then.run(last.getLatitude(), last.getLongitude());
                        else then.run(null, null);
                    });
                })
                .addOnFailureListener(this, e -> { if (!isFinishing() && !isDestroyed()) then.run(null, null); });
    }

    // ───────────────────────── 생명주기 관리 ─────────────────────────

    @Override
    protected void onResume() {
        super.onResume();
        map.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        map.pause();
    }

    @Override
    protected void onDestroy() {
        reloadHandler.removeCallbacks(reloadRunnable);
        if (boundsCall != null && !boundsCall.isCanceled()) boundsCall.cancel();
        super.onDestroy();
    }
}
