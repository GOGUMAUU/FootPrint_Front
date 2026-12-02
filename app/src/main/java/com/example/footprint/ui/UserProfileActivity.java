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
    private boolean renderingProfile;
    private boolean saving;
    private final ActivityResultLauncher<PickVisualMediaRequest> picker = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> { if (uri != null) model.upload(getApplication().getContentResolver(), uri); });
    private final ActivityResultLauncher<PickVisualMediaRequest> coverPicker = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> { if (uri != null) model.uploadCover(this, uri); });
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ActivityProfileBinding binding = ActivityProfileBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        // 배경 사진이 상태바 뒤까지 꽉 차게 (edge-to-edge), 상태바 아이콘은 흰색
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        new androidx.core.view.WindowInsetsControllerCompat(getWindow(), binding.getRoot()).setAppearanceLightStatusBars(false);
        float dp = getResources().getDisplayMetrics().density;
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, bars.bottom);
            android.view.ViewGroup.MarginLayoutParams chip = (android.view.ViewGroup.MarginLayoutParams) binding.coverEdit.getLayoutParams();
            chip.topMargin = bars.top + (int) (8 * dp);
            binding.coverEdit.setLayoutParams(chip);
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
        for (View view : new View[]{binding.seeMapDivider,binding.requests,binding.requestsDivider,binding.blocks,binding.mapBubblePickDivider,binding.mapBubblePick,binding.editActions,binding.logout,binding.bottomNav}) view.setVisibility(own ? View.VISIBLE : View.GONE);
        renderMapBubblePick(binding.mapBubblePick);
        binding.mapBubblePick.setOnClickListener(v -> showMapBubblePickDialog(binding.mapBubblePick));
        binding.editProfile.setOnClickListener(v -> binding.editSection.setVisibility(binding.editSection.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));
        binding.logout.setOnClickListener(v -> com.example.footprint.security.Session.logout(this));
        binding.privateAccount.setOnCheckedChangeListener((button, checked) -> {
            if (renderingProfile || !own || model.profile.getValue() == null) return;
            model.save(model.profile.getValue().nickname, checked);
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
            new androidx.appcompat.app.AlertDialog.Builder(this).setMessage(user.blockedByMe ? "차단을 해제할까요? 이전 관계는 복구되지 않습니다." : "차단하면 팔로우와 대기 요청이 정리됩니다.")
                    .setNegativeButton("취소", null).setPositiveButton("확인", (d,w) -> model.relationship(user.blockedByMe ? "unblock" : "block", id)).show();
        });
        binding.title.setText((own ? "마이페이지" : "사용자 프로필") + (ProfileRepository.mock() ? " · Mock" : ""));
        binding.title.setVisibility(ProfileRepository.mock() || !own ? View.VISIBLE : View.GONE);
        for (View view : new View[]{binding.nickname, binding.privateAccount, binding.chooseImage, binding.deleteImage, binding.save}) view.setVisibility(own ? View.VISIBLE : View.GONE);
        binding.copyCode.setOnClickListener(v -> {
            if (model.profile.getValue() == null || model.profile.getValue().friendCode == null) return;
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("친구 코드", model.profile.getValue().friendCode));
            android.widget.Toast.makeText(this,"친구 코드를 복사했습니다.",android.widget.Toast.LENGTH_SHORT).show();
        });
        binding.save.setOnClickListener(v -> {
            saving = true;
            model.save(binding.nickname.getText().toString(), binding.privateAccount.isChecked());
        });
        binding.retry.setOnClickListener(v -> model.load(id));
        binding.chooseImage.setOnClickListener(v -> picker.launch(new PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        binding.deleteImage.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(this).setMessage("프로필 사진을 삭제할까요?")
                .setNegativeButton("취소", null).setPositiveButton("삭제", (d,w) -> model.deleteImage()).show());
        binding.coverEdit.setVisibility(own ? View.VISIBLE : View.GONE);
        if (own) {
            View.OnClickListener coverMenu = v -> {
                com.example.footprint.data.model.UserProfile user = model.profile.getValue();
                boolean hasCover = user != null && user.coverImageUrl != null && !user.coverImageUrl.isEmpty();
                Runnable pick = () -> coverPicker.launch(new PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
                if (!hasCover) { pick.run(); return; }
                new androidx.appcompat.app.AlertDialog.Builder(this).setTitle("프로필 배경")
                        .setItems(new String[]{"배경 사진 변경", "기본 배경으로"}, (d, which) -> {
                            if (which == 0) pick.run(); else model.deleteCover();
                        }).show();
            };
            binding.coverEdit.setOnClickListener(coverMenu);
            binding.cover.setOnClickListener(coverMenu);
        }
        model.profile.observe(this, user -> {
            binding.follow.setText(user.blockedByMe ? "차단 해제" : "PENDING".equals(user.outgoingFollowStatus) ? "요청 중 · 취소" : "ACCEPTED".equals(user.outgoingFollowStatus) ? "팔로잉 · 취소" : "팔로우");
            binding.block.setText(user.blockedByMe ? "차단 해제" : "사용자 차단");
            renderingProfile = true;
            binding.nickname.setText(user.nickname); binding.privateAccount.setChecked(user.isPrivate);
            renderingProfile = false;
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
            if (failed && model.profile.getValue() != null) {
                renderingProfile = true; binding.privateAccount.setChecked(model.profile.getValue().isPrivate); renderingProfile = false;
            }
        });
        model.busy.observe(this, busy -> {
            for (View view : new View[]{binding.save,binding.chooseImage,binding.deleteImage,binding.coverEdit,binding.retry,binding.follow,binding.block,binding.privateAccount,binding.logout}) view.setEnabled(!busy);
            if (!busy && saving) {
                saving = false;
                String err = model.error.getValue();
                if (err == null || err.isEmpty()) {
                    binding.editSection.setVisibility(View.GONE);
                    model.load(getIntent().getLongExtra("userId", 0));
                    com.example.footprint.util.CuteToast.show(this, "프로필 저장 완료!");
                }
            }
        });
        if (model.profile.getValue() == null) model.load(id);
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
