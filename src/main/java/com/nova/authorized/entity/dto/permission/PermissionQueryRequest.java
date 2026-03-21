package com.nova.authorized.entity.dto.permission;

import lombok.Data;

import java.util.List;

@Data
public class PermissionQueryRequest {

    private String code;

    private Long roleId;

    private List<Long> roleIds;

    private Long status;

    private String scopeType;

    private String notScopeType;
}
