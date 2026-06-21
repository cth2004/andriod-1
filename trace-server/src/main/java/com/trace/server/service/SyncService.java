package com.trace.server.service;

import com.trace.server.dto.BackupRequest;
import com.trace.server.dto.RestoreResponse;

public interface SyncService {

    void backup(Long userId, BackupRequest request);

    RestoreResponse restore(Long userId);
}
