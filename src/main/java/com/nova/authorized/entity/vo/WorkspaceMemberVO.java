package com.nova.authorized.entity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

@Data
public class WorkspaceMemberVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "平台用户ID")
    private Long userId;

    @Schema(description = "租户内用户名")
    private String username;

    @Schema(description = "邮箱")
    private String email;

    @Schema(description = "手机号")
    private String phone;

    @Schema(description = "角色列表")
    private List<RoleVO> roles;
}
