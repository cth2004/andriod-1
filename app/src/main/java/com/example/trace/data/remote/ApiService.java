package com.example.trace.data.remote;

import com.example.trace.data.remote.dto.ApiResponse;
import com.example.trace.data.remote.dto.AuthResponse;
import com.example.trace.data.remote.dto.BackupRequest;
import com.example.trace.data.remote.dto.LoginRequest;
import com.example.trace.data.remote.dto.ProfileUpdateRequest;
import com.example.trace.data.remote.dto.RegisterRequest;
import com.example.trace.data.remote.dto.RestoreResponse;
import com.example.trace.data.remote.dto.UserProfileResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface ApiService {

    @GET("api/health")
    Call<ApiResponse<Map<String, String>>> health();

    @POST("api/auth/login")
    Call<ApiResponse<AuthResponse>> login(@Body LoginRequest request);

    @POST("api/auth/register")
    Call<ApiResponse<AuthResponse>> register(@Body RegisterRequest request);

    @GET("api/user/profile")
    Call<ApiResponse<UserProfileResponse>> getProfile();

    @PUT("api/user/profile")
    Call<ApiResponse<UserProfileResponse>> updateProfile(@Body ProfileUpdateRequest request);

    @POST("api/sync/backup")
    Call<ApiResponse<Map<String, Object>>> backup(@Body BackupRequest request);

    @GET("api/sync/restore")
    Call<ApiResponse<RestoreResponse>> restore();
}
