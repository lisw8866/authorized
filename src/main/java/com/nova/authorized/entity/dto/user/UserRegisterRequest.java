package com.nova.authorized.entity.dto.user;

import lombok.Data;

@Data
public class UserRegisterRequest {

    private String username;

    private String email;

    private String phone;

    private String password;

}
