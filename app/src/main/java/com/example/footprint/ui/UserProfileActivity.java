package com.example.footprint.ui;

import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import com.bumptech.glide.Glide;
import com.example.footprint.databinding.ActivityProfileBinding;
import com.example.footprint.data.repository.ProfileRepository;
import com.example.footprint.viewmodel.UserViewModel;

public final class UserProfileActivity extends AppCompatActivity {
    private UserViewModel model;
    private boolean saving;
    private boolean editing;
    private ActivityProfileBinding ui;
    private final androidx.activity.OnBackPressedCallback exitEdit = new androidx.activity.OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { setEditing(false); }
    };
    private final ActivityResultLauncher<PickVisualMediaRequest> picker = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> { if (uri != null) model.upload(getApplication().getContentResolver(), uri); });
    private final ActivityResultLauncher<PickVisualMediaRequest> coverPicker = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> { if (uri != null) model.uploadCover(this, uri); });
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ActivityProfileBinding binding = ActivityProfileBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot()); ui = binding;
        getOnBackPressedDispatcher().addCallback(this, exitEdit);
        binding.back.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        // 배경 사진이 상태바 뒤까지 꽉 차게 (edge-to-edge), 상태바 아이콘은 흰색
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        new androidx.core.view.WindowInsetsControllerCompat(getWindow(), binding.getRoot()).setAppearanceLightStatusBars(false);
        float dp = getResources().getDisplayMetrics().density;
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            android.view.ViewGroup.MarginLayoutParams chip = (android.view.ViewGroup.MarginLayoutParams) binding.coverActions.getLayoutParams();
            chip.topMargin = bars.top + (int) (8 * dp);
            binding.coverActions.setLayoutParams(chip);
            android.view.ViewGroup.MarginLayoutParams back = (android.view.ViewGroup.MarginLayoutParams) binding.back.getLayoutParams();
            back.topMargin = bars.top + (int) (8 * dp);
            binding.back.setLayoutParams(back);
            return insets;
        });
        model = new ViewModelProvider(this).get(UserViewModel.class);
        long id = getIntent().getLongExtra("userId", 0);
        boolean own = id == 0;
        if (own) com.example.footprint.util.FollowNotice.showAndClear(this);
        for (String type : new String[]{"followers","following","requests","blocks"}) {
            if (!own && (type.equals("requests") || type.equals("blocks"))) continue;
            View button = type.equals("followers") ? binding.followers : type.equals("following") ? binding.following : type.equals("requests") ? binding.requests : binding.blocks;
            button.setOnClickListener(v -> {
                if (model.profile.getValue() == null) return;
                startActivity(new android.content.Intent(this,RelationListActivity.class).putExtra("type",type).putExtra("userId",model.profile.getValue().userId.longValue()).putExtra("own", own));
            });
        }
        binding.settings.setVisibility(own ? View.VISIBLE : View.GONE);
        binding.seeMap.setVisibility(own ? View.GONE : View.VISIBLE);
        for (View view : new View[]{binding.requests,binding.requestsDivider,binding.blocks,binding.mapBubblePickDivider,binding.mapBubblePick,binding.coverActions,binding.bottomNav}) view.setVisibility(own ? View.VISIBLE : View.GONE);
        renderMapBubblePick(binding.mapBubblePick);
        binding.mapBubblePick.setOnClickListener(v -> showMapBubblePickDialog(binding.mapBubblePick));
        // ✏️ 프로필 수정 → 편집 모드 (사진·배경 눌러서 변경, 이름은 제자리에서 수정) / ✅ 완료 → 저장
        binding.editProfile.setOnClickListener(v -> {
            if (!editing) { setEditing(true); return; }
            com.example.footprint.data.model.UserProfile user = model.profile.getValue();
            String name = binding.nickname.getText().toString().trim();
            if (name.isEmpty()) { com.example.footprint.util.CuteToast.show(this, "이름을 입력해 주세요"); return; }
            if (user == null || name.equals(user.nickname)) { setEditing(false); return; }
            saving = true;
            model.save(name, user.isPrivate);
        });
        binding.settings.setOnClickListener(v -> startActivity(new android.content.Intent(this, AccountSettingsActivity.class)));
        binding.follow.setVisibility(own ? View.GONE : View.VISIBLE);
        binding.block.setVisibility(own ? View.GONE : View.VISIBLE);
        binding.follow.setOnClickListener(v -> {
            com.example.footprint.data.model.UserProfile user = model.profile.getValue(); if (user == null) return;
            String action = user.blockedByMe ? "unblock" : "NONE".equals(user.outgoingFollowStatus) ? "follow" : "unfollow";
            FollowActionDialog.show(this, user.blockedByMe ? "차단을 해제할까요?"
                    : "NONE".equals(user.outgoingFollowStatus) ? "팔로우할까요?"
                    : "PENDING".equals(user.outgoingFollowStatus) ? "팔로우 요청을 취소할까요?"
                    : "언팔로우할까요?", () -> model.relationship(action, id));
        });
        binding.block.setOnClickListener(v -> {
            com.example.footprint.data.model.UserProfile user = model.profile.getValue(); if (user == null) return;
            com.example.footprint.util.FpDialog.show(new androidx.appcompat.app.AlertDialog.Builder(this).setMessage(user.blockedByMe ? "차단을 해제할까요? 이전 관계는 복구되지 않습니다." : "차단하면 팔로우와 대기 요청이 정리됩니다.")
                    .setNegativeButton("취소", null).setPositiveButton("확인", (d,w) -> model.relationship(user.blockedByMe ? "unblock" : "block", id)));
        });
        binding.title.setText((own ? "마이페이지" : "사용자 프로필") + (ProfileRepository.mock() ? " · Mock" : ""));
        binding.title.setVisibility(ProfileRepository.mock() || !own ? View.VISIBLE : View.GONE);
        binding.seeMapDivider.setVisibility(View.GONE);
        binding.copyCode.setOnClickListener(v -> {
            if (model.profile.getValue() == null || model.profile.getValue().friendCode == null) return;
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("친구 코드", model.profile.getValue().friendCode));
            android.widget.Toast.makeText(this,"친구 코드를 복사했습니다.",android.widget.Toast.LENGTH_SHORT).show();
        });
        binding.retry.setOnClickListener(v -> model.load(id));
        binding.photoOverlay.setOnClickListener(v -> {
            com.example.footprint.data.model.UserProfile user = model.profile.getValue();
            boolean hasPhoto = user != null && user.profileImageUrl != null && !user.profileImageUrl.isEmpty();
            Runnable pick = () -> picker.launch(new PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
            if (!hasPhoto) { pick.run(); return; }
            FpOptionsDialog.show(this, "프로필 사진", null,
                    new FpOptionsDialog.Option("사진 변경", null, pick),
                    new FpOptionsDialog.Option("사진 삭제", null, true, model::deleteImage));
        });
        if (own) {
            View.OnClickListener coverMenu = v -> {
                com.example.footprint.data.model.UserProfile user = model.profile.getValue();
                boolean hasCover = user != null && user.coverImageUrl != null && !user.coverImageUrl.isEmpty();
                Runnable pick = () -> coverPicker.launch(new PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
                if (!hasCover) { pick.run(); return; }
                FpOptionsDialog.show(this, "프로필 배경", null,
                        new FpOptionsDialog.Option("배경 사진 변경", null, pick),
                        new FpOptionsDialog.Option("기본 배경으로", null, true, model::deleteCover));
            };
            binding.coverOverlay.setOnClickListener(coverMenu);
        }
        model.profile.observe(this, user -> {
            binding.follow.setText(user.blockedByMe ? "차단 해제" : "PENDING".equals(user.outgoingFollowStatus) ? "요청 중 · 취소" : "ACCEPTED".equals(user.outgoingFollowStatus) ? "팔로잉 · 취소" : "팔로우");
            binding.block.setText(user.blockedByMe ? "차단 해제" : "사용자 차단");
            if (!editing) binding.nickname.setText(user.nickname);
            binding.profileName.setText(user.nickname);
            binding.copyCode.setText("친구 코드 " + (user.friendCode == null ? "—" : user.friendCode));
            binding.guestbookCount.setText(user.guestbookCount + "\n방명록");
            binding.followers.setText(user.followerCount + "\n팔로워");
            binding.following.setText(user.followingCount + "\n팔로잉");
            binding.seeMap.setText(own ? "내 방명록     ›" : "작성한 방명록     ›");
            binding.details.setVisibility(!own && user.isPrivate ? View.VISIBLE : View.GONE);
            binding.details.setText("비공개 계정");
            String image = user.profileImageUrl;
            if (image != null && image.startsWith("/")) image = okhttp3.HttpUrl.get(com.example.footprint.BuildConfig.API_BASE_URL).resolve(image).toString();
            com.example.footprint.util.ProfileImages.load(binding.photo, image);
            com.example.footprint.util.ProfileImages.loadCover(binding.cover, user.coverImageUrl);
        });
        binding.seeMap.setOnClickListener(v -> {
            com.example.footprint.data.model.UserProfile user = model.profile.getValue();
            if (user == null || user.userId == null) return;

            android.content.Intent intent = new android.content.Intent(this, ProfileMapActivity.class);
            intent.putExtra("TARGET_USER_ID", user.userId.longValue());
            intent.putExtra("TARGET_USER_NICKNAME", user.nickname);
            startActivity(intent);
        });
        binding.guestbookCount.setOnClickListener(v -> {
            com.example.footprint.data.model.UserProfile user = model.profile.getValue();
            if (user == null || user.userId == null) return;

            android.content.Intent intent = new android.content.Intent(this, UserGuestbookListActivity.class);
            intent.putExtra("TARGET_USER_ID", user.userId.longValue());
            intent.putExtra("TARGET_USER_NICKNAME", user.nickname);
            intent.putExtra("IS_OWN", own);
            startActivity(intent);
        });
        binding.badges.setOnClickListener(v -> {
            com.example.footprint.data.model.UserProfile user = model.profile.getValue();
            if (user == null || user.userId == null) return;

            android.content.Intent intent = new android.content.Intent(this, MyBadgesActivity.class);
            if (!own) {
                intent.putExtra("userId", user.userId.longValue());
                intent.putExtra("nickname", user.nickname);
            }
            startActivity(intent);
        });
        binding.navMyMap.setOnClickListener(v ->
                com.example.footprint.util.NavTabs.go(this, com.example.footprint.MainActivity.class, "me"));
        binding.navMap.setOnClickListener(v -> com.example.footprint.util.NavTabs.go(this, com.example.footprint.MainActivity.class, "nearby"));
        binding.navFriends.setOnClickListener(v -> com.example.footprint.util.NavTabs.go(this, UserSearchActivity.class));
        binding.navChallenges.setOnClickListener(v -> LocationConsent.request(this, () -> com.example.footprint.util.NavTabs.go(this, ChallengeActivity.class)));
        binding.navProfile.setSelected(true);
        binding.navProfile.setClickable(false);
        binding.navProfile.setTextColor(android.graphics.Color.parseColor("#2F7D46"));
        android.graphics.drawable.GradientDrawable selected = new android.graphics.drawable.GradientDrawable();
        selected.setColor(android.graphics.Color.parseColor("#DDF2CE")); selected.setCornerRadius(20 * getResources().getDisplayMetrics().density);
        binding.navProfile.setBackground(selected);
        model.error.observe(this, message -> {
            binding.error.setText(message);
            boolean failed = message != null && !message.isEmpty();
            binding.error.setVisibility(failed ? View.VISIBLE : View.GONE);
            binding.retry.setVisibility(failed ? View.VISIBLE : View.GONE);
        });
        model.busy.observe(this, busy -> {
            for (View view : new View[]{binding.editProfile,binding.photoOverlay,binding.coverOverlay,binding.retry,binding.follow,binding.block}) view.setEnabled(!busy);
            if (!busy && saving) {
                saving = false;
                String err = model.error.getValue();
                if (err == null || err.isEmpty()) {
                    setEditing(false);
                    model.load(getIntent().getLongExtra("userId", 0));
                    com.example.footprint.util.CuteToast.show(this, "프로필 저장 완료!");
                }
            }
        });
        if (model.profile.getValue() == null) model.load(id);
    }

    /** 편집 모드 전환: 사진·배경 위 어두운 "눌러서 변경" 표시 + 이름 입력칸 */
    private void setEditing(boolean on) {
        editing = on;
        exitEdit.setEnabled(on);
        ui.coverOverlay.setVisibility(on ? View.VISIBLE : View.GONE);
        ui.photoOverlay.setVisibility(on ? View.VISIBLE : View.GONE);
        ui.nickname.setVisibility(on ? View.VISIBLE : View.GONE);
        ui.profileName.setVisibility(on ? View.GONE : View.VISIBLE);
        ui.settings.setVisibility(on ? View.GONE : View.VISIBLE);
        ui.editProfile.setText(on ? "완료" : "프로필 수정");
        android.view.inputmethod.InputMethodManager ime = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (on) {
            com.example.footprint.data.model.UserProfile user = model.profile.getValue();
            if (user != null) ui.nickname.setText(user.nickname);
            ui.nickname.setSelection(ui.nickname.length());
        } else {
            ui.nickname.clearFocus();
            ime.hideSoftInputFromWindow(ui.nickname.getWindowToken(), 0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 이미 로드된 데이터가 없을 때만 호출 (중복 API 요청 방지)
        if (model != null && model.profile.getValue() == null) {
            model.load(getIntent().getLongExtra("userId", 0));
        }
    }


    /** 지도 말풍선에 보일 글 선택 (다른 팝업과 같은 카드 스타일) */
    private void showMapBubblePickDialog(android.widget.TextView row) {
        View v = getLayoutInflater().inflate(com.example.footprint.R.layout.dialog_map_bubble_pick, null);
        androidx.appcompat.app.AlertDialog dlg = new androidx.appcompat.app.AlertDialog.Builder(this).setView(v).create();
        if (dlg.getWindow() != null) dlg.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        int[] ids = {com.example.footprint.R.id.optRecommended, com.example.footprint.R.id.optPopular, com.example.footprint.R.id.optLatest};
        String current = com.example.footprint.util.MapPrefs.pick(this);
        for (int i = 0; i < ids.length; i++) {
            String value = com.example.footprint.util.MapPrefs.PICK_VALUES[i];
            View option = v.findViewById(ids[i]);
            option.setBackgroundResource(value.equals(current)
                    ? com.example.footprint.R.drawable.bg_fp_pick_selected
                    : com.example.footprint.R.drawable.bg_fp_pick_normal);
            option.setOnClickListener(x -> {
                com.example.footprint.util.MapPrefs.setPick(this, value);
                renderMapBubblePick(row);
                dlg.dismiss();
            });
        }
        v.findViewById(com.example.footprint.R.id.btnPickClose).setOnClickListener(x -> dlg.dismiss());
        dlg.show();
    }

    /** "지도 말풍선에 보일 글 · 추천" */
    private void renderMapBubblePick(android.widget.TextView row) {
        row.setText("지도 말풍선에 보일 글 · " + com.example.footprint.util.MapPrefs.pickLabel(this));
    }
}
