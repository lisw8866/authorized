package com.nova.authorized.entity.dto.dept;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class DeptUserQueryRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long tenantId;

    private Long deptId;

    private Boolean notSetDept;
}