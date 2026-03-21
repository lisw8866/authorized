package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum WorkspaceVisibility {

    PUBLIC("PUBLIC", "公开"),
    PRIVATE("PRIVATE", "私有");

    private final String code;

    private final String description;

    WorkspaceVisibility(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public static WorkspaceVisibility of(String code) {
        return Arrays.stream(values()).filter(s -> s.code.equals(code)).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown workspace visibility code: " + code)
                );
    }
}
