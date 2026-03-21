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
@TableName("sys_workspace")
@Schema(description = "工作空间表")
public class Workspace implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("tenant_id")
    @Schema(description = "租户ID")
    private Long tenantId;

    @TableField("code")
    @Schema(description = "工作空间编码（租户内唯一）", example = "DEV")
    private String code;

    @TableField("name")
    @Schema(description = "工作空间名称", example = "开发环境")
    private String name;

    @TableField("visibility")
    @Schema(description = "可见性: PUBLIC/PRIVATE", example = "PUBLIC")
    private String visibility;

    @TableField("status")
    @Schema(description = "状态: 0=DISABLED,1=ACTIVE,2=ARCHIVED", example = "1")
    private Integer status;

    @TableField("description")
    @Schema(description = "工作空间描述")
    private String description;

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
