package com.trace.server.service.impl;

import com.trace.server.common.ErrorCode;
import com.trace.server.dto.ProfileUpdateRequest;
import com.trace.server.dto.UserProfileResponse;
import com.trace.server.exception.BusinessException;
import com.trace.server.model.UserRecord;
import com.trace.server.service.UserService;
import com.trace.server.storage.FileDataStore;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private static final int MAX_AVATAR_BASE64_LENGTH = 512_000;
    private static final int MAX_NICKNAME_LENGTH = 32;

    private final FileDataStore dataStore;

    public UserServiceImpl(FileDataStore dataStore) {
        this.dataStore = dataStore;
    }

    @Override
    public UserProfileResponse getProfile(Long userId) {
        return toResponse(findUser(userId));
    }

    @Override
    public UserProfileResponse updateProfile(Long userId, ProfileUpdateRequest request) {
        UserRecord user = findUser(userId);
        if (request.getNickname() != null) {
            String nickname = request.getNickname().trim();
            if (nickname.isEmpty()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "昵称不能为空");
            }
            if (nickname.length() > MAX_NICKNAME_LENGTH) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "昵称过长");
            }
            user.setNickname(nickname);
        }
        if (request.getAvatarBase64() != null) {
            String avatar = request.getAvatarBase64().trim();
            if (avatar.isEmpty()) {
                user.setAvatarBase64(null);
            } else {
                if (avatar.length() > MAX_AVATAR_BASE64_LENGTH) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "头像文件过大");
                }
                user.setAvatarBase64(avatar);
            }
        }
        UserRecord saved = dataStore.saveUser(user);
        return toResponse(saved);
    }

    private UserRecord findUser(Long userId) {
        return dataStore.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "用户不存在"));
    }

    private UserProfileResponse toResponse(UserRecord user) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatarBase64()
        );
    }
}
