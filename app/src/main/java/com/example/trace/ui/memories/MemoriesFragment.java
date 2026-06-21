package com.example.trace.ui.memories;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.trace.R;
import com.example.trace.data.repository.PhotoRepository;
import com.example.trace.databinding.FragmentMemoriesBinding;

public class MemoriesFragment extends Fragment {

    private FragmentMemoriesBinding binding;
    private PhotoRepository repository;
    private MemoryAdapter adapter;

    public MemoriesFragment() {
        super(R.layout.fragment_memories);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentMemoriesBinding.bind(view);
        repository = PhotoRepository.getInstance(requireContext());
        adapter = new MemoryAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(adapter);
        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        repository.getMemoryPhotos(photos -> {
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                adapter.submitList(photos);
                binding.tvEmpty.setVisibility(photos.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }
}
