package com.nova.authorized.auth;

import lombok.Data;

@Data
public class TokenInfo {
    private Long userId;
    private Long tenantId;
}
