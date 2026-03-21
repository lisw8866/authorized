package com.nova.authorized.service;

import com.nova.authorized.entity.po.UserRole;
import com.nova.authorized.enums.PermissionScope;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface UserRoleService {

    List<UserRole> list(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId
    );

    void create(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId,
            @NotNull(message = "Roles ID can not be null") @Size(min = 1, message = "Roles ID can not be empty") List<Long> roleIds
    );

    void delete(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId,
            @NotNull(message = "Roles ID can not be null") @Size(min = 1, message = "Roles ID can not be empty") List<Long> roleIds
    );

    boolean exists(Long tenantId, Long userId, Long roleId);


}
