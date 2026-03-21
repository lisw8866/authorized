package com.nova.authorized.entity.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class UserVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID")
    private Long id;

    @Schema(description = "租户ID")
    private Long tenantId;

    @Schema(description = "租户名称")
    private String tenantName;

    @Schema(description = "租户名称")
    private Integer tenantType;

    @Schema(description = "租户状态")
    private Integer tenantStatus;

    @Schema(description = "用户租户关联状态")
    private Integer userTenantStatus;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机")
    private String phone;

    @Schema(
            description = "用户状态（0=INIT 未激活 / 1=ACTIVE 正常 / 2=LOCKED 锁定 / 3=DISABLED 禁用 / 9=DELETED 删除）",
            allowableValues = {"0","1","2","3","9"},
            example = "1"
    )
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "修改时间")
    private LocalDateTime updatedAt;
}

