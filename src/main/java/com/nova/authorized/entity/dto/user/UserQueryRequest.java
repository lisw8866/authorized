package com.nova.authorized.entity.dto.user;

import lombok.Data;

@Data
public class UserQueryRequest {

    private Long status;

    private String username;

    private Long userId;

    private String email;

    private String phone;
}
