package com.example.trace.ui.map;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trace.R;
import com.example.trace.data.local.entity.PhotoEntity;

import java.util.ArrayList;
import java.util.List;

public class MapPhotoPagerAdapter extends RecyclerView.Adapter<MapPhotoPagerAdapter.Holder> {

    private final List<PhotoEntity> photos = new ArrayList<>();

    public void submitList(List<PhotoEntity> list) {
        photos.clear();
        if (list != null) {
            photos.addAll(list);
        }
        notifyDataSetChanged();
    }

    public PhotoEntity getPhoto(int position) {
        return photos.get(position);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_map_photo_page, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PhotoEntity photo = photos.get(position);
        holder.ivPhoto.setImageURI(Uri.parse(photo.contentUri));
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
