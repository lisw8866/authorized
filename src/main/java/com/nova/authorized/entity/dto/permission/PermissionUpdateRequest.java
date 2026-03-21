package com.nova.authorized.entity.dto.permission;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class PermissionUpdateRequest {

    @Schema(description = "权限ID")
    private Long id;

    @Schema(description = "资源标识（模块 / 业务对象）", example = "USER")
    private String resource;

    @Schema(description = "操作类型", example = "CREATE")
    private String action;

    @Schema(
            description = "权限作用域类型（PLATFORM=平台 / TENANT=租户 / DEPARTMENT=部门 / PROJECT=项目）",
            example = "TENANT",
            allowableValues = {"PLATFORM", "TENANT", "DEPARTMENT", "PROJECT"}
    )
    private String scopeType;

    @Schema(description = "权限描述")
    private String description;
}
