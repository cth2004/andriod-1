package com.trace.server.service;

import com.trace.server.dto.ProfileUpdateRequest;
import com.trace.server.dto.UserProfileResponse;

public interface UserService {

    UserProfileResponse getProfile(Long userId);

    UserProfileResponse updateProfile(Long userId, ProfileUpdateRequest request);
}
