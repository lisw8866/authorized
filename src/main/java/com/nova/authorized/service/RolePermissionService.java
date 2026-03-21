package com.nova.authorized.service;

import com.nova.authorized.enums.PermissionScope;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface RolePermissionService {

    void create(
            @NotNull(message = "Tenant ID can not be null")Long tenantId,
            @NotNull(message = "Role ID can not be null") Long roleId,
            @NotNull(message = "Permissions ID can not be null")
            @Size(min = 1, message = "Permissions ID can not be empty") List<Long> permissionIds
    );

    void delete(
            @NotNull(message = "Tenant ID can not be null")Long tenantId,
            @NotNull(message = "Role ID can not be null") Long roleId,
            @NotNull(message = "Permissions ID can not be null") @Size(min = 1, message = "Permissions ID can not be empty") List<Long> permissionIds
    );

    boolean exists(
            @NotNull(message = "Role ID can not be null") Long roleId,
            @NotNull(message = "Permission ID can not be null") Long permissionId
    );

    List<Long> listRolePermission(
            @NotNull(message = "Role ID can not be null")Long roleId
    );

    void bindAllPermissionByScope(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "Role ID can not be null") Long roleId,
            @NotNull(message = "Permission scope can not be null") PermissionScope scope
    );
}
