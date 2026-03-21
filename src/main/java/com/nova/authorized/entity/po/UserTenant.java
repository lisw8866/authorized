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

/**
 * 用户租户关系表
 */
@TableName("sys_user_tenant")
@Data
public class UserTenant implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField(value = "user_id")
    @Schema(description = "用户ID")
    private Long userId;

    @TableField(value = "tenant_id")
    @Schema(description = "租户ID")
    private Long tenantId;

    @TableField(value = "username")
    @Schema(description = "用户名")
    private String username;

    @Schema(
            description = "状态: 0=INACTIVE,1=ACTIVE,2=LOCKED,3=DISABLED,4=EXPIRED",
            example = "1"
    )
    @TableField(value = "status")
    private Integer status;

    @TableField(value = "login_fail_count")
    @Schema(description = "连续登录失败次数", example = "0")
    private Integer loginFailCount;

    @TableField(value = "login_fail_at")
    @Schema(description = "最近一次登录失败时间")
    private LocalDateTime loginFailAt;

    @TableField(value = "created_by")
    @Schema(description = "创建人ID")
    private Long createdBy;

    @TableField(value = "updated_by")
    @Schema(description = "更新人ID")
    private Long updatedBy;

    @TableField(value = "created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    @Schema(description = "修改时间")
    private LocalDateTime updatedAt;

}
