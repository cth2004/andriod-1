package com.example.trace.ui.profile;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.trace.R;
import com.example.trace.data.repository.PhotoRepository;
import com.example.trace.data.scanner.PhotoScanner;
import com.example.trace.databinding.FragmentProfileBinding;
import com.example.trace.sync.SyncManager;
import com.example.trace.ui.auth.LoginActivity;
import com.example.trace.util.AvatarManager;
import com.example.trace.util.ServerUrlHelper;
import com.example.trace.util.TokenManager;
import com.example.trace.util.TraceDialogs;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private SyncManager syncManager;
    private PhotoRepository repository;

    private final ActivityResultLauncher<String[]> photoPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean images = Boolean.TRUE.equals(result.getOrDefault(
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                ? Manifest.permission.READ_MEDIA_IMAGES
                                : Manifest.permission.READ_EXTERNAL_STORAGE, false));
                boolean location = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                        || Boolean.TRUE.equals(result.get(Manifest.permission.ACCESS_MEDIA_LOCATION));
                if (images && location) {
                    runScan();
                } else if (isAdded()) {
                    Toast.makeText(requireContext(), R.string.photo_permission_denied, Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<String> avatarPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    onAvatarPicked(uri);
                }
            });

    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding = FragmentProfileBinding.bind(view);
        syncManager = SyncManager.getInstance(requireContext());
        repository = PhotoRepository.getInstance(requireContext());

        refreshUserInfo();
        ServerUrlHelper.ensureDefault();
        binding.etServerUrl.setText(TokenManager.getServerUrl());
        binding.btnToggleAdvanced.setText(R.string.server_advanced_hide);
        refreshSummary();

        binding.layoutAvatar.setOnClickListener(v -> avatarPickerLauncher.launch("image/*"));
        binding.btnEditNickname.setOnClickListener(v -> showNicknameDialog());
        binding.btnScanPhotos.setOnClickListener(v -> requestScan());
        binding.btnSaveServer.setOnClickListener(v -> saveServerUrl());
        binding.btnToggleAdvanced.setOnClickListener(v -> toggleAdvanced());
        binding.btnBackup.setOnClickListener(v -> doBackup());
        binding.btnRestore.setOnClickListener(v -> doRestore());
        binding.btnLogout.setOnClickListener(v -> logout());

        binding.ivAvatar.post(() -> {
            binding.ivAvatar.setClipToOutline(true);
            binding.ivAvatar.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setOval(0, 0, view.getWidth(), view.getHeight());
                }
            });
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshSummary();
        syncProfileFromServer();
        checkSyncStatus();
    }

    private void refreshUserInfo() {
        AvatarManager.loadInto(binding.ivAvatar, requireContext());
        binding.tvNickname.setText(TokenManager.getNickname());
        binding.tvUsername.setText("@" + TokenManager.getUsername());
    }

    private void syncProfileFromServer() {
        if (!TokenManager.isLoggedIn()) {
            return;
        }
        syncManager.fetchProfile(new SyncManager.ProfileCallback() {
            @Override
            public void onSuccess(com.example.trace.data.remote.dto.UserProfileResponse profile) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> refreshUserInfo());
                }
            }

            @Override
            public void onError(String message) {
                // 离线时静默失败，不影响本地使用
            }
        });
    }

    private void onAvatarPicked(Uri uri) {
        if (!AvatarManager.saveFromUri(requireContext(), uri)) {
            Toast.makeText(requireContext(), R.string.avatar_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        refreshUserInfo();
        setLoading(true);
        String base64 = AvatarManager.toBase64(requireContext());
        syncManager.updateProfile(null, base64, new SyncManager.SyncCallback() {
            @Override
            public void onSuccess(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), R.string.avatar_updated, Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), R.string.avatar_saved_local, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void showNicknameDialog() {
        TraceDialogs.showSheet(requireContext(), R.layout.dialog_edit_nickname, (dialog, content) -> {
            EditText etNickname = content.findViewById(R.id.etNickname);
            etNickname.setText(TokenManager.getNickname());
            etNickname.setSelection(etNickname.getText().length());
            content.findViewById(R.id.btnCancel).setOnClickListener(v -> dialog.dismiss());
            content.findViewById(R.id.btnSave).setOnClickListener(v -> {
                String nickname = etNickname.getText().toString().trim();
                if (nickname.isEmpty()) {
                    Toast.makeText(requireContext(), R.string.nickname_empty, Toast.LENGTH_SHORT).show();
                    return;
                }
                dialog.dismiss();
                saveNickname(nickname);
            });
        });
    }

    private void saveNickname(String nickname) {
        TokenManager.updateNickname(nickname);
        binding.tvNickname.setText(nickname);
        setLoading(true);
        syncManager.updateProfile(nickname, null, new SyncManager.SyncCallback() {
            @Override
            public void onSuccess(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), R.string.nickname_updated, Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), R.string.nickname_saved_local, Toast.LENGTH_SHORT).show();
                    });
                }
            }
        });
    }

    private void toggleAdvanced() {
        boolean show = binding.layoutServerAdvanced.getVisibility() != View.VISIBLE;
        binding.layoutServerAdvanced.setVisibility(show ? View.VISIBLE : View.GONE);
        binding.btnToggleAdvanced.setText(show
                ? R.string.server_advanced_hide
                : R.string.server_advanced_show);
    }

    private void checkSyncStatus() {
        binding.tvSyncStatus.setText(R.string.sync_status_checking);
        binding.viewSyncDot.setBackgroundResource(R.drawable.bg_map_photo_dot_inactive);
        syncManager.testConnection(new SyncManager.SyncCallback() {
            @Override
            public void onSuccess(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        binding.tvSyncStatus.setText(R.string.sync_status_ok);
                        binding.tvSyncStatus.setTextColor(
                                getResources().getColor(R.color.text_secondary, null));
                        binding.viewSyncDot.setBackgroundResource(R.drawable.bg_sync_dot_ok);
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        binding.tvSyncStatus.setText(R.string.sync_status_off);
                        binding.tvSyncStatus.setTextColor(
                                getResources().getColor(R.color.text_tertiary, null));
                        binding.viewSyncDot.setBackgroundResource(R.drawable.bg_sync_dot_off);
                    });
                }
            }
        });
    }

    private void refreshSummary() {
        repository.getStats(stats -> {
            if (isAdded()) {
                requireActivity().runOnUiThread(() ->
                        binding.tvPhotoSummary.setText(
                                getString(R.string.profile_photo_summary, stats.totalPhotos, stats.geoPhotos)));
            }
        });
    }

    private void requestScan() {
        java.util.ArrayList<String> perms = new java.util.ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.READ_MEDIA_IMAGES);
        } else {
            perms.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            perms.add(Manifest.permission.ACCESS_MEDIA_LOCATION);
        }
        boolean allGranted = true;
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(requireContext(), p) != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }
        if (allGranted) {
            runScan();
        } else {
            photoPermissionLauncher.launch(perms.toArray(new String[0]));
        }
    }

    private void runScan() {
        setLoading(true);
        PhotoScanner.scan(requireContext(), new PhotoScanner.ScanCallback() {
            @Override
            public void onComplete(int added, int refreshed, int total) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(),
                                getString(R.string.scan_complete, added, refreshed, total),
                                Toast.LENGTH_LONG).show();
                        refreshSummary();
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    });
                }
            }
        });
    }

    private void saveServerUrl() {
        String url = binding.etServerUrl.getText().toString();
        ServerUrlHelper.applyAndSaveCustom(url);
        binding.tvServerStatus.setVisibility(View.VISIBLE);
        binding.tvServerStatus.setText(R.string.server_connecting);
        binding.tvServerStatus.setTextColor(getResources().getColor(R.color.text_secondary, null));
        binding.btnSaveServer.setEnabled(false);
        syncManager.testConnection(new SyncManager.SyncCallback() {
            @Override
            public void onSuccess(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        binding.btnSaveServer.setEnabled(true);
                        binding.tvServerStatus.setText(R.string.server_connected);
                        binding.tvServerStatus.setTextColor(
                                getResources().getColor(R.color.cyber_green, null));
                        Toast.makeText(requireContext(), R.string.server_saved, Toast.LENGTH_SHORT).show();
                        checkSyncStatus();
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        binding.btnSaveServer.setEnabled(true);
                        binding.tvServerStatus.setText(message);
                        binding.tvServerStatus.setTextColor(
                                getResources().getColor(R.color.cyber_red, null));
                    });
                }
            }
        });
    }

    private void doBackup() {
        setLoading(true);
        syncManager.backup(new SyncManager.SyncCallback() {
            @Override
            public void onSuccess(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    });
                }
            }
        });
    }

    private void doRestore() {
        setLoading(true);
        syncManager.restore(new SyncManager.SyncCallback() {
            @Override
            public void onSuccess(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        refreshSummary();
                    });
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() -> {
                        setLoading(false);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    });
                }
            }
        });
    }

    private void logout() {
        TokenManager.clear();
        startActivity(new Intent(requireContext(), LoginActivity.class));
        requireActivity().finish();
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnScanPhotos.setEnabled(!loading);
        binding.btnBackup.setEnabled(!loading);
        binding.btnRestore.setEnabled(!loading);
        binding.layoutAvatar.setEnabled(!loading);
        binding.btnEditNickname.setEnabled(!loading);
    }
}
