package com.nova.authorized.auth;

import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

@Getter
public enum AuthScope {
    TEMP("TEMP", "临时级别用户"),
    PLATFORM("PLATFORM", "平台级别用户"),
    TENANT("TENANT", "租户级别用户"),
    PERSONAL("PERSONAL", "个人级别用户");

    private final String code;

    private final String description;

    AuthScope(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public static AuthScope of(String code) {
        return Arrays.stream(values()).filter(s -> Objects.equals(s.code, code)).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown permission scope code: " + code)
                );
    }
}
