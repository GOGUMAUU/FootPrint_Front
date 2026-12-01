package com.example.footprint.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.footprint.api.ApiClient;
import com.example.footprint.data.model.Guestbook;
import com.example.footprint.databinding.ActivityUserGuestbookListBinding;
import com.example.footprint.databinding.ItemGuestbookListBinding;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UserGuestbookListActivity extends AppCompatActivity {

    private ActivityUserGuestbookListBinding binding;
    private GuestbookAdapter adapter;
    private long targetUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUserGuestbookListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        targetUserId = getIntent().getLongExtra("TARGET_USER_ID", 0L);
        String nickname = getIntent().getStringExtra("TARGET_USER_NICKNAME");
        boolean isOwn = getIntent().getBooleanExtra("IS_OWN", false);

        binding.tvTitle.setText(isOwn ? "내 방명록 목록" : (nickname != null ? nickname + "님의 방명록" : "작성한 방명록"));
        binding.btnBack.setOnClickListener(v -> finish());

        adapter = new GuestbookAdapter();
        binding.recyclerGuestbooks.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerGuestbooks.setAdapter(adapter);

        loadGuestbooks();
    }

    private void loadGuestbooks() {
        // 기존 영역 조회 API로 전 세계 범위(-90~90, -180~180)를 넘기거나,
        // 백엔드에 사용자별 목록 조회 API(예: getUserGuestbooks(targetUserId))가 있다면 그 메서드로 교체하세요.
        ApiClient.get().getGuestbooksInBounds(
                "user",
                targetUserId,
                20,
                -90.0, -180.0, 90.0, 180.0,
                "ALL",
                "ALL",
                "latest"
        ).enqueue(new Callback<List<Guestbook>>() {
            @Override
            public void onResponse(@NonNull Call<List<Guestbook>> call, @NonNull Response<List<Guestbook>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    showEmpty(true);
                    return;
                }
                List<Guestbook> list = response.body();
                adapter.setItems(list);
                showEmpty(list.isEmpty());
            }

            @Override
            public void onFailure(@NonNull Call<List<Guestbook>> call, @NonNull Throwable t) {
                Toast.makeText(UserGuestbookListActivity.this, "방명록을 불러오지 못했습니다.", Toast.LENGTH_SHORT).show();
                showEmpty(true);
            }
        });
    }

    private void showEmpty(boolean empty) {
        binding.tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.recyclerGuestbooks.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private class GuestbookAdapter extends RecyclerView.Adapter<GuestbookAdapter.Holder> {
        private final List<Guestbook> items = new ArrayList<>();

        void setItems(List<Guestbook> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        class Holder extends RecyclerView.ViewHolder {
            final ItemGuestbookListBinding itemBinding;
            Holder(ItemGuestbookListBinding b) {
                super(b.getRoot());
                this.itemBinding = b;
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            ItemGuestbookListBinding b = ItemGuestbookListBinding.inflate(
                    LayoutInflater.from(parent.getContext()), parent, false);
            return new Holder(b);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Guestbook item = items.get(position);
            // ※ Guestbook 모델의 실제 getter 이름(getContent, getCreatedAt, getLikeCount 등)에 맞춰 수정하세요.
            holder.itemBinding.tvContent.setText(item.getContent());
            holder.itemBinding.tvDate.setText(item.getCreatedAt() != null ? item.getCreatedAt() : "");
            holder.itemBinding.tvLikes.setText("♥ " + item.getLikeCount());

            holder.itemView.setOnClickListener(v ->
                    GuestbookDetailDialog.open(getSupportFragmentManager(), item.getId(), null, null));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }
}