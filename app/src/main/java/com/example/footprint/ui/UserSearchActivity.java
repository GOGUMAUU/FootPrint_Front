package com.example.footprint.ui;

import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.footprint.api.ApiClient;
import com.example.footprint.databinding.ActivityUserSearchBinding;
import com.example.footprint.data.model.UserSummary;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UserSearchActivity extends AppCompatActivity {
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable debounce;
    private final java.util.Map<Long, com.example.footprint.viewmodel.UserViewModel> relations = new java.util.HashMap<>();
    private UserRows adapter;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityUserSearchBinding binding = ActivityUserSearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        com.example.footprint.viewmodel.SearchViewModel model = new androidx.lifecycle.ViewModelProvider(this).get(com.example.footprint.viewmodel.SearchViewModel.class);
        binding.recyclerUsers.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserRows(java.util.Collections.emptyList());
        binding.recyclerUsers.setAdapter(adapter);
        com.example.footprint.viewmodel.UserViewModel mine = new androidx.lifecycle.ViewModelProvider(this).get(com.example.footprint.viewmodel.UserViewModel.class);
        mine.profile.observe(this, user -> { binding.myCode.setText("내 친구 코드\n" + (user.friendCode == null ? "—" : user.friendCode)); com.example.footprint.util.ProfileImages.load(binding.myAvatar, user.profileImageUrl); });
        // 공유: 카톡 등으로 바로 보내기 (공유 시트에 '복사'도 있음). 길게 누르면 복사만
        binding.copyCode.setOnClickListener(v -> { if (mine.profile.getValue() != null && mine.profile.getValue().friendCode != null) {
            android.content.Intent send = new android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(android.content.Intent.EXTRA_TEXT, "FootPrint에서 나를 찾아줘 👣\n친구 코드: " + mine.profile.getValue().friendCode);
            startActivity(android.content.Intent.createChooser(send, "친구 코드 공유"));
        }});
        binding.copyCode.setOnLongClickListener(v -> { if (mine.profile.getValue() != null && mine.profile.getValue().friendCode != null) {
            ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("친구 코드",mine.profile.getValue().friendCode));
            Toast.makeText(this,"친구 코드를 복사했습니다.",Toast.LENGTH_SHORT).show();
        } return true; });
        // 하단 탭
        com.example.footprint.util.NavTabs.select(binding.navFriends);
        binding.navMap.setOnClickListener(v -> com.example.footprint.util.NavTabs.go(this, com.example.footprint.MainActivity.class, "nearby"));
        binding.navMyMap.setOnClickListener(v -> com.example.footprint.util.NavTabs.go(this, com.example.footprint.MainActivity.class, "me"));
        binding.navChallenges.setOnClickListener(v -> LocationConsent.request(this, () -> com.example.footprint.util.NavTabs.go(this, ChallengeActivity.class)));
        binding.navProfile.setOnClickListener(v -> com.example.footprint.util.NavTabs.go(this, UserProfileActivity.class));
        this.binding = binding;
        binding.requests.setOnClickListener(v -> startActivity(new android.content.Intent(this,RelationListActivity.class).putExtra("type","requests").putExtra("own",true)));
        mine.load(0);

        Runnable search = () -> model.search(binding.etSearch.getText().toString(), null);
        binding.btnSearch.setOnClickListener(v -> { handler.removeCallbacksAndMessages(null); search.run(); });
        binding.btnMore.setOnClickListener(v -> model.more());
        binding.etSearch.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (debounce != null) handler.removeCallbacks(debounce);
                debounce = search; handler.postDelayed(debounce, 350);
            }
            public void afterTextChanged(android.text.Editable s) {}
        });
        model.state().observe(this, state -> {
            binding.btnSearch.setEnabled(!state.loading);
            // 검색어가 없으면 빈 안내 대신 '내 친구' 목록
            if (binding.etSearch.getText().toString().trim().isEmpty()) { showHome(); return; }
            showSearch();
            adapter.users = state.users;
            for (UserSummary user : state.users) {
                if (user.userId == null || relations.containsKey(user.userId)) continue;
                com.example.footprint.viewmodel.UserViewModel relation = new androidx.lifecycle.ViewModelProvider(this)
                        .get("search-user-" + user.userId, com.example.footprint.viewmodel.UserViewModel.class);
                relations.put(user.userId, relation);
                relation.profile.observe(this, profile -> adapter.notifyDataSetChanged());
                relation.busy.observe(this, busy -> adapter.notifyDataSetChanged());
                relation.error.observe(this, error -> {
                    if (error != null && !error.isEmpty()) Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
                });
                relation.load(user.userId);
            }
            adapter.notifyDataSetChanged();
            binding.btnSearch.setEnabled(!state.loading);
            binding.btnMore.setEnabled(!state.loading && state.hasNext);
            binding.btnMore.setVisibility(state.hasNext ? android.view.View.VISIBLE : android.view.View.GONE);
            binding.tvPolicy.setText((model.isMock() ? "개발용 Mock · 산책친구 또는 FP00000001로 검색\n" : "") + state.message);
        });
    }
    @Override protected void onDestroy() { handler.removeCallbacksAndMessages(null); if (homeCall != null) homeCall.cancel(); super.onDestroy(); }

    // ───────────────────────── 내 친구 (검색어 없을 때) ─────────────────────────

    private ActivityUserSearchBinding binding;
    private final HomeRows homeAdapter = new HomeRows();
    @androidx.annotation.Nullable private Call<?> homeCall;
    private boolean homeLoaded;

    private void showHome() {
        binding.tvPolicy.setVisibility(android.view.View.GONE);
        binding.btnMore.setVisibility(android.view.View.GONE);
        if (binding.recyclerUsers.getAdapter() != homeAdapter) binding.recyclerUsers.setAdapter(homeAdapter);
        renderHome();
        if (!homeLoaded) loadHome();
    }

    private void showSearch() {
        binding.homeHeader.setVisibility(android.view.View.GONE);
        binding.homeEmpty.setVisibility(android.view.View.GONE);
        binding.tvPolicy.setVisibility(android.view.View.VISIBLE);
        if (binding.recyclerUsers.getAdapter() != adapter) binding.recyclerUsers.setAdapter(adapter);
    }

    private void renderHome() {
        boolean empty = homeLoaded && homeAdapter.users.isEmpty();
        binding.homeHeader.setVisibility(homeLoaded && !empty ? android.view.View.VISIBLE : android.view.View.GONE);
        binding.homeHeader.setText("내 친구 " + homeAdapter.users.size() + "명");
        binding.homeEmpty.setVisibility(empty ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    /** 내가 팔로우 중인 친구 (최대 100명) */
    private void loadHome() {
        if (homeCall != null) homeCall.cancel();
        Call<UserSummary> me = ApiClient.get().getMyProfile();
        homeCall = me;
        me.enqueue(new Callback<UserSummary>() {
            @Override public void onResponse(@NonNull Call<UserSummary> c, @NonNull Response<UserSummary> r) {
                if (isFinishing() || isDestroyed() || c.isCanceled()) return;
                if (!r.isSuccessful() || r.body() == null || r.body().userId == null) return;
                Call<com.example.footprint.data.model.PageResponse<UserSummary>> list = ApiClient.get().getUserFollowing(r.body().userId, 0, 100);
                homeCall = list;
                list.enqueue(new Callback<com.example.footprint.data.model.PageResponse<UserSummary>>() {
                    @Override public void onResponse(@NonNull Call<com.example.footprint.data.model.PageResponse<UserSummary>> c2,
                                                     @NonNull Response<com.example.footprint.data.model.PageResponse<UserSummary>> r2) {
                        if (isFinishing() || isDestroyed() || c2.isCanceled()) return;
                        if (!r2.isSuccessful() || r2.body() == null) return;
                        homeAdapter.users = r2.body().content == null ? new java.util.ArrayList<>() : r2.body().content;
                        homeLoaded = true;
                        homeAdapter.notifyDataSetChanged();
                        if (binding.etSearch.getText().toString().trim().isEmpty()) renderHome();
                    }
                    @Override public void onFailure(@NonNull Call<com.example.footprint.data.model.PageResponse<UserSummary>> c2, @NonNull Throwable t) {}
                });
            }
            @Override public void onFailure(@NonNull Call<UserSummary> c, @NonNull Throwable t) {}
        });
    }

    /** 내 친구 카드: 누르면 프로필, 오른쪽 '💌 편지'는 받는 사람을 골라 둔 채 편지 쓰기로 */
    private final class HomeRows extends androidx.recyclerview.widget.RecyclerView.Adapter<HomeRows.Holder> {
        private List<UserSummary> users = new java.util.ArrayList<>();
        final class Holder extends androidx.recyclerview.widget.RecyclerView.ViewHolder { Holder(FriendCard v) { super(v); } }
        @Override public Holder onCreateViewHolder(android.view.ViewGroup parent, int type) { return new Holder(new FriendCard(parent.getContext())); }
        @Override public void onBindViewHolder(Holder holder, int position) {
            UserSummary user = users.get(position);
            FriendCard card = (FriendCard) holder.itemView;
            card.name.setText(user.nickname);
            card.subtitle.setText(user.friendCode == null ? "" : "#" + user.friendCode);
            card.actions.removeAllViews();
            com.example.footprint.util.ProfileImages.load(card.avatar, user.profileImageUrl);
            android.widget.Button letter = card.action("💌 편지", true);
            letter.setBackgroundResource(com.example.footprint.R.drawable.bg_fp_btn_pink);
            letter.setTextColor(android.graphics.Color.parseColor("#5A2433"));
            letter.setOnClickListener(v -> {
                if (user.userId == null) return;
                startActivity(new android.content.Intent(UserSearchActivity.this, CreateGuestbookActivity.class)
                        .putExtra(CreateGuestbookActivity.EXTRA_LETTER_TO_ID, user.userId.longValue())
                        .putExtra(CreateGuestbookActivity.EXTRA_LETTER_TO_NAME, user.nickname));
            });
            holder.itemView.setOnClickListener(v -> {
                if (user.userId != null) startActivity(new android.content.Intent(UserSearchActivity.this, UserProfileActivity.class).putExtra("userId", user.userId.longValue()));
            });
        }
        @Override public int getItemCount() { return users.size(); }
    }
    @Override protected void onResume() {
        super.onResume();
        // 팔로우/언팔로우 후 돌아오면 내 친구 목록 새로고침
        homeLoaded = false;
        if (binding != null && binding.etSearch.getText().toString().trim().isEmpty()) showHome();
        new androidx.lifecycle.ViewModelProvider(this).get(com.example.footprint.viewmodel.UserViewModel.class).load(0);
        for (java.util.Map.Entry<Long, com.example.footprint.viewmodel.UserViewModel> entry : relations.entrySet()) entry.getValue().load(entry.getKey());
    }
    private final class UserRows extends androidx.recyclerview.widget.RecyclerView.Adapter<UserRows.Holder> {
        private List<UserSummary> users;
        UserRows(List<UserSummary> users) { this.users = users; }
        final class Holder extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            Holder(FriendCard view) { super(view); }
        }
        @Override public Holder onCreateViewHolder(android.view.ViewGroup parent, int type) {
            return new Holder(new FriendCard(parent.getContext()));
        }
        @Override public void onBindViewHolder(Holder holder, int position) {
            UserSummary user = users.get(position);
            FriendCard card = (FriendCard)holder.itemView; card.name.setText(user.nickname); card.subtitle.setText(user.friendCode); card.actions.removeAllViews();

            com.example.footprint.viewmodel.UserViewModel relation = relations.get(user.userId);
            com.example.footprint.data.model.UserProfile profile = relation == null ? null : relation.profile.getValue();
            com.example.footprint.util.ProfileImages.load(card.avatar, profile == null ? user.profileImageUrl : profile.profileImageUrl);
            String status = profile == null ? null : profile.outgoingFollowStatus;
            boolean following = "ACCEPTED".equals(status);
            boolean requested = "PENDING".equals(status);
            if (profile == null || !profile.isSelf) {
                android.widget.Button action = card.action(profile == null ? (relation != null && Boolean.TRUE.equals(relation.busy.getValue()) ? "확인 중" : "재시도") : profile.blockedByMe ? "차단 해제" : requested ? "요청됨" : following ? "팔로잉" : "팔로우", !following && !requested);
                action.setBackgroundResource(profile != null && profile.blockedByMe
                        ? com.example.footprint.R.drawable.bg_fp_btn_red
                        : com.example.footprint.R.drawable.bg_fp_btn_green);
                action.setTextColor(android.graphics.Color.WHITE);
                action.setEnabled(relation != null && !Boolean.TRUE.equals(relation.busy.getValue()));
                action.setContentDescription(requested ? "팔로우 요청 취소" : following ? "언팔로우" : action.getText());
                action.setOnClickListener(v -> {
                    if (profile == null) { relation.load(user.userId); return; }
                    String operation = profile.blockedByMe ? "unblock" : following || requested ? "unfollow" : "follow";
                    if ("follow".equals(operation)) { relation.relationship(operation, user.userId); return; }
                    String label = profile.blockedByMe ? "차단 해제" : requested ? "요청 취소" : "언팔로우";
                    com.example.footprint.util.FpDialog.show(new androidx.appcompat.app.AlertDialog.Builder(UserSearchActivity.this)
                            .setMessage(label + "할까요?").setNegativeButton("취소", null)
                            .setPositiveButton(label, (dialog, which) -> relation.relationship(operation, user.userId)));
                });
            }
            holder.itemView.setOnClickListener(v -> {
                if (user.userId != null) v.getContext().startActivity(new android.content.Intent(v.getContext(), UserProfileActivity.class).putExtra("userId", user.userId.longValue()));
            });
        }
        @Override public int getItemCount() { return users.size(); }
    }
}
