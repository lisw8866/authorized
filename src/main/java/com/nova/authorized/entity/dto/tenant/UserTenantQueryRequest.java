package com.nova.authorized.entity.dto.tenant;

import lombok.Data;

@Data
public class UserTenantQueryRequest {

    private Long status;

    private String username;

    private Long tenantId;

    private Long userId;
}
