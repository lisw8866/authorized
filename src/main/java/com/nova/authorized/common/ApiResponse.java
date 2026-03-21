package com.nova.authorized.common;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Schema(description = "统一响应体")
@Data
@AllArgsConstructor
public class ApiResponse<T> {

    @Schema(description = "业务状态码")
    private int code;

    @Schema(description = "提示信息")
    private String message;

    @Schema(description = "数据")
    private T data;

    public static <T> ApiResponse<T> of(ApiStatusCode status, T data) {
        return new ApiResponse<>(status.getCode(), status.getMessage(), data);
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(ApiStatusCode.SUCCESS.getCode(), "success", data);
    }

    public static ApiResponse<Void> ok() {
        return new ApiResponse<>(ApiStatusCode.SUCCESS.getCode(), "success", null);
    }

    public static ApiResponse<Void> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}

