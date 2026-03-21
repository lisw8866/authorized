package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum PermissionStatus {

    ACTIVE(1, "正常"),
    DISABLE(2, "禁用"),
    DEPRECATED(9, "弃用");

    private final int code;

    private final String description;

    PermissionStatus(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public static PermissionStatus of(int code) {
        return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown permission status code: " + code)
                );
    }
}
