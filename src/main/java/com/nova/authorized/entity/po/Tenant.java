package com.nova.authorized.entity.po;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;


@Data
@TableName(value = "sys_tenant")
public class Tenant implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField(value = "code")
    private String code;

    @TableField(value = "name")
    private String name;

    @Schema(
            description = "类型(0=PLATFORM,1=PERSONAL,2=ORGANIZATION)",
            allowableValues = {"0","1","2"},
            example = "1"
    )
    @TableField(value = "type")
    private Integer type;

    @Schema(
            description = "状态(0=INACTIVE,1=ACTIVE,2=SUSPENDED,3=EXPIRED,9=BANNED)",
            allowableValues = {"0","1","2","3"},
            example = "1"
    )
    @TableField(value = "status")
    private Integer status;

    @TableField(value = "created_at")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    private LocalDateTime updatedAt;


}