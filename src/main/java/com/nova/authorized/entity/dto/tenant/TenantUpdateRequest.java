package com.nova.authorized.entity.dto.tenant;

import lombok.Data;

@Data
public class TenantUpdateRequest {

    private Long id;

    private String code;

    private String name;
}
