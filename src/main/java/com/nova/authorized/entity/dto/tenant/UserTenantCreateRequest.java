package com.nova.authorized.entity.dto.tenant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UserTenantCreateRequest {

    @NotNull(message = "User ID can not be null")
    @NotBlank(message = "User name can not be black")
    private String username;
}
