package com.example.trace.ui.timeline;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trace.R;
import com.example.trace.data.local.entity.PhotoEntity;
import com.example.trace.data.repository.PhotoRepository;
import com.example.trace.databinding.FragmentTimelineBinding;
import com.example.trace.util.DateUtils;
import com.example.trace.util.TraceDialogs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TimelineFragment extends Fragment {

    private FragmentTimelineBinding binding;
    private PhotoRepository repository;
    private DayAlbumAdapter adapter;
    private int cachedPhotoCount = -1;

    public TimelineFragment() {
        super(R.layout.fragment_timeline);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentTimelineBinding.bind(view);
        repository = PhotoRepository.getInstance(requireContext());
        adapter = new DayAlbumAdapter();
        adapter.setOnDayClickListener(this::showDayPhotos);
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setHasFixedSize(true);
        binding.recyclerView.setItemViewCacheSize(12);
        RecyclerView.ItemAnimator animator = binding.recyclerView.getItemAnimator();
        if (animator instanceof androidx.recyclerview.widget.SimpleItemAnimator) {
            ((androidx.recyclerview.widget.SimpleItemAnimator) animator)
                    .setSupportsChangeAnimations(false);
        }
        binding.recyclerView.setAdapter(adapter);
        loadData(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData(false);
    }

    private void loadData(boolean force) {
        repository.getPhotoCount(count -> {
            if (!isAdded()) {
                return;
            }
            if (!force && count == cachedPhotoCount && adapter.getAlbumCount() > 0) {
                return;
            }
            cachedPhotoCount = count;
            repository.getAllPhotos(photos -> {
                if (!isAdded()) {
                    return;
                }
                requireActivity().runOnUiThread(() -> {
                    List<DayAlbum> albums = buildDayAlbums(photos);
                    adapter.submitList(albums);
                    binding.tvEmpty.setVisibility(albums.isEmpty() ? View.VISIBLE : View.GONE);
                });
            });
        });
    }

    private List<DayAlbum> buildDayAlbums(List<PhotoEntity> photos) {
        Map<String, List<PhotoEntity>> dayMap = new LinkedHashMap<>();
        for (PhotoEntity photo : photos) {
            String key = DateUtils.formatDayKey(photo.takenAt);
            List<PhotoEntity> list = dayMap.get(key);
            if (list == null) {
                list = new ArrayList<>();
                dayMap.put(key, list);
            }
            list.add(photo);
        }

        List<DayAlbum> result = new ArrayList<>();
        for (Map.Entry<String, List<PhotoEntity>> entry : dayMap.entrySet()) {
            List<PhotoEntity> dayPhotos = new ArrayList<>(entry.getValue());
            Collections.sort(dayPhotos, new Comparator<PhotoEntity>() {
                @Override
                public int compare(PhotoEntity a, PhotoEntity b) {
                    return Long.compare(b.takenAt, a.takenAt);
                }
            });
            PhotoEntity first = dayPhotos.get(0);
            result.add(new DayAlbum(
                    entry.getKey(),
                    DateUtils.formatDayHeader(first.takenAt),
                    resolveDayLocation(dayPhotos),
                    dayPhotos));
        }
        return result;
    }

    private String resolveDayLocation(List<PhotoEntity> photos) {
        Map<String, Integer> cityCount = new HashMap<>();
        for (PhotoEntity photo : photos) {
            if (photo.city != null && !photo.city.isEmpty() && !photo.city.contains("°")) {
                Integer count = cityCount.get(photo.city);
                cityCount.put(photo.city, count == null ? 1 : count + 1);
            }
        }
        String best = null;
        int max = 0;
        for (Map.Entry<String, Integer> e : cityCount.entrySet()) {
            if (e.getValue() > max) {
                max = e.getValue();
                best = e.getKey();
            }
        }
        return best != null ? best : "";
    }

    private void showDayPhotos(DayAlbum album) {
        TraceDialogs.showSheet(requireContext(), R.layout.dialog_day_photos, (dialog, content) -> {
            TextView tvTitle = content.findViewById(R.id.tvDialogTitle);
            TextView tvSubtitle = content.findViewById(R.id.tvDialogSubtitle);
            RecyclerView recycler = content.findViewById(R.id.recyclerPhotos);
            tvTitle.setText(album.dateLabel);
            String subtitle = getString(R.string.day_album_count, album.photoCount);
            if (album.locationLabel != null && !album.locationLabel.isEmpty()) {
                subtitle = album.locationLabel + " · " + subtitle;
            }
            tvSubtitle.setText(subtitle);
            tvSubtitle.setVisibility(View.VISIBLE);
            DayPhotoGridAdapter gridAdapter = new DayPhotoGridAdapter();
            gridAdapter.submitList(album.photos);
            recycler.setLayoutManager(new GridLayoutManager(requireContext(), 3));
            recycler.setAdapter(gridAdapter);
            content.findViewById(R.id.btnClose).setOnClickListener(v -> dialog.dismiss());
        });
    }
}
