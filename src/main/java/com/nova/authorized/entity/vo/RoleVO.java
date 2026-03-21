package com.nova.authorized.entity.vo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Schema(description = "系统角色")
public class RoleVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "角色ID")
    private Long id;

    @Schema(description = "所属租户ID（平台角色为平台租户ID）")
    private Long tenantId;

    @Schema(description = "所属租户类型")
    private Integer tenantType;

    @Schema(description = "角色编码（租户 + 作用域内唯一）")
    private String code;

    @Schema(description = "角色名称")
    private String name;

//    @Schema(
//            description = "角色作用域类型（PLATFORM=平台 / TENANT=租户 / DEPARTMENT=部门 / PROJECT=项目）",
//            example = "TENANT",
//            allowableValues = {"PLATFORM", "TENANT", "DEPARTMENT", "PROJECT"}
//    )
//    private String scopeType;
//
//    @Schema(description = "作用域ID（如租户ID、部门ID、项目ID 等）")
//    private Long scopeId;

    private Integer status;

    private Boolean isBuiltIn;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
