package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum DeptStatus {

    DISABLED(0, "禁用"),
    ACTIVE(1, "启用");

    private final int code;

    private final String description;

    DeptStatus(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public static DeptStatus of(int code) {
        return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown dept status code: " + code)
                );
    }
}
