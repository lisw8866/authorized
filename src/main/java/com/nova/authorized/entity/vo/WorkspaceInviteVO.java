package com.nova.authorized.entity.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class WorkspaceInviteVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "邀请ID")
    private Long id;

    @Schema(description = "被邀请用户ID")
    private Long userId;

    @Schema(description = "被邀请用户名")
    private String username;

    @Schema(description = "邀请人ID")
    private Long inviterId;

    @Schema(description = "邀请状态: 0=PENDING,1=ACCEPTED,2=DECLINED")
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
