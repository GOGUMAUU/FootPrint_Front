package com.example.footprint.ui;

import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.*;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.*;
import com.example.footprint.databinding.ActivityRelationsBinding;
import com.example.footprint.viewmodel.RelationListViewModel;
import com.example.footprint.security.Session;
import java.util.*;

public final class RelationListActivity extends AppCompatActivity {
    private RelationListViewModel listModel;
    private RelationListViewModel sentModel;
    private String listType;
    private long ownerId;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!Session.signedIn(this)) { Session.login(this); return; }
        ActivityRelationsBinding binding = ActivityRelationsBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        String type = getIntent().getStringExtra("type"); long id = getIntent().getLongExtra("userId",0);
        if (!java.util.Arrays.asList("followers","following","requests","blocks").contains(type)) { finish(); return; }
        boolean own = getIntent().getBooleanExtra("own", false);
        RelationListViewModel model = new ViewModelProvider(this).get(RelationListViewModel.class);
        listModel = model; listType = type; ownerId = id;
        binding.title.setText(type.equals("requests") ? "팔로우 요청" : type.equals("blocks") ? "차단 목록" : type.equals("followers") ? "팔로워" : "팔로잉");
        binding.back.setOnClickListener(v -> finish());
        binding.receivedHeading.setVisibility(type.equals("requests") ? View.VISIBLE : View.GONE);
        // 보낸 요청 목록은 아직 서버 API가 없어 항상 실패 문구만 보였음 → 섹션 자체를 숨김
        binding.sentSection.setVisibility(View.GONE);
        binding.list.setLayoutManager(new LinearLayoutManager(this));
        binding.retry.setOnClickListener(v -> model.load(type,id,false));
        binding.scroll.setOnScrollChangeListener((androidx.core.widget.NestedScrollView.OnScrollChangeListener) (scroll,x,y,oldX,oldY) -> {
            if (y > oldY && !scroll.canScrollVertically(1) && Boolean.TRUE.equals(model.more.getValue())
                    && !Boolean.TRUE.equals(model.busy.getValue()) && model.error.getValue().isEmpty()) model.load(type,id,true);
        });
        if (false && type.equals("requests")) { // 보낸 요청 API 생기면 다시 켜기
            sentModel = new ViewModelProvider(this).get("sent-requests", RelationListViewModel.class);
            binding.sentList.setLayoutManager(new LinearLayoutManager(this));
            sentModel.rows.observe(this, rows -> {
                binding.sentList.setAdapter(new RecyclerView.Adapter<Holder>() {
                    public Holder onCreateViewHolder(ViewGroup parent, int viewType) { return new Holder(new FriendCard(parent.getContext())); }
                    public void onBindViewHolder(Holder holder, int position) {
                        FriendCard card = (FriendCard) holder.itemView;
                        RelationListViewModel.Row row = rows.get(position);
                        com.example.footprint.util.ProfileImages.load(card.avatar, row.profileImageUrl);
                        card.name.setText(row.nickname); card.subtitle.setText("답을 기다리는 중이에요"); card.actions.removeAllViews();
                        TextView status = new TextView(RelationListActivity.this);
                        status.setText("대기 중"); status.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(RelationListActivity.this, com.example.footprint.R.font.jua)); status.setTextColor(android.graphics.Color.parseColor("#9A6B32"));
                        status.setTextSize(13); status.setPadding(card.dp(12),card.dp(8),card.dp(12),card.dp(8));
                        android.graphics.drawable.GradientDrawable background = new android.graphics.drawable.GradientDrawable();
                        background.setColor(android.graphics.Color.parseColor("#FFE8C4")); background.setCornerRadius(card.dp(20));
                        status.setBackground(background); card.actions.addView(status);
                        card.setOnClickListener(v -> startActivity(new android.content.Intent(RelationListActivity.this,UserProfileActivity.class).putExtra("userId",row.userId)));
                    }
                    public int getItemCount() { return rows.size(); }
                });
                binding.sentMessage.setText(rows.isEmpty() ? "보낸 요청이 없습니다." : "");
                binding.sentMessage.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            });
            sentModel.error.observe(this, message -> {
                if (!message.isEmpty()) { binding.sentMessage.setText(message); binding.sentMessage.setVisibility(View.VISIBLE); }
            });
            sentModel.busy.observe(this, busy -> {
                if (busy) { binding.sentMessage.setText("불러오는 중…"); binding.sentMessage.setVisibility(View.VISIBLE); }
            });
        }
        model.rows.observe(this, rows -> {
            binding.list.setAdapter(new RecyclerView.Adapter<Holder>() {
                public Holder onCreateViewHolder(ViewGroup parent,int viewType) { return new Holder(new FriendCard(parent.getContext())); }
                public void onBindViewHolder(Holder holder,int position) {
                    FriendCard box = (FriendCard)holder.itemView; box.actions.removeAllViews(); RelationListViewModel.Row row = rows.get(position);
                    box.name.setText(row.nickname); box.subtitle.setText(type.equals("requests") ? "나를 팔로우하고 싶어 해요" : "프로필 보기"); View profile = box;
                    com.example.footprint.util.ProfileImages.load(box.avatar, row.profileImageUrl);
                    profile.setOnClickListener(v -> startActivity(new android.content.Intent(RelationListActivity.this, UserProfileActivity.class).putExtra("userId",row.userId)));
                    if (own && !type.equals("followers")) {
                        Button action = box.action(type.equals("requests") ? "수락" : type.equals("blocks") ? "차단 해제" : "언팔로우", true);
                        if (type.equals("blocks")) action.setBackgroundResource(com.example.footprint.R.drawable.bg_fp_btn_red);
                        action.setOnClickListener(v -> FollowActionDialog.show(RelationListActivity.this,
                                type.equals("requests") ? "팔로우를 수락할까요?" : type.equals("blocks") ? "차단을 해제할까요?" : "언팔로우할까요?",
                                () -> model.act(row,true)));
                        if (type.equals("requests")) { Button reject = box.action("거절", false); reject.setOnClickListener(v -> model.act(row,false)); }
                    }
                }
                public int getItemCount() { return rows.size(); }
            });
            // 비었으면 딱딱한 문구 대신 마스코트 안내 카드
            binding.error.setVisibility(View.GONE);
            binding.retry.setVisibility(View.GONE);
            if (rows.isEmpty()) {
                String[] msg = emptyMessage(type);
                binding.emptyState.emptyTitle.setText(msg[0]);
                binding.emptyState.emptySub.setText(msg[1]);
            }
            binding.emptyState.getRoot().setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            if (type.equals("requests")) binding.receivedHeading.setText(rows.isEmpty() ? "받은 요청" : "받은 요청 " + rows.size());
        });
        model.error.observe(this, message -> {
            binding.retry.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
            if (!message.isEmpty()) { binding.emptyState.getRoot().setVisibility(View.GONE); binding.error.setText(message); binding.error.setVisibility(View.VISIBLE); }
        });
        model.busy.observe(this, busy -> {
            binding.retry.setEnabled(!busy);
            if (busy && model.rows.getValue().isEmpty()) { binding.error.setText("불러오는 중…"); binding.error.setVisibility(View.VISIBLE); }
        });
    }
    @Override protected void onResume() {
        super.onResume();
        if (listModel != null && Session.signedIn(this)) {
            listModel.load(listType,ownerId,false);
            if (sentModel != null) sentModel.load("sent",0,false);
        }
    }
    private static final class Holder extends RecyclerView.ViewHolder { Holder(View view) { super(view); } }

    /** 목록이 비었을 때 안내 문구 [제목, 설명] */
    private static String[] emptyMessage(String type) {
        switch (type) {
            case "requests": return new String[]{"아직 받은 팔로우 요청이 없어요", "친구 코드를 공유하면 친구가 나를 찾을 수 있어요"};
            case "blocks": return new String[]{"차단한 사용자가 없어요", "불편한 사용자는 프로필에서 차단할 수 있어요"};
            case "followers": return new String[]{"아직 팔로워가 없어요", "방명록을 남기면 친구들이 찾아올 거예요 👣"};
            default: return new String[]{"아직 팔로우한 친구가 없어요", "친구 찾기에서 닉네임이나 친구 코드로 찾아보세요"};
        }
    }
}
