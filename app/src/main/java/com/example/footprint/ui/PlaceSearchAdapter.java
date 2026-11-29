package com.example.footprint.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.footprint.data.model.PlaceSearchResult;
import com.example.footprint.databinding.ItemPlaceSearchResultBinding;

import java.util.ArrayList;
import java.util.List;

public class PlaceSearchAdapter
        extends RecyclerView.Adapter<PlaceSearchAdapter.ViewHolder> {

    public interface OnPlaceClickListener {
        void onPlaceClick(PlaceSearchResult place);
    }

    private final List<PlaceSearchResult> places =
            new ArrayList<>();

    private final OnPlaceClickListener listener;

    public PlaceSearchAdapter(OnPlaceClickListener listener) {
        this.listener = listener;
    }

    // 검색 결과 갱신
    public void setPlaces(List<PlaceSearchResult> newPlaces) {

        places.clear();
        places.addAll(newPlaces);

        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {

        ItemPlaceSearchResultBinding binding =
                ItemPlaceSearchResultBinding.inflate(
                        LayoutInflater.from(parent.getContext()),
                        parent,
                        false
                );

        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position
    ) {

        PlaceSearchResult place = places.get(position);

        holder.binding.tvSearchPlaceName.setText(
                place.placeName
        );

        holder.binding.tvSearchPlaceAddress.setText(
                place.getDisplayAddress()
        );

        holder.binding.tvSearchPlaceCategory.setText(
                place.categoryName
        );

        holder.binding.tvSearchPlaceCategory.setVisibility(
                place.categoryName == null
                        || place.categoryName.trim().isEmpty()
                        ? View.GONE
                        : View.VISIBLE
        );

        holder.binding.getRoot().setOnClickListener(
                v -> listener.onPlaceClick(place)
        );
    }

    @Override
    public int getItemCount() {
        return places.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        final ItemPlaceSearchResultBinding binding;

        ViewHolder(ItemPlaceSearchResultBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}