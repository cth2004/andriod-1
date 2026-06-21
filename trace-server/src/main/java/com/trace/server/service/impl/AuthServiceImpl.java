package com.trace.server.service.impl;

import com.trace.server.common.ErrorCode;
import com.trace.server.dto.AuthResponse;
import com.trace.server.dto.LoginRequest;
import com.trace.server.dto.RegisterRequest;
import com.trace.server.exception.BusinessException;
import com.trace.server.model.UserRecord;
import com.trace.server.security.JwtTokenProvider;
import com.trace.server.service.AuthService;
import com.trace.server.storage.FileDataStore;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    private final FileDataStore dataStore;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthServiceImpl(
            FileDataStore dataStore,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider) {
        this.dataStore = dataStore;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public AuthResponse register(RegisterRequest request) {
        if (dataStore.usernameExists(request.getUsername())) {
            throw new BusinessException(ErrorCode.CONFLICT, "用户名已存在");
        }
        UserRecord user = new UserRecord();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setNickname(
                request.getNickname() == null || request.getNickname().isBlank()
                        ? request.getUsername()
                        : request.getNickname()
        );
        UserRecord saved = dataStore.saveUser(user);
        String token = jwtTokenProvider.generateToken(saved.getId(), saved.getUsername());
        return new AuthResponse(token, saved.getId(), saved.getUsername(), saved.getNickname());
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        UserRecord user = dataStore.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误"));
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "用户名或密码错误");
        }
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername());
        return new AuthResponse(token, user.getId(), user.getUsername(), user.getNickname());
    }
}
