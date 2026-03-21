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
@TableName("sys_user_dept")
@Schema(description = "用户-部门关联关系")
public class UserDept implements Serializable {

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

    @TableField("dept_id")
    @Schema(description = "部门ID")
    private Long deptId;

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
