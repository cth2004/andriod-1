package com.example.trace.ui.map;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.amap.api.maps.AMap;
import com.amap.api.maps.CameraUpdateFactory;
import com.amap.api.maps.MapView;
import com.amap.api.maps.model.LatLng;
import com.amap.api.maps.model.Marker;
import com.amap.api.maps.model.MarkerOptions;
import com.example.trace.R;
import com.example.trace.data.local.entity.PhotoEntity;
import com.example.trace.data.repository.PhotoRepository;
import com.example.trace.databinding.FragmentPhotoMapBinding;
import com.example.trace.util.DateUtils;
import com.example.trace.util.MapMarkerHelper;
import com.example.trace.util.PhotoClusterHelper;
import com.example.trace.util.TokenManager;
import com.google.android.material.button.MaterialButton;

import java.util.List;

@SuppressWarnings("unchecked")
public class PhotoMapFragment extends Fragment {

    private static final int MAX_DOTS = 7;

    private FragmentPhotoMapBinding binding;
    private MapView mapView;
    private AMap aMap;
    private PhotoRepository repository;
    private MaterialButton selectedFilterBtn;

    public PhotoMapFragment() {
        super(R.layout.fragment_photo_map);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentPhotoMapBinding.bind(view);
        repository = PhotoRepository.getInstance(requireContext());

        String nick = TokenManager.getNickname();
        binding.tvUserLabel.setText(nick.isEmpty() ? getString(R.string.photo_map_title) : nick);

        mapView = binding.mapView;
        mapView.onCreate(savedInstanceState);
        initMap();
        setupFilters();
        loadPhotos("all");
    }

