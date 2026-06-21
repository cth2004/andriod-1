package com.example.trace.ui.statistics;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.trace.R;
import com.example.trace.data.repository.PhotoRepository;
import com.example.trace.databinding.FragmentStatisticsBinding;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.List;

public class StatisticsFragment extends Fragment {

    private static final int ACCENT = Color.parseColor("#6B9BD1");
    private static final int ACCENT_DIM = Color.parseColor("#4A7BB5");
    private static final int TEXT_SEC = Color.parseColor("#A8B8CC");
    private static final int GRID = Color.parseColor("#2A3F5F");

    private FragmentStatisticsBinding binding;
    private PhotoRepository repository;
    private CityRankAdapter cityRankAdapter;

    public StatisticsFragment() {
        super(R.layout.fragment_statistics);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentStatisticsBinding.bind(view);
        repository = PhotoRepository.getInstance(requireContext());
        cityRankAdapter = new CityRankAdapter();
        binding.recyclerCities.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerCities.setAdapter(cityRankAdapter);
        binding.recyclerCities.setNestedScrollingEnabled(false);
        loadStats();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        repository.getStats(stats -> {
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> render(stats));
        });
    }

    private void render(PhotoRepository.PhotoStats stats) {
        int geoPercent = stats.totalPhotos > 0
                ? Math.round(100f * stats.geoPhotos / stats.totalPhotos) : 0;

        binding.tvTotal.setText(formatStat(R.string.stats_total, String.valueOf(stats.totalPhotos)));
        binding.tvGeo.setText(formatStat(R.string.stats_geo, geoPercent + "%"));
        binding.tvCities.setText(formatStat(R.string.stats_cities, String.valueOf(stats.cityCount)));
        binding.tvMonths.setText(formatStat(R.string.stats_months, String.valueOf(stats.activeMonths)));

        if (stats.topCity != null && !stats.topCity.isEmpty()) {
            binding.tvHighlight.setVisibility(View.VISIBLE);
            binding.tvHighlightSub.setVisibility(View.VISIBLE);
            binding.tvHighlight.setText(getString(R.string.stats_favorite_city, stats.topCity));
            binding.tvHighlightSub.setText(getString(
                    R.string.stats_favorite_city_sub, stats.topCityCount));
        } else if (stats.peakMonthCount > 0) {
            binding.tvHighlight.setVisibility(View.VISIBLE);
            binding.tvHighlightSub.setVisibility(View.VISIBLE);
            binding.tvHighlight.setText(getString(
                    R.string.stats_peak_month, stats.peakMonth + 1));
            binding.tvHighlightSub.setText(getString(
                    R.string.stats_peak_month_sub, stats.peakMonthCount));
        } else {
            binding.tvHighlight.setText(R.string.stats_no_data);
            binding.tvHighlightSub.setVisibility(View.GONE);
        }

        renderMonthlyChart(stats);
        renderCityList(stats);
    }

    private String formatStat(int labelRes, String value) {
        return getString(labelRes) + "\n" + value;
    }

    private void renderMonthlyChart(PhotoRepository.PhotoStats stats) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            entries.add(new BarEntry(i, stats.monthlyCounts[i]));
            labels.add((i + 1) + "月");
        }

        BarDataSet dataSet = new BarDataSet(entries, "");
        dataSet.setColor(ACCENT);
        dataSet.setValueTextColor(TEXT_SEC);
        dataSet.setValueTextSize(9f);
        if (stats.peakMonthCount > 0) {
            dataSet.setColors(buildMonthColors(stats.peakMonth));
        }

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.55f);
        binding.chartMonthly.setData(barData);
        binding.chartMonthly.getDescription().setEnabled(false);
        binding.chartMonthly.getLegend().setEnabled(false);
        binding.chartMonthly.getAxisLeft().setTextColor(TEXT_SEC);
        binding.chartMonthly.getAxisRight().setEnabled(false);
        XAxis xAxis = binding.chartMonthly.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setTextColor(TEXT_SEC);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        binding.chartMonthly.getAxisLeft().setGridColor(GRID);
        xAxis.setGridColor(GRID);
        binding.chartMonthly.setBackgroundColor(Color.TRANSPARENT);
        binding.chartMonthly.invalidate();
    }

    private int[] buildMonthColors(int peakMonth) {
        int[] colors = new int[12];
        for (int i = 0; i < 12; i++) {
            colors[i] = i == peakMonth ? ACCENT : ACCENT_DIM;
        }
        return colors;
    }

    private void renderCityList(PhotoRepository.PhotoStats stats) {
        if (stats.topCities.isEmpty()) {
            binding.recyclerCities.setVisibility(View.GONE);
            binding.tvNoCities.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerCities.setVisibility(View.VISIBLE);
            binding.tvNoCities.setVisibility(View.GONE);
            cityRankAdapter.submitList(stats.topCities);
        }
    }
}
