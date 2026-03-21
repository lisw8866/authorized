package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum WorkspaceStatus {

    DISABLED(0, "禁用"),
    ACTIVE(1, "启用"),
    ARCHIVED(2, "归档");

    private final int code;

    private final String description;

    WorkspaceStatus(int code, String description) {
        this.code = code;
        this.description = description;
    }

    public static WorkspaceStatus of(int code) {
        return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown workspace status code: " + code)
                );
    }
}
