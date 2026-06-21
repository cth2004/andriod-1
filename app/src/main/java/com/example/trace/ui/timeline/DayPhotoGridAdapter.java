package com.example.trace.ui.timeline;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trace.R;
import com.example.trace.data.local.entity.PhotoEntity;
import com.example.trace.util.PhotoThumbLoader;

import java.util.ArrayList;
import java.util.List;

public class DayPhotoGridAdapter extends RecyclerView.Adapter<DayPhotoGridAdapter.Holder> {

    private static final int GRID_SIZE_PX = 320;

    private final List<PhotoEntity> photos = new ArrayList<>();

    public void submitList(List<PhotoEntity> list) {
        photos.clear();
        if (list != null) {
            photos.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_day_photo_grid, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PhotoThumbLoader.load(holder.ivPhoto, photos.get(position).contentUri, GRID_SIZE_PX);
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder) {
        super.onViewRecycled(holder);
        PhotoThumbLoader.clear(holder.ivPhoto);
    }

    @Override
    public int getItemCount() {
        return photos.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivPhoto;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivPhoto);
        }
    }
}
