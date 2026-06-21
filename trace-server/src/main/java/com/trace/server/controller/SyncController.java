package com.trace.server.controller;

import com.trace.server.common.ApiResponse;
import com.trace.server.dto.BackupRequest;
import com.trace.server.dto.RestoreResponse;
import com.trace.server.service.SyncService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping("/backup")
    public ApiResponse<Map<String, Object>> backup(
            Authentication authentication,
            @Valid @RequestBody BackupRequest request) {
        Long userId = (Long) authentication.getPrincipal();
        syncService.backup(userId, request);
        Map<String, Object> result = new HashMap<>();
        result.put("userId", userId);
        result.put("saved", true);
        return ApiResponse.success("备份成功", result);
    }

    @GetMapping("/restore")
    public ApiResponse<RestoreResponse> restore(Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        return ApiResponse.success(syncService.restore(userId));
    }
}
