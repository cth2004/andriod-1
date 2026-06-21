package com.example.trace.sync;

import android.content.Context;

import com.example.trace.data.remote.RetrofitClient;
import com.example.trace.data.remote.dto.ApiResponse;
import com.example.trace.data.remote.dto.AuthResponse;
import com.example.trace.data.remote.dto.BackupRequest;
import com.example.trace.data.remote.dto.LoginRequest;
import com.example.trace.data.remote.dto.ProfileUpdateRequest;
import com.example.trace.data.remote.dto.RegisterRequest;
import com.example.trace.data.remote.dto.RestoreResponse;
import com.example.trace.data.remote.dto.UserProfileResponse;
import com.example.trace.data.repository.PhotoRepository;
import com.example.trace.util.AvatarManager;
import com.example.trace.util.TokenManager;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Response;

public class SyncManager {

    private static SyncManager instance;
    private final Context appContext;
    private final PhotoRepository photoRepo;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public interface SyncCallback {
        void onSuccess(String message);

        void onError(String message);
    }

    public interface ProfileCallback {
        void onSuccess(UserProfileResponse profile);

        void onError(String message);
    }

    private SyncManager(Context context) {
        appContext = context.getApplicationContext();
        photoRepo = PhotoRepository.getInstance(context);
    }

    public static synchronized SyncManager getInstance(Context context) {
        if (instance == null) {
            instance = new SyncManager(context.getApplicationContext());
        }
        return instance;
    }

    public void login(String username, String password, SyncCallback callback) {
        executor.execute(() -> {
            try {
                Response<ApiResponse<AuthResponse>> response = RetrofitClient.getApi()
                        .login(new LoginRequest(username, password))
                        .execute();
                handleAuthResponse(response, callback);
            } catch (IOException e) {
                callback.onError("无法连接服务器，请检查地址与网络");
            }
        });
    }

    public void register(String username, String password, String nickname, SyncCallback callback) {
        executor.execute(() -> {
            try {
                Response<ApiResponse<AuthResponse>> response = RetrofitClient.getApi()
                        .register(new RegisterRequest(username, password, nickname))
                        .execute();
                handleAuthResponse(response, callback);
            } catch (IOException e) {
                callback.onError("无法连接服务器，请检查地址与网络");
            }
        });
    }

    private void handleAuthResponse(Response<ApiResponse<AuthResponse>> response, SyncCallback callback) {
        if (!response.isSuccessful() || response.body() == null) {
            callback.onError("服务器无响应");
            return;
        }
        ApiResponse<AuthResponse> body = response.body();
        if (body.code != 0 || body.data == null) {
            callback.onError(body.message != null ? body.message : "登录失败");
            return;
        }
        AuthResponse auth = body.data;
        TokenManager.saveAuth(auth.token, auth.userId, auth.username, auth.nickname);
        callback.onSuccess(body.message != null ? body.message : "成功");
    }

    public void testConnection(SyncCallback callback) {
        executor.execute(() -> {
            try {
                Response<ApiResponse<Map<String, String>>> response = RetrofitClient.getApi()
                        .health()
                        .execute();
                if (response.isSuccessful() && response.body() != null && response.body().code == 0) {
                    callback.onSuccess("连接成功");
                } else {
                    callback.onError("服务器无响应");
                }
            } catch (IOException e) {
                callback.onError("无法连接，请确认电脑上的服务和穿透映射已启动");
            }
        });
    }

    public void fetchProfile(ProfileCallback callback) {
        if (!TokenManager.isLoggedIn()) {
            callback.onError("未登录");
            return;
        }
        executor.execute(() -> {
            try {
                Response<ApiResponse<UserProfileResponse>> response = RetrofitClient.getApi()
                        .getProfile()
                        .execute();
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("无法获取资料");
                    return;
                }
                ApiResponse<UserProfileResponse> body = response.body();
                if (body.code != 0 || body.data == null) {
                    callback.onError(body.message != null ? body.message : "无法获取资料");
                    return;
                }
                applyProfileLocally(body.data);
                callback.onSuccess(body.data);
            } catch (IOException e) {
                callback.onError("网络异常");
            }
        });
    }

    public void updateProfile(String nickname, String avatarBase64, SyncCallback callback) {
        if (!TokenManager.isLoggedIn()) {
            callback.onError("未登录");
            return;
        }
        executor.execute(() -> {
            try {
                Response<ApiResponse<UserProfileResponse>> response = RetrofitClient.getApi()
                        .updateProfile(new ProfileUpdateRequest(nickname, avatarBase64))
                        .execute();
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("更新失败");
                    return;
                }
                ApiResponse<UserProfileResponse> body = response.body();
                if (body.code != 0 || body.data == null) {
                    callback.onError(body.message != null ? body.message : "更新失败");
                    return;
                }
                applyProfileLocally(body.data);
                callback.onSuccess(body.message != null ? body.message : "已保存");
            } catch (IOException e) {
                callback.onError("网络异常，请检查服务器连接");
            }
        });
    }

    private void applyProfileLocally(UserProfileResponse profile) {
        if (profile.nickname != null && !profile.nickname.isEmpty()) {
            TokenManager.updateNickname(profile.nickname);
        }
        if (profile.avatarBase64 != null && !profile.avatarBase64.isEmpty()) {
            File local = AvatarManager.getAvatarFile(appContext);
            if (!local.exists()) {
                AvatarManager.saveFromBase64(appContext, profile.avatarBase64);
            }
        }
    }

    public void backup(SyncCallback callback) {
        executor.execute(() -> {
            try {
                String json = photoRepo.exportPayloadJson();
                Response<ApiResponse<Map<String, Object>>> response = RetrofitClient.getApi()
                        .backup(new BackupRequest(json))
                        .execute();
                if (response.isSuccessful() && response.body() != null && response.body().code == 0) {
                    callback.onSuccess("备份成功");
                } else {
                    String msg = response.body() != null ? response.body().message : "备份失败";
                    callback.onError(msg);
                }
            } catch (IOException e) {
                callback.onError("无法连接服务器");
            }
        });
    }

    public void restore(SyncCallback callback) {
        executor.execute(() -> {
            try {
                Response<ApiResponse<RestoreResponse>> response = RetrofitClient.getApi()
                        .restore()
                        .execute();
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError("服务器无响应");
                    return;
                }
                ApiResponse<RestoreResponse> body = response.body();
                if (body.code != 0 || body.data == null || body.data.dataJson == null) {
                    callback.onError(body.message != null ? body.message : "恢复失败");
                    return;
                }
                photoRepo.importPayloadJson(body.data.dataJson, new PhotoRepository.VoidCallback() {
                    @Override
                    public void onComplete() {
                        callback.onSuccess("恢复成功");
                    }

                    @Override
                    public void onError(Exception e) {
                        callback.onError("写入本地失败");
                    }
                });
            } catch (IOException e) {
                callback.onError("无法连接服务器");
            }
        });
    }
}
