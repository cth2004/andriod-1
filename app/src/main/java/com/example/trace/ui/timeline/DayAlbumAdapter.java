package com.example.trace.ui.timeline;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trace.R;
import com.example.trace.data.local.entity.PhotoEntity;
import com.example.trace.util.PhotoThumbLoader;

import java.util.ArrayList;
import java.util.List;

public class DayAlbumAdapter extends RecyclerView.Adapter<DayAlbumAdapter.Holder> {

    public interface OnDayClickListener {
        void onDayClick(DayAlbum album);
    }

    private static final int COVER_SIZE_PX = 540;

    private final List<DayAlbum> albums = new ArrayList<>();
    private OnDayClickListener listener;

    public void submitList(List<DayAlbum> list) {
        albums.clear();
        if (list != null) {
            albums.addAll(list);
        }
        notifyDataSetChanged();
    }

    public int getAlbumCount() {
        return albums.size();
    }

    public void setOnDayClickListener(OnDayClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_day_album, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        DayAlbum album = albums.get(position);
        PhotoEntity cover = album.coverPhoto();
        if (cover != null) {
            PhotoThumbLoader.load(holder.ivCover, cover.contentUri, COVER_SIZE_PX);
        } else {
            PhotoThumbLoader.clear(holder.ivCover);
        }
        holder.tvDate.setText(album.dateLabel);
        if (album.locationLabel != null && !album.locationLabel.isEmpty()) {
            holder.tvLocation.setVisibility(View.VISIBLE);
            holder.tvLocation.setText(album.locationLabel);
        } else {
            holder.tvLocation.setVisibility(View.GONE);
        }
        holder.tvCount.setText(holder.itemView.getContext()
                .getString(R.string.day_album_count, album.photoCount));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDayClick(album);
            }
        });
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder) {
        super.onViewRecycled(holder);
        PhotoThumbLoader.clear(holder.ivCover);
    }

    @Override
    public int getItemCount() {
        return albums.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivCover;
        final TextView tvDate;
        final TextView tvLocation;
        final TextView tvCount;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.ivCover);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvCount = itemView.findViewById(R.id.tvCount);
        }
    }
}
