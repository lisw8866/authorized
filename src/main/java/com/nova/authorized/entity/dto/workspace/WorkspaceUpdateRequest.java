package com.nova.authorized.entity.dto.workspace;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class WorkspaceUpdateRequest {
    @NotBlank(message = "工作空间名称不能为空")
    @Schema(description = "工作空间名称")
    private String name;

    @Schema(description = "工作空间描述")
    private String description;
}
