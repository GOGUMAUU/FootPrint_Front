package com.example.footprint.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.RoundedCorners;
import com.example.footprint.R;
import com.example.footprint.api.ApiClient;
import com.example.footprint.data.model.Guestbook;
import com.example.footprint.databinding.ActivityCreateGuestbookBinding;
import com.example.footprint.util.AppConfig;
import com.example.footprint.security.TokenManager;
import com.example.footprint.util.ImageCompressor;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.kakao.vectormap.KakaoMap;
import com.kakao.vectormap.KakaoMapReadyCallback;
import com.kakao.vectormap.LatLng;
import com.kakao.vectormap.MapLifeCycleCallback;
import com.kakao.vectormap.camera.CameraUpdateFactory;
import com.kakao.vectormap.label.Label;
import com.kakao.vectormap.label.LabelLayer;
import com.kakao.vectormap.label.LabelOptions;
import com.kakao.vectormap.label.LabelStyle;

import com.kakao.vectormap.shape.DotPoints;
import com.kakao.vectormap.shape.Polygon;
import com.kakao.vectormap.shape.PolygonOptions;
import com.kakao.vectormap.shape.ShapeLayer;

import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Response;

public class CreateGuestbookActivity extends AppCompatActivity {
    private ActivityCreateGuestbookBinding binding;
    private KakaoMap kakaoMap;
    private LabelLayer labelLayer;
    private ShapeLayer shapeLayer;
    private Label selectedMarker;
    private LatLng selected;
    private Location currentLocation;
    private Polygon allowedCircle;
    private boolean cameraMoved;
    private FusedLocationProviderClient fusedClient;
    private final ActivityResultLauncher<String[]> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> loadCurrentLocation(null));
    private static final int MAX_PHOTOS = 3;
    public static final String EXTRA_PLACE_LAT = "placeLat";
    public static final String EXTRA_PLACE_LNG = "placeLng";
    public static final String EXTRA_PLACE_NAME = "placeName";
    private boolean preApplied;
    private final List<Uri> photos = new ArrayList<>();
    private Uri cameraUri;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private boolean saving;
    private String selectedName;
    private int geoSeq;
    private Bitmap pinBmp;
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos = registerForActivityResult(
            new ActivityResultContracts.PickMultipleVisualMedia(MAX_PHOTOS), uris -> {
                for (Uri u : uris) {
                    if (photos.size() >= MAX_PHOTOS) break;
                    photos.add(u);
                }
                renderPhotos();
            });

    private final ActivityResultLauncher<Uri> takePhoto = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), ok -> {
                if (ok && cameraUri != null && photos.size() < MAX_PHOTOS) {
                    photos.add(cameraUri);
                    renderPhotos();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateGuestbookBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (new TokenManager(this).read() == null) {
            Toast.makeText(this, "로그인 후에 방명록을 남길 수 있어요.", Toast.LENGTH_LONG).show();
            startActivity(new android.content.Intent(this, LoginActivity.class));
            finish();
            return;
        }

        binding.createMapView.start(new MapLifeCycleCallback() {
            @Override
            public void onMapDestroy() {
            }

            @Override
            public void onMapError(Exception error) {
                Toast.makeText(CreateGuestbookActivity.this, "지도 초기화 실패: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, new KakaoMapReadyCallback() {
            @Override
            public void onMapReady(KakaoMap map) {
                onKakaoMapReady(map);
            }
        });

        binding.btnPickPhoto.setOnClickListener(v -> {
            if (photos.size() >= MAX_PHOTOS) {
                Toast.makeText(this, "사진은 최대 " + MAX_PHOTOS + "장까지예요.", Toast.LENGTH_SHORT).show();
                return;
            }
            pickPhotos.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
        });
        binding.btnTakePhoto.setOnClickListener(v -> openCamera());
        renderPhotos();
        binding.btnSave.setOnClickListener(v -> save());
        // 공개 범위: 전체 공개 / 팔로워 공개 / 나만 보기 / 편지 쓰기(연핑크)
        binding.rgVisibility.setOnCheckedChangeListener((group, checkedId) -> setLetterMode(checkedId == R.id.rbLetter));
        View.OnClickListener pickRecipient = v -> RecipientPickerSheet.show(getSupportFragmentManager());
        binding.letterPanel.setOnClickListener(pickRecipient);
        binding.btnPickRecipient.setOnClickListener(pickRecipient);
        getSupportFragmentManager().setFragmentResultListener(RecipientPickerSheet.RESULT_KEY, this, (key, b) -> {
            letterRecipientId = b.getLong(RecipientPickerSheet.RESULT_ID);
            letterRecipientName = b.getString(RecipientPickerSheet.RESULT_NAME);
            renderLetterRecipient();
        });
        // 친구 화면의 '💌 편지' 버튼으로 들어온 경우: 받는 친구를 미리 골라 둔 채 편지 쓰기로 시작
        long letterTo = getIntent().getLongExtra(EXTRA_LETTER_TO_ID, -1L);
        if (letterTo > 0) {
            letterRecipientId = letterTo;
            letterRecipientName = getIntent().getStringExtra(EXTRA_LETTER_TO_NAME);
            binding.rbLetter.setChecked(true);
        }
        binding.btnBack.setOnClickListener(v -> { if (!pickMode) setPickMode(true); else finish(); });
        binding.btnPickPlace.setOnClickListener(v -> {
            if (selected == null) {
                Toast.makeText(this, "지도에서 장소를 먼저 골라 주세요.", Toast.LENGTH_SHORT).show();
                return;
            }
            setPickMode(false);
        });
        binding.btnRepick.setOnClickListener(v -> setPickMode(true));
        setPickMode(true);
        binding.etContent.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                binding.tvCharCount.setText(s.length() + "/120");
            }
        });
        fusedClient = LocationServices.getFusedLocationProviderClient(this);
        requestLocation();
    }

    private void onKakaoMapReady(KakaoMap map) {
        kakaoMap = map;
        labelLayer = map.getLabelManager().getLayer();
        shapeLayer = map.getShapeManager().getLayer();
        showMyLocationOnMap();

        map.setOnMapClickListener((clickedMap, coord, screenPoint, poi) -> {
            if (!pickMode) return; // 작성 중에는 장소 고정
            if (currentLocation == null) {
                Toast.makeText(this, "내 위치를 확인하는 중이에요. 잠시 후 다시 눌러주세요.", Toast.LENGTH_SHORT).show();
                requestLocation();
                return;
            }
            float meters = distanceTo(coord);
            if (meters > AppConfig.CREATE_ALLOWED_RADIUS_METERS) {
                Toast.makeText(this, "내 위치에서 " + (int) AppConfig.CREATE_ALLOWED_RADIUS_METERS
                        + "m 이내만 선택할 수 있어요. (지금 " + (int) meters + "m)", Toast.LENGTH_SHORT).show();
                return;
            }

            selected = coord;
            if (selectedMarker != null) {
                labelLayer.remove(selectedMarker);
                selectedMarker = null;
            }
            selectedMarker = labelLayer.addLabel(
                    LabelOptions.from("selected-point", coord)
                            .setStyles(LabelStyle.from(pinBitmap()).setAnchorPoint(0.5f, 1.0f)));

            binding.tvSelectedLocation.setText(String.format(Locale.KOREA, "선택 위치: %.5f, %.5f (내 위치에서 %dm)",
                    coord.getLatitude(), coord.getLongitude(), (int) meters));


            final String poiName = (poi != null && poi.getName() != null && !poi.getName().isEmpty())
                    ? poi.getName() : null;
            selectedName = poiName;
            if (poiName != null) {
                binding.tvSelectedLocation.setText("선택 위치: " + poiName + " (내 위치에서 " + (int) meters + "m)");
            }
            final int seq = ++geoSeq;
            final int distM = (int) meters;
            io.execute(() -> {
                try {
                    Response<Map<String, String>> r = ApiClient.get()
                            .reverseGeocode(coord.getLatitude(), coord.getLongitude()).execute();
                    final String disp = (r.isSuccessful() && r.body() != null) ? r.body().get("display") : null;
                    runOnUiThread(() -> {
                        if (seq != geoSeq || poiName != null || disp == null || disp.isEmpty()) return;
                        selectedName = disp;
                        binding.tvSelectedLocation.setText("선택 위치: " + disp + " (내 위치에서 " + distM + "m)");
                    });
                } catch (Exception ignored) {
                }
            });
        });
    }

    private void save() {
        String text = binding.etContent.getText().toString().trim();
        if (selected == null) { Toast.makeText(this, "지도에서 장소를 선택하세요.", Toast.LENGTH_SHORT).show(); return; }
        if (photos.isEmpty()) { Toast.makeText(this, "사진을 선택하세요.", Toast.LENGTH_SHORT).show(); return; }
        if (text.isEmpty()) { Toast.makeText(this, "짧은 글을 입력하세요.", Toast.LENGTH_SHORT).show(); return; }
        if (letterMode && letterRecipientId == null) { Toast.makeText(this, "편지를 받을 친구를 골라 주세요.", Toast.LENGTH_SHORT).show(); return; }
        submit(text);
    }

    private void openCamera() {
        if (photos.size() >= MAX_PHOTOS) {
            Toast.makeText(this, "사진은 최대 " + MAX_PHOTOS + "장까지예요.", Toast.LENGTH_SHORT).show();
            return;
        }
        File dir = new File(getCacheDir(), "images");
        if (!dir.exists()) dir.mkdirs();
        File file = new File(dir, "cam_" + System.currentTimeMillis() + ".jpg");
        cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
        try {
            takePhoto.launch(cameraUri);
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(this, "카메라 앱을 찾을 수 없어요. 갤러리에서 골라 주세요.", Toast.LENGTH_SHORT).show();
        }
    }

    private void showPhotoPreview(Uri uri) {
        float d = getResources().getDisplayMetrics().density;
        final android.app.Dialog dlg = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xF0302418);
        ImageView big = new ImageView(this);
        big.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int pad = (int) (16 * d);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        lp.setMargins(pad, pad * 3, pad, pad * 3);
        root.addView(big, lp);
        ImageView x = new ImageView(this);
        x.setImageResource(R.drawable.ic_fp_x_white);
        x.setBackgroundResource(R.drawable.bg_fp_remove);
        x.setScaleType(ImageView.ScaleType.CENTER);
        x.setContentDescription("닫기");
        FrameLayout.LayoutParams xLp = new FrameLayout.LayoutParams(
                (int) (40 * d), (int) (40 * d), Gravity.TOP | Gravity.END);
        xLp.setMargins(0, (int) (48 * d), (int) (20 * d), 0);
        root.addView(x, xLp);
        Glide.with(this).load(uri).into(big);
        root.setOnClickListener(v -> dlg.dismiss());
        dlg.setContentView(root);
        dlg.show();
    }

    private void renderPhotos() {
        binding.photoContainer.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int size = photoSizePx > 0 ? photoSizePx : (int) (78 * d);
        int frame = (int) (3 * d);
        for (Uri uri : photos) {
            FrameLayout cell = new FrameLayout(this);
            LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(size, size);
            cellLp.setMarginEnd((int) (10 * d));
            cell.setLayoutParams(cellLp);

            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setBackgroundResource(R.drawable.bg_fp_photo_frame);
            img.setPadding(frame, frame, frame, frame);
            Glide.with(this).load(uri)
                    .transform(new CenterCrop(), new RoundedCorners((int) (17 * d)))
                    .into(img);
            cell.addView(img, new FrameLayout.LayoutParams(size, size));
            img.setOnClickListener(v -> showPhotoPreview(uri));

            ImageView x = new ImageView(this);
            x.setImageResource(R.drawable.ic_fp_x_white);
            x.setBackgroundResource(R.drawable.bg_fp_remove);
            x.setScaleType(ImageView.ScaleType.CENTER);
            x.setContentDescription("사진 삭제");
            x.setOnClickListener(v -> { photos.remove(uri); renderPhotos(); });
            FrameLayout.LayoutParams xLp = new FrameLayout.LayoutParams(
                    (int) (26 * d), (int) (26 * d), Gravity.TOP | Gravity.END);
            xLp.setMargins(0, (int) (3 * d), (int) (3 * d), 0);
            cell.addView(x, xLp);

            binding.photoContainer.addView(cell);
        }
        if (photos.size() < MAX_PHOTOS) {
            ImageView add = new ImageView(this);
            add.setImageResource(R.drawable.ic_fp_plus);
            add.setBackgroundResource(R.drawable.bg_fp_add);
            add.setScaleType(ImageView.ScaleType.CENTER);
            add.setContentDescription("사진 추가");
            add.setOnClickListener(v -> binding.btnPickPhoto.performClick());
            binding.photoContainer.addView(add, new LinearLayout.LayoutParams(size, size));
        }
        binding.tvPhotoCount.setText("사진 " + photos.size() + "/" + MAX_PHOTOS);
    }

    private void submit(String text) {
        if (saving) return;
        setSaving(true);
        loadCurrentLocation(loc -> {
            if (loc == null) {
                fail("현재 위치를 확인하지 못했어요. 위치 권한과 GPS를 확인하세요.");
                return;
            }
            currentLocation = loc;
            float meters = distanceTo(selected);
            if (meters > AppConfig.CREATE_ALLOWED_RADIUS_METERS) {
                fail("내 위치에서 " + (int) AppConfig.CREATE_ALLOWED_RADIUS_METERS
                        + "m 이내만 작성할 수 있어요. (지금 " + (int) meters + "m)");
                return;
            }
            final List<Uri> toUpload = new ArrayList<>(photos);
            final double lat = selected.getLatitude();
            final double lng = selected.getLongitude();
            final double curLat = loc.getLatitude();
            final double curLng = loc.getLongitude();
            final String visibility = letterMode ? "LETTER"
                    : binding.rbPrivate.isChecked() ? "PRIVATE"
                    : (binding.rbFollowers.isChecked() ? "FOLLOWERS_ONLY" : "PUBLIC");
            final Long recipientId = letterMode ? letterRecipientId : null;
            final String recipientName = letterRecipientName;
            final String locName = selectedName == null ? null
                    : (selectedName.length() > 100 ? selectedName.substring(0, 100) : selectedName);

            io.execute(() -> {
                try {
                    List<String> paths = new ArrayList<>();
                    for (Uri uri : toUpload) paths.add(uploadOne(uri));

                    Map<String, Object> body = new HashMap<>();
                    body.put("latitude", lat);
                    body.put("longitude", lng);
                    body.put("currentLatitude", curLat);
                    body.put("currentLongitude", curLng);
                    body.put("content", text);
                    body.put("visibility", visibility);
                    if (recipientId != null) body.put("recipientId", recipientId);
                    body.put("photoPaths", paths);
                    if (locName != null) body.put("locationName", locName);

                    Response<Guestbook> res = ApiClient.get().createGuestbook(body).execute();
                    if (!res.isSuccessful()) throw new IllegalStateException(errorMessage(res));

                    runOnUiThread(() -> {
                        Toast.makeText(this, recipientId != null
                                ? "편지를 남겼어요! " + recipientName + "님이 이 자리에 오면 열어 볼 수 있어요."
                                : "방명록을 남겼어요!", Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                    });
                } catch (IllegalStateException e) {
                    runOnUiThread(() -> fail(e.getMessage()));
                } catch (Exception e) {
                    runOnUiThread(() -> fail("서버에 연결할 수 없어요. 인터넷과 서버 주소를 확인하세요."));
                }
            });
        });
    }

    private String uploadOne(Uri uri) throws IOException {
        File file;
        try {
            file = ImageCompressor.compress(this, uri);
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("사진을 처리하지 못했어요.");
        }
        try {
            RequestBody rb = RequestBody.create(MediaType.parse("image/jpeg"), file);
            MultipartBody.Part part = MultipartBody.Part.createFormData("file", "photo.jpg", rb);
            Response<Map<String, String>> res = ApiClient.get().uploadPhoto(part, null).execute();
            if (!res.isSuccessful() || res.body() == null || res.body().get("path") == null) {
                throw new IllegalStateException(errorMessage(res));
            }
            return res.body().get("path");
        } finally {
            file.delete();
        }
    }

    private String errorMessage(Response<?> res) {
        try {
            if (res.errorBody() != null) {
                String msg = new JSONObject(res.errorBody().string()).optString("message", "");
                if (!msg.isEmpty()) return msg;
            }
        } catch (Exception ignored) {
        }
        return "서버 오류가 났어요. (코드 " + res.code() + ")";
    }

    // ───────────────────────── 💌 편지 ─────────────────────────

    public static final String EXTRA_LETTER_TO_ID = "letter_to_id";
    public static final String EXTRA_LETTER_TO_NAME = "letter_to_name";

    private boolean letterMode;
    @androidx.annotation.Nullable private Long letterRecipientId;
    @androidx.annotation.Nullable private String letterRecipientName;

    private void setLetterMode(boolean on) {
        letterMode = on;
        binding.letterPanel.setVisibility(on ? View.VISIBLE : View.GONE);
        binding.btnSave.setBackgroundResource(on ? R.drawable.bg_fp_btn_pink : R.drawable.bg_fp_btn_coral);
        binding.btnSave.setText(on ? "편지 남기기" : "방명록 저장");
        binding.btnSave.setTextColor(on ? 0xFF5A2433 : 0xFF4A2A1A);
        renderLetterRecipient();
        // 편지를 처음 고르면 바로 친구 고르기 열기
        if (on && letterRecipientId == null) RecipientPickerSheet.show(getSupportFragmentManager());
    }

    private void renderLetterRecipient() {
        boolean picked = letterRecipientId != null;
        binding.tvLetterTo.setText(picked ? "💌 To. " + (letterRecipientName == null ? "친구" : letterRecipientName) : "💌 친구에게 편지로 남기기");
        binding.btnPickRecipient.setText(picked ? "바꾸기" : "친구 고르기");
    }

    private boolean pickMode = true;
    private int photoSizePx;

    /** true: 지도에서 장소 고르는 화면 / false: 방명록 작성 카드 */
    private void setPickMode(boolean pick) {
        pickMode = pick;
        binding.writeSection.setVisibility(pick ? View.GONE : View.VISIBLE);
        binding.btnPickPlace.setVisibility(pick ? View.VISIBLE : View.GONE);
        final LinearLayout.LayoutParams mlp = (LinearLayout.LayoutParams) binding.mapFrame.getLayoutParams();
        if (pick) {
            mlp.height = 0;
            mlp.weight = 1f;
            photoSizePx = 0;
            binding.mapFrame.setLayoutParams(mlp);
        } else if (mlp.weight > 0f) {
            binding.mapFrame.getViewTreeObserver().addOnGlobalLayoutListener(
                    new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
                        @Override public void onGlobalLayout() {
                            binding.mapFrame.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                            int h = binding.mapFrame.getHeight();
                            if (pickMode || h <= 0 || mlp.weight == 0f) return;
                            mlp.height = (int) (h * 0.75f);
                            mlp.weight = 0f;
                            float dd = getResources().getDisplayMetrics().density;
                            int freed = h - mlp.height;
                            int fit3 = (int) ((getResources().getDisplayMetrics().widthPixels - 52 * dd) / 3f);
                            photoSizePx = Math.max((int) (78 * dd), Math.min((int) (78 * dd) + freed, fit3));
                            renderPhotos();
                            binding.mapFrame.setLayoutParams(mlp);
                        }
                    });
        }
    }

    private void setSaving(boolean s) {
        saving = s;
        binding.btnSave.setEnabled(!s);
        if (s) Toast.makeText(this, "저장 중이에요...", Toast.LENGTH_SHORT).show();
    }

    private void fail(String message) {
        setSaving(false);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocation() {
        if (!com.example.footprint.security.Session.signedIn(this)) { com.example.footprint.security.Session.login(this); return; }
        if (!com.example.footprint.security.Session.locationConsent) { LocationConsent.request(this, this::requestLocation); return; }
        if (hasLocationPermission()) { loadCurrentLocation(null); return; }
        locationPermission.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    private void loadCurrentLocation(Consumer<Location> done) {
        if (!com.example.footprint.security.Session.signedIn(this) || !com.example.footprint.security.Session.locationConsent) { if (done != null) done.accept(null); return; }
        if (!hasLocationPermission()) { if (done != null) done.accept(null); return; }
        try {
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, new CancellationTokenSource().getToken())
                    .addOnSuccessListener(loc -> {
                        if (!com.example.footprint.security.Session.signedIn(this) || !com.example.footprint.security.Session.locationConsent) return;
                        if (loc != null) { currentLocation = loc; showMyLocationOnMap(); }
                        if (done != null) done.accept(loc);
                    })
                    .addOnFailureListener(e -> { if (done != null) done.accept(null); });
        } catch (SecurityException e) {
            if (done != null) done.accept(null);
        }
    }

    /** 상세 방명록의 '이 장소에 쓰기'로 들어오면 그 장소를 미리 선택해 둔다 */
    private void applyPreselect() {
        if (preApplied || !getIntent().hasExtra(EXTRA_PLACE_LAT)) return;
        if (kakaoMap == null || labelLayer == null || currentLocation == null) return;
        preApplied = true;
        LatLng coord = LatLng.from(getIntent().getDoubleExtra(EXTRA_PLACE_LAT, 0),
                getIntent().getDoubleExtra(EXTRA_PLACE_LNG, 0));
        float meters = distanceTo(coord);
        if (meters > AppConfig.CREATE_ALLOWED_RADIUS_METERS) {
            Toast.makeText(this, (int) AppConfig.CREATE_ALLOWED_RADIUS_METERS
                    + "m 안에서만 쓸 수 있어요. (지금 " + (int) meters + "m)", Toast.LENGTH_SHORT).show();
            return;
        }
        selected = coord;
        if (selectedMarker != null) labelLayer.remove(selectedMarker);
        selectedMarker = labelLayer.addLabel(LabelOptions.from("selected-point", coord)
                .setStyles(LabelStyle.from(pinBitmap()).setAnchorPoint(0.5f, 1.0f)));
        String name = getIntent().getStringExtra(EXTRA_PLACE_NAME);
        selectedName = (name == null || name.isEmpty()) ? null : name;
        binding.tvSelectedLocation.setText("선택 위치: "
                + (selectedName != null ? selectedName
                : String.format(Locale.KOREA, "%.5f, %.5f", coord.getLatitude(), coord.getLongitude()))
                + " (내 위치에서 " + (int) meters + "m)");
        kakaoMap.moveCamera(CameraUpdateFactory.newCenterPosition(coord, 16));
        setPickMode(false); // 상세의 '이 장소에 쓰기'는 바로 작성 카드로
    }

    private float distanceTo(LatLng p) {
        float[] r = new float[1];
        Location.distanceBetween(currentLocation.getLatitude(), currentLocation.getLongitude(), p.getLatitude(), p.getLongitude(), r);
        return r[0];
    }

    private Bitmap pinBitmap() {
        if (pinBmp != null) return pinBmp;
        float d = getResources().getDisplayMetrics().density;
        int w = (int) (32 * d), h = (int) (44 * d);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = w / 2f - 2 * d;
        float cx = w / 2f, cy = r + 2 * d;
        p.setColor(0xFFE53935);
        c.drawCircle(cx, cy, r, p);
        Path tail = new Path();
        tail.moveTo(cx - r * 0.8f, cy + r * 0.6f);
        tail.lineTo(cx, h - 2 * d);
        tail.lineTo(cx + r * 0.8f, cy + r * 0.6f);
        tail.close();
        c.drawPath(tail, p);
        p.setColor(Color.WHITE);
        c.drawCircle(cx, cy, r * 0.38f, p);
        pinBmp = bmp;
        return bmp;
    }

    private void showMyLocationOnMap() {
        if (kakaoMap == null || currentLocation == null || shapeLayer == null) return;
        LatLng me = LatLng.from(currentLocation.getLatitude(), currentLocation.getLongitude());
        if (allowedCircle != null) {
            shapeLayer.remove(allowedCircle);
        }
        allowedCircle = shapeLayer.addPolygon(
                PolygonOptions.from(DotPoints.fromCircle(me, (float) AppConfig.CREATE_ALLOWED_RADIUS_METERS), 0x222457E6)
        );
        if (!cameraMoved) {
            cameraMoved = true;
            kakaoMap.moveCamera(CameraUpdateFactory.newCenterPosition(me, 16));
        }
        applyPreselect();
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }
}
