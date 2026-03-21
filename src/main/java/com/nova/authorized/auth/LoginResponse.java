package com.nova.authorized.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class LoginResponse {

    @Schema(description = "访问令牌")
    private String accessToken;

    @Schema(description = "刷新令牌")
    private String refreshToken;

    @Schema(description = "租户ID")
    private Long tenantId;

    @Schema(description = "租户名称")
    private String tenantName;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "租户内用户名")
    private String username;

    @Schema(description = "访问令牌有效期（秒）")
    private Long expiresIn;
}
