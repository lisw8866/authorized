package com.nova.authorized.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class LoginTempResponse {

    private String tempToken;

    private List<TenantOption> tenants;


    @Data
    static class TenantOption {

        private Long tenantId;

        private String tenantName;

        @Schema(description = "租户内用户名")
        private String username;
    }

}
