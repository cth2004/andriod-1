package com.trace.server.service;

import com.trace.server.dto.AuthResponse;
import com.trace.server.dto.LoginRequest;
import com.trace.server.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
