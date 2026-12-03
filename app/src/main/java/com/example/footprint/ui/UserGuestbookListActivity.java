package com.example.footprint.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.footprint.R;
import com.example.footprint.api.ApiClient;
import com.example.footprint.data.model.Guestbook;
import com.example.footprint.data.model.PageResponse;
import com.example.footprint.databinding.ActivityUserGuestbookListBinding;
import com.example.footprint.databinding.ItemGuestbookListBinding;
import com.example.footprint.databinding.ItemGuestbookRegionBinding;
import com.example.footprint.util.KoreaRegions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 작성한 방명록 목록
 *  1단계: 지역 카드 (전체 + 서울·경기인천·강원·충청·전라·경상·제주)
 *  2단계: 고른 지역의 방명록을 그냥 쭉 + 최신순·좋아요순·발자국순
 */
public class UserGuestbookListActivity extends AppCompatActivity {

    private static final int ALL = -1;

    private ActivityUserGuestbookListBinding binding;
    private final GuestbookAdapter adapter = new GuestbookAdapter();
    private final RegionAdapter regionAdapter = new RegionAdapter();
    private long targetUserId;
    private String baseTitle;

    private final List<Guestbook> all = new ArrayList<>();
    private int[] regionOf = new int[0];
    private Integer selectedRegion; // null = 지역 고르는 화면
    private String sort = "latest"; // latest | likes | footprints

    private final OnBackPressedCallback backToRegions = new OnBackPressedCallback(false) {
        @Override public void handleOnBackPressed() { showRegions(); }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUserGuestbookListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        getOnBackPressedDispatcher().addCallback(this, backToRegions);

        targetUserId = getIntent().getLongExtra("TARGET_USER_ID", 0L);
        String nickname = getIntent().getStringExtra("TARGET_USER_NICKNAME");
        boolean isOwn = getIntent().getBooleanExtra("IS_OWN", false);
        baseTitle = isOwn ? "내 방명록" : (nickname != null ? nickname + "님의 방명록" : "작성한 방명록");
        binding.tvTitle.setText(baseTitle);
        binding.btnBack.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        binding.recyclerRegions.setLayoutManager(new GridLayoutManager(this, 2));
        binding.recyclerRegions.setAdapter(regionAdapter);
        binding.recyclerGuestbooks.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerGuestbooks.setAdapter(adapter);

        binding.chipGroupSort.setOnCheckedStateChangeListener((group, ids) -> {
            int id = ids.isEmpty() ? R.id.chipSortLatest : ids.get(0);
            sort = id == R.id.chipSortLikes ? "likes" : id == R.id.chipSortFootprints ? "footprints" : "latest";
            renderList();
        });

        showRegions();
        loadGuestbooks();
    }

    private void loadGuestbooks() {
        ApiClient.get().getUserGuestbooks(targetUserId, null, "latest", 0, 100).enqueue(new Callback<PageResponse<Guestbook>>() {
            @Override
            public void onResponse(@NonNull Call<PageResponse<Guestbook>> call,
                                   @NonNull Response<PageResponse<Guestbook>> response) {
                all.clear();
                if (response.isSuccessful() && response.body() != null && response.body().content != null) {
                    all.addAll(response.body().content);
                }
                regionOf = new int[all.size()];
                for (int i = 0; i < all.size(); i++) {
                    Guestbook g = all.get(i);
                    regionOf[i] = KoreaRegions.of(g.getLatitude(), g.getLongitude());
                }
                if (selectedRegion == null) showRegions(); else renderList();
            }

            @Override
            public void onFailure(@NonNull Call<PageResponse<Guestbook>> call, @NonNull Throwable t) {
                Toast.makeText(UserGuestbookListActivity.this, "방명록을 불러오지 못했습니다.", Toast.LENGTH_SHORT).show();
                showRegions();
            }
        });
    }

    // ───────── 1단계: 지역 고르기 ─────────

    private int countIn(int region) {
        if (region == ALL) return all.size();
        int n = 0;
        for (int r : regionOf) if (r == region) n++;
        return n;
    }

