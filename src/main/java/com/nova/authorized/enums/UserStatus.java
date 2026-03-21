package com.nova.authorized.enums;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum UserStatus {

    INIT(0, "初始", false),
    ACTIVE(1, "正常", true),
    DISABLED(2, "停用", false);

    private final int code;

    private final String description;

    private final boolean loginAllowed;

    UserStatus(int code, String description, boolean loginAllowed) {
        this.code = code;
        this.description = description;
        this.loginAllowed = loginAllowed;
    }

    public static UserStatus of(int code) {
        return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown user status code: " + code)
                );
    }

}