    private void initMap() {
        if (mapView == null) {
            return;
        }
        aMap = mapView.getMap();
        if (aMap == null) {
            Toast.makeText(requireContext(), R.string.amap_key_hint, Toast.LENGTH_LONG).show();
            return;
        }
        aMap.getUiSettings().setZoomControlsEnabled(false);
        aMap.setOnMarkerClickListener(marker -> {
            Object obj = marker.getObject();
            if (obj instanceof PhotoClusterHelper.Cluster) {
                showClusterPhotos((PhotoClusterHelper.Cluster) obj);
            }
            return true;
        });
        aMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(31.2304, 121.4737), 4f));
    }

    private void showClusterPhotos(PhotoClusterHelper.Cluster cluster) {
        if (cluster.photos.isEmpty() || !isAdded()) {
            return;
        }
        List<PhotoEntity> photos = PhotoClusterHelper.photosNewestFirst(cluster);

        View content = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_map_photo_preview, null, false);
        TextView tvCity = content.findViewById(R.id.tvPreviewCity);
        TextView tvPhotoCount = content.findViewById(R.id.tvPhotoCount);
        TextView tvPreviewTime = content.findViewById(R.id.tvPreviewTime);
        TextView tvPageIndex = content.findViewById(R.id.tvPageIndex);
        TextView tvSwipeHint = content.findViewById(R.id.tvSwipeHint);
        LinearLayout layoutDots = content.findViewById(R.id.layoutDots);
        ViewPager2 viewPager = content.findViewById(R.id.vpPhotos);

        tvCity.setText(cluster.label);
        tvPhotoCount.setText(getString(R.string.map_photo_count_badge, photos.size()));

        MapPhotoPagerAdapter adapter = new MapPhotoPagerAdapter();
        adapter.submitList(photos);
        viewPager.setAdapter(adapter);

        if (photos.size() <= 1) {
            tvSwipeHint.setVisibility(View.GONE);
            layoutDots.setVisibility(View.GONE);
            tvPageIndex.setVisibility(View.GONE);
        } else {
            buildDots(layoutDots, photos.size(), 0);
        }

        Runnable updateMeta = () -> {
            int index = viewPager.getCurrentItem();
            PhotoEntity photo = adapter.getPhoto(index);
            tvPreviewTime.setText(DateUtils.formatDateTime(photo.takenAt));
            if (photos.size() > 1) {
                tvPageIndex.setText(getString(R.string.map_photo_page_index,
                        index + 1, photos.size()));
                updateDots(layoutDots, photos.size(), index);
            }
        };
        updateMeta.run();
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateMeta.run();
            }
        });

        Dialog dialog = new Dialog(requireContext());
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(content);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.CENTER);
        }
        dialog.show();
    }

    private void buildDots(LinearLayout container, int total, int activeIndex) {
        container.removeAllViews();
        int dotCount = Math.min(total, MAX_DOTS);
        for (int i = 0; i < dotCount; i++) {
            container.addView(createDot(i == activeIndex));
        }
    }

    private void updateDots(LinearLayout container, int total, int activeIndex) {
        int dotCount = Math.min(total, MAX_DOTS);
        if (container.getChildCount() != dotCount) {
            buildDots(container, total, activeIndex);
            return;
        }
        for (int i = 0; i < dotCount; i++) {
            View dot = container.getChildAt(i);
            dot.setBackgroundResource(i == activeIndex
                    ? R.drawable.bg_map_photo_dot_active
                    : R.drawable.bg_map_photo_dot_inactive);
            ViewGroup.LayoutParams lp = dot.getLayoutParams();
            if (lp instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) lp;
                params.width = i == activeIndex
                        ? getResources().getDimensionPixelSize(R.dimen.map_dot_active)
                        : getResources().getDimensionPixelSize(R.dimen.map_dot_inactive);
                params.height = params.width;
                dot.setLayoutParams(params);
            }
        }
    }

    private View createDot(boolean active) {
        View dot = new View(requireContext());
        int size = getResources().getDimensionPixelSize(active
                ? R.dimen.map_dot_active
                : R.dimen.map_dot_inactive);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(size, size);
        params.setMargins(6, 0, 6, 0);
        dot.setLayoutParams(params);
        dot.setBackgroundResource(active
                ? R.drawable.bg_map_photo_dot_active
                : R.drawable.bg_map_photo_dot_inactive);
        return dot;
    }

    private void setupFilters() {
        binding.btnDay.setOnClickListener(v -> loadPhotos("day"));
        binding.btnWeek.setOnClickListener(v -> loadPhotos("week"));
        binding.btnMonth.setOnClickListener(v -> loadPhotos("month"));
        binding.btnYear.setOnClickListener(v -> loadPhotos("year"));
        binding.btnAll.setOnClickListener(v -> loadPhotos("all"));
        selectChip(binding.btnAll);
    }

    private void selectChip(MaterialButton button) {
        if (selectedFilterBtn != null) {
            selectedFilterBtn.setBackgroundColor(Color.TRANSPARENT);
            selectedFilterBtn.setTextColor(getResources().getColor(R.color.text_secondary, null));
        }
        selectedFilterBtn = button;
        button.setBackgroundColor(getResources().getColor(R.color.lumi_card_elevated, null));
        button.setTextColor(getResources().getColor(R.color.text_primary, null));
    }

    private void loadPhotos(String filter) {
        selectChip(filterButton(filter));
        long from = DateUtils.filterStartMillis(filter);
        repository.getGeoPhotosSince(from, photos -> {
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> render(photos));
        });
    }

    private MaterialButton filterButton(String filter) {
        switch (filter) {
            case "day":
                return binding.btnDay;
            case "week":
                return binding.btnWeek;
            case "month":
                return binding.btnMonth;
            case "year":
                return binding.btnYear;
            default:
                return binding.btnAll;
        }
    }

    private void render(List<PhotoEntity> photos) {
        List<PhotoClusterHelper.Cluster> clusters = PhotoClusterHelper.cluster(photos);
        binding.tvPointCount.setText(getString(R.string.photo_count, photos.size()));
        if (aMap == null) {
            return;
        }
        aMap.clear();
        for (PhotoClusterHelper.Cluster cluster : clusters) {
            Marker marker = aMap.addMarker(new MarkerOptions()
                    .position(new LatLng(cluster.latitude, cluster.longitude))
                    .title(cluster.label)
                    .snippet(getString(R.string.map_marker_snippet, cluster.photos.size()))
                    .anchor(0.5f, 1.0f)
                    .icon(MapMarkerHelper.icon(requireContext())));
            marker.setObject(cluster);
        }
        if (!clusters.isEmpty()) {
            PhotoClusterHelper.Cluster first = clusters.get(0);
            aMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(first.latitude, first.longitude), 10f));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
        loadPhotos("all");
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        if (mapView != null) {
            mapView.onDestroy();
        }
        super.onDestroyView();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (mapView != null) {
            mapView.onSaveInstanceState(outState);
        }
    }
}
