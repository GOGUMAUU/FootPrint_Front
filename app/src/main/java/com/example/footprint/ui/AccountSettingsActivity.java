package com.example.footprint.ui;

import android.os.Bundle;
import androidx.appcompat.app.*;
import androidx.lifecycle.ViewModelProvider;
import com.example.footprint.databinding.ActivityAccountBinding;
import com.example.footprint.security.Session;
import com.example.footprint.viewmodel.AccountViewModel;

public final class AccountSettingsActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!Session.signedIn(this)) { Session.login(this); return; }
        ActivityAccountBinding binding = ActivityAccountBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        binding.back.setOnClickListener(v -> finish());
        AccountViewModel model = new ViewModelProvider(this).get(AccountViewModel.class);
        binding.changePassword.setOnClickListener(v -> model.password(binding.currentPassword.getText().toString(), binding.newPassword.getText().toString(), binding.confirmPassword.getText().toString()));
        binding.logout.setOnClickListener(v -> Session.logout(this));
        binding.deleteAccount.setOnClickListener(v -> com.example.footprint.util.FpDialog.show(new AlertDialog.Builder(this).setTitle("회원 탈퇴")
                .setMessage("계정 탈퇴를 요청하고 모든 세션에서 로그아웃합니다. 데이터 보존·재인증 정책은 서버 확정이 필요합니다. 계속할까요?")
                .setNegativeButton("취소", null).setPositiveButton("탈퇴", (d,w) -> model.delete())));
        model.error.observe(this, message -> {
            binding.error.setText(message);
            binding.error.setVisibility(message == null || message.isEmpty() ? android.view.View.GONE : android.view.View.VISIBLE);
        });
        model.busy.observe(this, busy -> { binding.changePassword.setEnabled(!busy); binding.deleteAccount.setEnabled(!busy); binding.logout.setEnabled(!busy); });
        // 비공개 계정: 내 프로필을 불러와 스위치에 반영, 바꾸면 바로 저장 (실패 시 되돌림)
        com.example.footprint.viewmodel.UserViewModel profile = new ViewModelProvider(this).get(com.example.footprint.viewmodel.UserViewModel.class);
        boolean[] rendering = {false};
        profile.profile.observe(this, user -> {
            if (user == null) return;
            rendering[0] = true; binding.privateAccount.setChecked(user.isPrivate); rendering[0] = false;
            // busy=false 알림이 프로필 값보다 먼저 와서 스위치가 계속 잠겨 있던 문제 → 여기서도 풀어줌
            binding.privateAccount.setEnabled(!Boolean.TRUE.equals(profile.busy.getValue()));
        });
        profile.busy.observe(this, busy -> binding.privateAccount.setEnabled(!busy && profile.profile.getValue() != null));
        profile.error.observe(this, message -> {
            if (message == null || message.isEmpty() || profile.profile.getValue() == null) return;
            rendering[0] = true; binding.privateAccount.setChecked(profile.profile.getValue().isPrivate); rendering[0] = false;
            com.example.footprint.util.CuteToast.show(this, "공개 범위를 바꾸지 못했어요");
        });
        binding.privateAccount.setOnCheckedChangeListener((button, checked) -> {
            com.example.footprint.data.model.UserProfile user = profile.profile.getValue();
            if (rendering[0] || user == null) return;
            profile.save(user.nickname, checked);
        });
        if (profile.profile.getValue() == null) profile.load(0);
        model.completed.observe(this, completed -> { if (completed) { model.completed.setValue(false); Session.clear(this); Session.login(this); } });
    }
}
