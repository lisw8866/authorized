package com.nova.authorized.entity.dto.role;

import lombok.Data;

@Data
public class RoleQueryRequest {

    private Long tenantId;

    private String code;

    private String name;

    private String scopeType;

    private Long scopeId;
}
