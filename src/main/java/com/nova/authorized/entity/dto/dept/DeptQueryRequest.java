package com.nova.authorized.entity.dto.dept;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class DeptQueryRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long tenantId;

    private String code;

    private String name;
}