package com.nova.authorized.entity.dto.tenant;

import lombok.Data;

@Data
public class TenantCreateRequest {

    private String code;

    private String name;

    private Integer type;
}
