package com.nova.authorized.entity.dto.dept;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeptUpdateRequest {
    @NotBlank(message = "部门名称不能为空")
    @Schema(description = "部门名称")
    private String name;

    @Schema(description = "部门描述")
    private String description;

    @Schema(description = "同级排序号")
    private Integer sortOrder;
}
