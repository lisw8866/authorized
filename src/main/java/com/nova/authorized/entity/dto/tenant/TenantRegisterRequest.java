package com.nova.authorized.entity.dto.tenant;

import lombok.Data;

@Data
public class TenantRegisterRequest {

    private String code;

    private String name;

    private Long userId;
}
