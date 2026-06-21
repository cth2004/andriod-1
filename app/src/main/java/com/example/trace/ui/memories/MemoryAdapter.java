package com.example.trace.ui.memories;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trace.R;
import com.example.trace.data.local.entity.PhotoEntity;
import com.example.trace.util.DateUtils;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class MemoryAdapter extends RecyclerView.Adapter<MemoryAdapter.Holder> {

    private final List<PhotoEntity> items = new ArrayList<>();

    public void submitList(List<PhotoEntity> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_memory_photo, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PhotoEntity photo = items.get(position);
        holder.ivPhoto.setImageURI(Uri.parse(photo.contentUri));
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(photo.takenAt);
        int year = cal.get(Calendar.YEAR);
        String place = photo.city != null && !photo.city.isEmpty() ? " · " + photo.city : "";
        holder.tvLabel.setText(holder.itemView.getContext().getString(
                R.string.memory_year_ago, year, DateUtils.formatMonthDay(photo.takenAt)) + place);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView ivPhoto;
        final TextView tvLabel;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivPhoto);
            tvLabel = itemView.findViewById(R.id.tvLabel);
        }
    }
}
