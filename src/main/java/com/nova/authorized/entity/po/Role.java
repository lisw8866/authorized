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
@TableName("sys_role")
@Schema(description = "系统角色")
public class Role implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("tenant_id")
    @Schema(description = "所属租户ID（平台角色为平台租户ID）")
    private Long tenantId;

    @TableField("code")
    @Schema(description = "角色编码（租户 + 作用域内唯一）")
    private String code;

    @TableField("name")
    @Schema(description = "角色名称")
    private String name;

    @TableField("scope_type")
    @Schema(
            description = "作用域: PLATFORM/TENANT/DEPARTMENT/PROJECT",
            example = "TENANT",
            allowableValues = {"PLATFORM", "TENANT", "DEPARTMENT", "PROJECT"}
    )
    private String scopeType;

    @TableField("template_id")
    @Schema(description = "角色模板ID")
    private Long templateId;

    @TableField(value = "status")
    private Integer status;

    @TableField(value = "is_built_in")
    private Boolean isBuiltIn;

    @TableField("created_by")
    @Schema(description = "创建人ID")
    private Long createdBy;

    @TableField("updated_by")
    @Schema(description = "更新人ID")
    private Long updatedBy;

    @TableField("created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
