package com.trace.server.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.trace.server.common.ErrorCode;
import com.trace.server.exception.BusinessException;
import com.trace.server.model.BackupFile;
import com.trace.server.model.UserRecord;
import com.trace.server.model.UsersFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class FileDataStore {

    private final Path dataDir;
    private final Path usersFile;
    private final Path backupsDir;
    private final ObjectMapper objectMapper;
    private final Object lock = new Object();

    public FileDataStore(@Value("${trace.data-dir:./data}") String dataDirPath) {
        this.dataDir = Path.of(dataDirPath);
        this.usersFile = dataDir.resolve("users.json");
        this.backupsDir = dataDir.resolve("backups");
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        initDirectories();
    }

    private void initDirectories() {
        try {
            Files.createDirectories(backupsDir);
            if (!Files.exists(usersFile)) {
                writeUsers(new UsersFile());
            }
        } catch (IOException e) {
            throw new IllegalStateException("无法初始化数据目录: " + dataDir, e);
        }
    }

    public boolean usernameExists(String username) {
        synchronized (lock) {
            return readUsers().getUsers().stream()
                    .anyMatch(user -> user.getUsername().equalsIgnoreCase(username));
        }
    }

    public UserRecord saveUser(UserRecord user) {
        synchronized (lock) {
            UsersFile usersFileData = readUsers();
            if (user.getId() == null) {
                user.setId(usersFileData.getNextId());
                usersFileData.setNextId(usersFileData.getNextId() + 1);
                user.touchCreated();
                usersFileData.getUsers().add(user);
            } else {
                UserRecord existing = findUserInList(usersFileData, user.getId())
                        .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "用户不存在"));
                existing.setUsername(user.getUsername());
                existing.setPasswordHash(user.getPasswordHash());
                existing.setNickname(user.getNickname());
                existing.setAvatarBase64(user.getAvatarBase64());
                existing.touchUpdated();
                user = existing;
            }
            writeUsers(usersFileData);
            return user;
        }
    }

    public Optional<UserRecord> findByUsername(String username) {
        synchronized (lock) {
            return readUsers().getUsers().stream()
                    .filter(user -> user.getUsername().equals(username))
                    .findFirst();
        }
    }

    public Optional<UserRecord> findById(Long userId) {
        synchronized (lock) {
            return findUserInList(readUsers(), userId);
        }
    }

    public void saveBackup(Long userId, String dataJson) {
        synchronized (lock) {
            if (findById(userId).isEmpty()) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
            }
            BackupFile backup = new BackupFile();
            backup.setUserId(userId);
            backup.setDataJson(dataJson);
            backup.setUpdatedAt(LocalDateTime.now());
            try {
                objectMapper.writerWithDefaultPrettyPrinter()
                        .writeValue(backupPath(userId).toFile(), backup);
            } catch (IOException e) {
                throw new IllegalStateException("写入备份文件失败", e);
            }
        }
    }

    public Optional<BackupFile> findBackup(Long userId) {
        synchronized (lock) {
            Path path = backupPath(userId);
            if (!Files.exists(path)) {
                return Optional.empty();
            }
            try {
                return Optional.of(objectMapper.readValue(path.toFile(), BackupFile.class));
            } catch (IOException e) {
                throw new IllegalStateException("读取备份文件失败", e);
            }
        }
    }

    private Optional<UserRecord> findUserInList(UsersFile usersFileData, Long userId) {
        return usersFileData.getUsers().stream()
                .filter(user -> user.getId().equals(userId))
                .findFirst();
    }

    private Path backupPath(Long userId) {
        return backupsDir.resolve("user_" + userId + ".json");
    }

    private UsersFile readUsers() {
        try {
            if (!Files.exists(usersFile)) {
                return new UsersFile();
            }
            UsersFile data = objectMapper.readValue(usersFile.toFile(), UsersFile.class);
            if (data.getUsers() == null) {
                data.setUsers(new java.util.ArrayList<>());
            }
            return data;
        } catch (IOException e) {
            throw new IllegalStateException("读取用户文件失败", e);
        }
    }

    private void writeUsers(UsersFile data) {
        try {
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(usersFile.toFile(), data);
        } catch (IOException e) {
            throw new IllegalStateException("写入用户文件失败", e);
        }
    }
}
