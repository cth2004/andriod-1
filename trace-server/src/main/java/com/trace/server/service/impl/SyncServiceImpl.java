package com.trace.server.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trace.server.common.ErrorCode;
import com.trace.server.dto.BackupRequest;
import com.trace.server.dto.RestoreResponse;
import com.trace.server.exception.BusinessException;
import com.trace.server.model.BackupFile;
import com.trace.server.service.SyncService;
import com.trace.server.storage.FileDataStore;
import org.springframework.stereotype.Service;

@Service
public class SyncServiceImpl implements SyncService {

    private final FileDataStore dataStore;
    private final ObjectMapper objectMapper;

    public SyncServiceImpl(FileDataStore dataStore, ObjectMapper objectMapper) {
        this.dataStore = dataStore;
        this.objectMapper = objectMapper;
    }

    @Override
    public void backup(Long userId, BackupRequest request) {
        validateJson(request.getDataJson());
        dataStore.saveBackup(userId, request.getDataJson());
    }

    @Override
    public RestoreResponse restore(Long userId) {
        BackupFile backup = dataStore.findBackup(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "尚未找到云端备份数据"));
        return new RestoreResponse(userId, backup.getDataJson(), backup.getUpdatedAt());
    }

    private void validateJson(String json) {
        try {
            JsonNode node = objectMapper.readTree(json);
            if (node == null || !node.isObject()) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "备份 JSON 必须是合法的 JSON 对象");
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "备份 JSON 格式不合法");
        }
    }
}
