package com.example.trace.ui;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.trace.R;
import com.example.trace.databinding.ActivityMainBinding;
import com.example.trace.ui.map.PhotoMapFragment;
import com.example.trace.ui.memories.MemoriesFragment;
import com.example.trace.ui.profile.ProfileFragment;
import com.example.trace.ui.statistics.StatisticsFragment;
import com.example.trace.ui.timeline.TimelineFragment;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment;
            int id = item.getItemId();
            if (id == R.id.nav_map) {
                fragment = new PhotoMapFragment();
            } else if (id == R.id.nav_timeline) {
                fragment = new TimelineFragment();
            } else if (id == R.id.nav_statistics) {
                fragment = new StatisticsFragment();
            } else if (id == R.id.nav_memories) {
                fragment = new MemoriesFragment();
            } else {
                fragment = new ProfileFragment();
            }
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_map);
        }
    }
}
