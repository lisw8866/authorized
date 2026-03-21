package com.nova.authorized.service;

import com.nova.authorized.auth.AuthCurrentResponse;
import com.nova.authorized.auth.LoginResponse;
import com.nova.authorized.entity.dto.user.ChangePasswordRequest;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface AuthService {

    User loadByEmailOrPhone(
            @NotBlank(message = "Email or phone can not be blank") String emailOrPhone
    );

    List<String> loadAuthorize(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId
    );

    TenantUserDetailVO loadUserTenantDetailById(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId
    );

    List<TenantUserDetailVO> loadUserTenantDetailByUserId(
            @NotNull(message = "User ID can not be null") Long userId
    );

    List<String> loadRoles(Long tenantId, Long userId);

    AuthCurrentResponse loadAuthCurrentInfo(Long tenantId, Long userId);

    void changePassword(Long tenantId, Long userId, ChangePasswordRequest request);

    LoginResponse refreshToken(String refreshToken);
}
