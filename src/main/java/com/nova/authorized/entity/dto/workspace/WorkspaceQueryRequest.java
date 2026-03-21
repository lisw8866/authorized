package com.nova.authorized.entity.dto.workspace;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class WorkspaceQueryRequest {
    @Schema(description = "工作空间编码（模糊）")
    private String code;

    @Schema(description = "工作空间名称（模糊）")
    private String name;

    @Schema(description = "状态")
    private Integer status;

    @Schema(description = "可见性: PUBLIC/PRIVATE")
    private String visibility;
}
