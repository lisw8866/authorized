package com.nova.authorized.entity.dto.member;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class MemberUpdateRequest {
    @Schema(description = "用户名")
    private String username;
}
