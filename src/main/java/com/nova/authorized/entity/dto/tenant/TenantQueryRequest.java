package com.nova.authorized.entity.dto.tenant;

import lombok.Data;

@Data
public class TenantQueryRequest {

    private Long status;

    private String name;

    private Boolean isDeleted;

}
