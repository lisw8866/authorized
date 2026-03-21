package com.nova.authorized.entity.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class MemberCreateRequest {
    @NotNull(message = "用户ID不能为空")
    @Schema(description = "平台用户ID")
    private Long userId;

    @NotBlank(message = "用户名不能为空")
    @Schema(description = "租户内用户名")
    private String username;

    @Schema(description = "初始角色ID列表")
    private List<Long> roleIds;
}
