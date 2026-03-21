package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Objects;

@Getter
public enum PermissionScope {

    PLATFORM("PLATFORM", "平台"),
    TENANT("TENANT", "租户"),
    DEPARTMENT("DEPARTMENT", "部门"),
    PROJECT("PROJECT", "项目");

    private final String code;

    private final String description;

    PermissionScope(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public static PermissionScope of(String code) {
        return Arrays.stream(values()).filter(s -> Objects.equals(s.code, code)).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown permission scope code: " + code)
                );
    }
}
