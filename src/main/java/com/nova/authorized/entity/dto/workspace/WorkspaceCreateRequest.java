package com.nova.authorized.entity.dto.workspace;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class WorkspaceCreateRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "工作空间编码（租户内唯一）", example = "DEV")
    private String code;

    @Schema(description = "工作空间名称", example = "开发环境")
    private String name;
}
