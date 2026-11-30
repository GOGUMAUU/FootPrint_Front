package com.example.footprint.util;

import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.footprint.BuildConfig;
import com.example.footprint.R;

public final class ProfileImages {
    private ProfileImages() {}
    public static void load(ImageView view, String url) {
        String resolved = url;
        if (url != null && !url.trim().isEmpty() && !url.contains("://")) {
            okhttp3.HttpUrl address = okhttp3.HttpUrl.get(BuildConfig.API_BASE_URL).resolve(url);
            resolved = address == null ? null : address.toString();
        }
        Glide.with(view).load(resolved).placeholder(R.drawable.ic_basic_profile)
                .error(R.drawable.ic_basic_profile).circleCrop()
                .diskCacheStrategy(DiskCacheStrategy.NONE).skipMemoryCache(true).into(view);
    }
    /** 프로필 배경(커버). 없으면 하늘+언덕 기본 배경 */
    public static void loadCover(ImageView view, String url) {
        if (url == null || url.trim().isEmpty()) {
            Glide.with(view).clear(view);
            view.setImageResource(R.drawable.bg_fp_cover_default);
            return;
        }
        String resolved = url;
        if (!url.contains("://")) {
            okhttp3.HttpUrl address = okhttp3.HttpUrl.get(BuildConfig.API_BASE_URL).resolve(url);
            resolved = address == null ? null : address.toString();
        }
        Glide.with(view).load(resolved).placeholder(R.drawable.bg_fp_cover_default)
                .error(R.drawable.bg_fp_cover_default).centerCrop().into(view);
    }
}
