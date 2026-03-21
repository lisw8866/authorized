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
@TableName("sys_workspace_invite")
@Schema(description = "工作空间邀请记录")
public class WorkspaceInvite implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("tenant_id")
    @Schema(description = "租户ID")
    private Long tenantId;

    @TableField("workspace_id")
    @Schema(description = "工作空间ID")
    private Long workspaceId;

    @TableField("user_id")
    @Schema(description = "被邀请用户ID")
    private Long userId;

    @TableField("inviter_id")
    @Schema(description = "邀请人ID")
    private Long inviterId;

    @TableField("status")
    @Schema(description = "邀请状态")
    private Integer status;

    @TableField("created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField("updated_at")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
