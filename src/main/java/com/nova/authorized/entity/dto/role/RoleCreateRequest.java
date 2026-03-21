package com.nova.authorized.entity.dto.role;

import com.nova.authorized.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.io.Serializable;

@Data
public class RoleCreateRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "角色编码（租户 + 作用域内唯一）")
    @NotNull(message = "Role code can not be null")
    private String code;

    @Schema(description = "角色名称")
    private String name;

//    @Schema(
//            description = "角色作用域类型（PLATFORM=平台 / TENANT=租户 / DEPARTMENT=部门 / PROJECT=项目）",
//            example = "TENANT",
//            allowableValues = {"PLATFORM", "TENANT", "DEPARTMENT", "PROJECT"}
//    )
//    @NotNull(message = "Role scope type can not be null")
//    private String scopeType;
//
//    @Schema(description = "作用域ID（如租户ID、部门ID、项目ID 等）")
//    @NotNull(message = "Role scope id can not be null")
//    private Long scopeId;

    @NotNull(message = "Role isBuildIn can not be null")
    private Boolean isBuiltIn;
}