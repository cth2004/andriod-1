package com.trace.server.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class BackupFile {

    private Long userId;
    private String dataJson;
    private LocalDateTime updatedAt;
}
