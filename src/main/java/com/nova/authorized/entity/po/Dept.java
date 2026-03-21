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
@TableName("sys_dept")
@Schema(description = "系统部门")
public class Dept implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("tenant_id")
    @Schema(description = "租户ID")
    private Long tenantId;

    @TableField("parent_id")
    @Schema(description = "父部门ID", example = "0")
    private Long parentId;

    @TableField("code")
    @Schema(description = "部门编码（租户内唯一）", example = "TECH")
    private String code;

    @TableField("name")
    @Schema(description = "部门名称", example = "技术部")
    private String name;

    @TableField("status")
    @Schema(description = "部门状态（0=禁用 / 1=启用）", allowableValues = {"0","1"}, example = "1")
    private Integer status;

    @TableField("sort_order")
    @Schema(description = "排序值", example = "0")
    private Integer sortOrder;

    @TableField("description")
    @Schema(description = "部门描述")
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
