package com.nova.authorized.entity.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
public class WorkspaceVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "租户ID")
    private Long tenantId;

    @Schema(description = "工作空间编码")
    private String code;

    @Schema(description = "工作空间名称")
    private String name;

    @Schema(description = "可见性: PUBLIC/PRIVATE")
    private String visibility;

    @Schema(description = "状态: 0=DISABLED,1=ACTIVE,2=ARCHIVED")
    private Integer status;

    @Schema(description = "工作空间描述")
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;
}