    private void showRegions() {
        selectedRegion = null;
        backToRegions.setEnabled(false);
        binding.tvTitle.setText(baseTitle);
        binding.recyclerRegions.setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
        binding.chipGroupSort.setVisibility(View.GONE);
        binding.recyclerGuestbooks.setVisibility(View.GONE);
        binding.tvEmpty.setText("아직 작성한 방명록이 없어요.");
        binding.tvEmpty.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
        regionAdapter.notifyDataSetChanged();
    }

    private void openRegion(int region) {
        selectedRegion = region;
        backToRegions.setEnabled(true);
        binding.tvTitle.setText(region == ALL ? baseTitle + " · 전체" : KoreaRegions.NAMES[region]);
        binding.recyclerRegions.setVisibility(View.GONE);
        binding.chipGroupSort.setVisibility(View.VISIBLE);
        renderList();
        binding.recyclerGuestbooks.scrollToPosition(0);
    }

    // ───────── 2단계: 지역 안 방명록 ─────────

    private void renderList() {
        if (selectedRegion == null) return;
        List<Guestbook> rows = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            if (selectedRegion == ALL || regionOf[i] == selectedRegion) rows.add(all.get(i));
        }
        Comparator<Guestbook> latest = Comparator.comparing(
                (Guestbook g) -> g.getCreatedAt() == null ? "" : g.getCreatedAt()).reversed();
        if ("likes".equals(sort)) rows.sort(Comparator.comparingInt(Guestbook::getLikeCount).reversed().thenComparing(latest));
        else if ("footprints".equals(sort)) rows.sort(Comparator.comparingLong(Guestbook::getFootprintCount).reversed().thenComparing(latest));
        else rows.sort(latest);
        adapter.setItems(rows);
        binding.recyclerGuestbooks.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
        binding.tvEmpty.setText("이 지역에는 아직 방명록이 없어요.");
        binding.tvEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** "2026-12-02T17:04:02.968316" → "2026.12.02" */
    private static String shortDate(String iso) {
        if (iso == null || iso.length() < 10) return iso == null ? "" : iso;
        return iso.substring(0, 10).replace('-', '.');
    }

    private class RegionAdapter extends RecyclerView.Adapter<RegionAdapter.Holder> {
        class Holder extends RecyclerView.ViewHolder {
            final ItemGuestbookRegionBinding b;
            Holder(ItemGuestbookRegionBinding b) { super(b.getRoot()); this.b = b; }
        }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemGuestbookRegionBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            int region = position == 0 ? ALL : position - 1;
            int count = countIn(region);
            h.b.tvRegion.setText(region == ALL ? "전체" : KoreaRegions.NAMES[region]);
            h.b.tvRegionSub.setText(region == ALL ? "모든 지역" : KoreaRegions.SUBS[region]);
            h.b.tvRegionCount.setText(count + "개");
            // 글이 없는 지역은 흐리게, 눌러도 안 열림
            h.itemView.setAlpha(count == 0 ? 0.45f : 1f);
            h.itemView.setOnClickListener(count == 0 ? null : v -> openRegion(region));
            h.itemView.setClickable(count > 0);
        }

        @Override public int getItemCount() { return KoreaRegions.NAMES.length + 1; }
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
            Holder(ItemGuestbookListBinding b) { super(b.getRoot()); this.itemBinding = b; }
        }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(ItemGuestbookListBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Guestbook item = items.get(position);
            holder.itemBinding.tvContent.setText(item.getContent());
            String place = item.getLocationName();
            holder.itemBinding.tvDate.setText(shortDate(item.getCreatedAt())
                    + (place == null || place.trim().isEmpty() ? "" : "  ·  " + place.trim()));
            holder.itemBinding.tvLikes.setText("♥ " + item.getLikeCount() + "   👣 " + item.getFootprintCount());
            holder.itemView.setOnClickListener(v -> GuestbookDetailDialog.open(
                    getSupportFragmentManager(), item.getId(), null, null,
                    item.getLocationName(), item.getCreatedAt()));
        }

        @Override public int getItemCount() { return items.size(); }
    }
}
