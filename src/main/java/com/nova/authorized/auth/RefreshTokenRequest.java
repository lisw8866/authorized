package com.nova.authorized.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RefreshTokenRequest {
    @NotBlank(message = "refreshToken不能为空")
    @Schema(description = "刷新令牌")
    private String refreshToken;
}
