package com.nova.authorized.entity.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Schema(description = "系统用户")
public class UserDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "邮箱地址-全局唯一")
    private String email;

    @Schema(description = "手机号码-全局唯一")
    private String phone;

    @Schema(
            description = "用户状态（0=INIT 未激活 / 1=ACTIVE 正常 / 2=LOCKED 锁定 / 3=DISABLED 禁用 / 9=DELETED 删除）",
            allowableValues = {"0","1","2","3","9"},
            example = "1"
    )
    private Integer status;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "修改时间")
    private LocalDateTime updatedAt;
}

