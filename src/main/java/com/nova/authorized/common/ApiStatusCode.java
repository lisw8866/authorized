package com.nova.authorized.common;

import lombok.Getter;

import java.util.Arrays;

@Getter
public enum ApiStatusCode {

    // 成功
    SUCCESS(200, "success"),

    // 通用错误
    INTERNAL_ERROR(50000, "internal server error"),
    BAD_REQUEST(40000, "bad request"),

    // 业务相关错误示例
    USER_NOT_FOUND(10001, "user not found"),
    INVALID_PARAM(10002, "invalid parameter"),
    PERMISSION_DENIED(10003, "permission denied");

    private final int code;

    private final String message;

    ApiStatusCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public static ApiStatusCode of(int code) {
        return Arrays.stream(values()).filter(s -> s.code == code).findFirst()
                .orElseThrow(
                        () -> new IllegalArgumentException("Unknown api status code: " + code)
                );
    }

    @Override
    public String toString() {
        return code + " " + message;
    }
}
