package com.nova.authorized.entity.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("sys_permission")
@Schema(description = "系统权限")
public class Permission implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("code")
    @Schema(description = "权限编码（全局唯一，通常为 RESOURCE:ACTION）", example = "USER:CREATE")
    private String code;

    @TableField("resource")
    @Schema(description = "资源标识（模块 / 业务对象）", example = "USER")
    private String resource;

    @TableField("action")
    @Schema(description = "操作类型", example = "CREATE")
    private String action;

    @TableField("scope_type")
    @Schema(
            description = "权限作用域类型（PLATFORM=平台 / TENANT=租户 / DEPARTMENT=部门 / PROJECT=项目）",
            example = "TENANT",
            allowableValues = {"PLATFORM", "TENANT", "DEPARTMENT", "PROJECT"}
    )
    private String scopeType;

    @TableField("status")
    @Schema(description = "权限状态（0=DEPRECATED 弃用 / 1=ACTIVE 正常）", allowableValues = {"0","1"}, example = "1")
    private Integer status;

    @TableField("description")
    @Schema(description = "权限描述")
    private String description;

    @TableField("created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
