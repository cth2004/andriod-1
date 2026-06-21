package com.example.trace.ui.statistics;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trace.R;
import com.example.trace.data.repository.PhotoRepository;

import java.util.ArrayList;
import java.util.List;

public class CityRankAdapter extends RecyclerView.Adapter<CityRankAdapter.Holder> {

    private final List<PhotoRepository.CityCount> cities = new ArrayList<>();
    private int maxCount = 1;

    public void submitList(List<PhotoRepository.CityCount> list) {
        cities.clear();
        maxCount = 1;
        if (list != null && !list.isEmpty()) {
            cities.addAll(list);
            for (PhotoRepository.CityCount city : list) {
                if (city.count > maxCount) {
                    maxCount = city.count;
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_city_rank, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PhotoRepository.CityCount city = cities.get(position);
        holder.tvRank.setText(String.valueOf(position + 1));
        holder.tvCity.setText(city.city);
        holder.tvCount.setText(holder.itemView.getContext()
                .getString(R.string.stats_city_count, city.count));

        ViewGroup parent = (ViewGroup) holder.viewBarFill.getParent();
        parent.post(() -> {
            int trackWidth = parent.getWidth();
            if (trackWidth <= 0) {
                return;
            }
            float ratio = city.count / (float) maxCount;
            int fillWidth = Math.max((int) (trackWidth * ratio), (int) (12 * parent.getResources()
                    .getDisplayMetrics().density));
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) holder.viewBarFill.getLayoutParams();
            lp.width = fillWidth;
            holder.viewBarFill.setLayoutParams(lp);
        });
    }

    @Override
    public int getItemCount() {
        return cities.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView tvRank;
        final TextView tvCity;
        final TextView tvCount;
        final View viewBarFill;

        Holder(@NonNull View itemView) {
            super(itemView);
            tvRank = itemView.findViewById(R.id.tvRank);
            tvCity = itemView.findViewById(R.id.tvCity);
            tvCount = itemView.findViewById(R.id.tvCount);
            viewBarFill = itemView.findViewById(R.id.viewBarFill);
        }
    }
}
