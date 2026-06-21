package com.example.trace.data.remote.dto;

public class ProfileUpdateRequest {

    public String nickname;
    public String avatarBase64;

    public ProfileUpdateRequest(String nickname, String avatarBase64) {
        this.nickname = nickname;
        this.avatarBase64 = avatarBase64;
    }
}
