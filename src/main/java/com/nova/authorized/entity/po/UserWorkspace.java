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
@TableName("sys_user_workspace")
@Schema(description = "用户-工作空间关联关系")
public class UserWorkspace implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("tenant_id")
    @Schema(description = "租户ID")
    private Long tenantId;

    @TableField("user_id")
    @Schema(description = "用户ID")
    private Long userId;

    @TableField("workspace_id")
    @Schema(description = "工作空间ID")
    private Long workspaceId;

    @TableField("created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField("created_by")
    @Schema(description = "创建人ID")
    private Long createdBy;

    @TableField("updated_at")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;

    @TableField("updated_by")
    @Schema(description = "更新人ID")
    private Long updatedBy;
}
