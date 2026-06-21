package com.trace.server.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProfileUpdateRequest {

    private String nickname;
    private String avatarBase64;
}
