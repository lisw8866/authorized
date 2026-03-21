package com.nova.authorized.service.impl;

import com.nova.authorized.entity.dto.role.RoleCreateRequest;
import com.nova.authorized.entity.dto.tenant.TenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.TenantRegisterRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantCreateRequest;
import com.nova.authorized.entity.dto.user.UserCreateRequest;
import com.nova.authorized.entity.dto.user.UserRegisterRequest;
import com.nova.authorized.enums.PermissionScope;
import com.nova.authorized.enums.TenantType;
import com.nova.authorized.service.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(rollbackFor = Exception.class)
public class RegisterServiceImpl implements RegisterService {

    private final UserService userService;
    private final TenantService tenantService;
    private final UserTenantService userTenantService;
    private final RoleService roleService;
    private final UserRoleService userRoleService;
    private final RolePermissionService rolePermissionService;

    public RegisterServiceImpl(
            UserService userService,
            TenantService tenantService,
            UserTenantService userTenantService,
            RoleService roleService,
            UserRoleService userRoleService,
            RolePermissionService rolePermissionService
    ) {
        this.userService = userService;
        this.tenantService = tenantService;
        this.userTenantService = userTenantService;
        this.roleService = roleService;
        this.userRoleService = userRoleService;
        this.rolePermissionService = rolePermissionService;
    }

    @Override
    public void register(UserRegisterRequest request) {
        // 租户
        TenantCreateRequest tenantCreateRequest = new TenantCreateRequest();
        tenantCreateRequest.setCode(UUID.randomUUID().toString().replace("-", ""));
        tenantCreateRequest.setName(request.getEmail());
        tenantCreateRequest.setType(TenantType.PERSONAL.getCode());
        Long tenantId = this.tenantService.create(tenantCreateRequest);
        // 用户
        UserCreateRequest userCreateRequest = new UserCreateRequest();
        userCreateRequest.setUsername(request.getUsername());
        userCreateRequest.setPassword(request.getPassword());
        userCreateRequest.setPhone(request.getPhone());
        userCreateRequest.setEmail(request.getEmail());
        // 调用创建用户方法
        Long userId = this.userService.create(tenantId, userCreateRequest);
        // 用户租户关联
        UserTenantCreateRequest userTenantCreateRequest = new UserTenantCreateRequest();
        userTenantCreateRequest.setUsername(request.getUsername());
        this.userTenantService.create(tenantId, userId, userTenantCreateRequest);
        // 角色
        RoleCreateRequest roleCreateRequest = new RoleCreateRequest();
        roleCreateRequest.setCode("admin");
        roleCreateRequest.setName("admin");
        roleCreateRequest.setIsBuiltIn(true);
        Long roleId = this.roleService.create(tenantId, roleCreateRequest);
        // 绑定用户角色
        this.userRoleService.create(tenantId, userId, List.of(roleId));
        // 绑定角色权限 / 租户是不能自定义系统权限的，所以只需要按需查询出权限导入就行
        this.rolePermissionService.bindAllPermissionByScope(tenantId, roleId, PermissionScope.TENANT);
    }

    @Override
    public void register(TenantRegisterRequest request) {
        // 租户
        TenantCreateRequest tenantCreateRequest = new TenantCreateRequest();
        tenantCreateRequest.setName(request.getName());
        tenantCreateRequest.setCode(request.getCode());
        tenantCreateRequest.setType(TenantType.ORGANIZATION.getCode());
        Long tenantId = this.tenantService.create(tenantCreateRequest);
        // 用户
//        UserCreateRequest userCreateRequest = new UserCreateRequest();
//        userCreateRequest.setUsername(request.getUsername());
//        userCreateRequest.setPassword(request.getAdminPassword());
//        userCreateRequest.setPhone(request.getAdminPhone());
//        userCreateRequest.setEmail(request.getAdminEmail());
//        Long userId = this.userService.create(tenantId, userCreateRequest);
        // 用户租户
        UserTenantCreateRequest userTenantCreateRequest = new UserTenantCreateRequest();
        userTenantCreateRequest.setUsername("Test");
        this.userTenantService.create(tenantId, request.getUserId(), userTenantCreateRequest);
        // 角色
        RoleCreateRequest roleCreateRequest = new RoleCreateRequest();
        roleCreateRequest.setCode("admin");
        roleCreateRequest.setName("admin");
        roleCreateRequest.setIsBuiltIn(true);
        Long roleId = this.roleService.create(tenantId, roleCreateRequest);
        // 绑定用户角色
        this.userRoleService.create(tenantId, request.getUserId(), List.of(roleId));
        // 绑定角色权限 / 租户是不能自定义系统权限的，所以只需要按需查询出权限导入就行
        this.rolePermissionService.bindAllPermissionByScope(tenantId, roleId, PermissionScope.TENANT);
    }
}
