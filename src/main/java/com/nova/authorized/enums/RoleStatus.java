package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum RoleStatus {

    DISABLE(0, "禁用"),

    ACTIVE(1, "正常启用");

    private final Integer code;

    private final String description;

    RoleStatus(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    public static RoleStatus of(int code) {
        return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown role status code: " + code)
                );
    }
}
