package com.nova.authorized.entity.dto.dept;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class DeptCreateRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "父部门ID", example = "1 / Null")
    private Long parentId;

    @Schema(description = "部门编码（租户内唯一）", example = "TECH")
    @NotNull(message = "Code can not be null")
    private String code;

    @Schema(description = "部门名称", example = "技术部")
    @NotNull(message = "Name can not be null")
    private String name;

    @Schema(description = "排序值", example = "0")
    private Integer sort;
}