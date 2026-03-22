package com.nova.authorized.auth;

import lombok.Data;

import java.util.List;

@Data
public class AuthCurrentResponse {
    private Long userId;
    private Long tenantId;
    private String tenantName;
    private Integer tenantType;
    private String username;
    private String email;
    private String phone;
    private Integer userTenantStatus;
    private List<String> roles;
    private List<String> permissions;
}
