package com.nova.authorized.entity.dto.user;

import lombok.Data;

@Data
public class UserPasswordChangeRequest {

    private String oldPassword;

    private String newPassword;
}
