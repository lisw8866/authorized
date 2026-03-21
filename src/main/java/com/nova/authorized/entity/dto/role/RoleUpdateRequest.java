package com.nova.authorized.entity.dto.role;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class RoleUpdateRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    @Schema(description = "角色编码（租户 + 作用域内唯一）")
    private String code;

    @Schema(description = "角色名称")
    private String name;

    @Schema(
            description = "角色作用域类型（PLATFORM=平台 / TENANT=租户 / DEPARTMENT=部门 / PROJECT=项目）",
            example = "TENANT",
            allowableValues = {"PLATFORM", "TENANT", "DEPARTMENT", "PROJECT"}
    )
    private String scopeType;

    @Schema(description = "作用域ID（如租户ID、部门ID、项目ID 等）")
    private Long scopeId;

    private Boolean isBuiltIn;
}
