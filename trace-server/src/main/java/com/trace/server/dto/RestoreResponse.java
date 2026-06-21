package com.trace.server.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RestoreResponse {

    private Long userId;
    private String dataJson;
    private LocalDateTime updatedAt;
}
