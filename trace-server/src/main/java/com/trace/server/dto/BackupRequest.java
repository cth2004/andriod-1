package com.trace.server.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BackupRequest {

    @NotBlank(message = "备份 JSON 不能为空")
    private String dataJson;
}
