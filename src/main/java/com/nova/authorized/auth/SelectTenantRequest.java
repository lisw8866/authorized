package com.nova.authorized.auth;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SelectTenantRequest {

    @NotNull(message = "Tenant ID can not be null")
    private Long tenantId;
}
