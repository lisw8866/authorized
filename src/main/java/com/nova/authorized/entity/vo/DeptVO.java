package com.nova.authorized.entity.vo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Schema(description = "系统部门")
public class DeptVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "租户ID")
    private Long tenantId;

    @Schema(description = "父部门ID", example = "Null")
    private Long parentId;

    @Schema(description = "部门路径（用于快速查询子部门）", example = "/1/3/8")
    private String path;

    @Schema(description = "部门层级（根部门=1）", example = "2")
    private Integer level;

    @Schema(description = "部门编码（租户内唯一）", example = "TECH")
    private String code;

    @Schema(description = "部门名称", example = "技术部")
    private String name;

    @Schema(description = "部门状态（0=禁用 / 1=启用）", allowableValues = {"0","1"}, example = "1")
    private Integer status;

    @Schema(description = "排序值", example = "0")
    private Integer sort;

    @Schema(description = "部门描述")
    private String description;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}