package com.nova.authorized.entity.po;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@TableName("sys_user")
@Schema(description = "系统用户")
public class User implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField(value = "password")
    @Schema(description = "用户密码")
    private String password;

    @TableField(value = "email")
    @Schema(description = "邮箱地址-全局唯一")
    private String email;

    @TableField(value = "phone")
    @Schema(description = "手机号码-全局唯一")
    private String phone;

    @Schema(
            description = "用户状态（0=INIT 未激活 / 1=ACTIVE 正常 / 2=LOCKED 锁定 / 3=DISABLED 禁用 / 9=DELETED 删除）",
            allowableValues = {"0","1","2","3","9"},
            example = "1"
    )
    @TableField(value = "status")
    private Integer status;

    @TableField(value = "created_at")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    @Schema(description = "修改时间")
    private LocalDateTime updatedAt;
}

