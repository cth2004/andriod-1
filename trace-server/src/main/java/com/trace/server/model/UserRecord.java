package com.trace.server.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class UserRecord {

    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    private String avatarBase64;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public void touchCreated() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void touchUpdated() {
        this.updatedAt = LocalDateTime.now();
    }
}
