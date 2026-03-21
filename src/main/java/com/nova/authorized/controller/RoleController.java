package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.role.RoleCreateRequest;
import com.nova.authorized.entity.dto.role.RoleQueryRequest;
import com.nova.authorized.entity.dto.role.RoleUpdateRequest;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.RoleStatus;
import com.nova.authorized.service.RolePermissionService;
import com.nova.authorized.service.RoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Tag(name = "角色管理")
@RestController
@RequestMapping(value = "/role")
public class RoleController {

    private final RoleService roleService;


    private final RolePermissionService rolePermissionService;

    public RoleController(RoleService roleService, RolePermissionService rolePermissionService) {
        this.roleService = roleService;
        this.rolePermissionService = rolePermissionService;
    }

    @Operation(summary = "创建角色")
    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('role:create')")
    public void create(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid RoleCreateRequest request) {
        this.roleService.create(principal.getTenantId(), request);
    }

    @Operation(summary = "更新角色")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('role:update')")
    public void update(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody @Valid RoleUpdateRequest dto) {
        this.roleService.updateById(principal.getTenantId(), dto);
    }

    @Operation(summary = "分页查询角色")
    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('role:query')")
    public IPage<RoleVO> pageList(@AuthenticationPrincipal AuthUser principal, RoleQueryRequest request, ApiPageParam apiPageParam) {
        request.setTenantId(principal.getTenantId());
        return this.roleService.pageList(request, apiPageParam);
    }

    @Operation(summary = "查询角色列表")
    @GetMapping(value = "/list")
    @PreAuthorize("@rbacService.hasPermission('role:query')")
    public List<RoleVO> list(@AuthenticationPrincipal AuthUser principal, RoleQueryRequest request) {
        request.setTenantId(principal.getTenantId());
        return this.roleService.list(request);
    }

    @Operation(summary = "检查角色编码是否存在")
    @GetMapping("/exists/code")
    @PreAuthorize("@rbacService.hasPermission('role:query')")
    public boolean checkCodeExists(@AuthenticationPrincipal AuthUser principal,
                                   @RequestParam(name = "roleId", required = false) Long roleId, @RequestParam(name = "code") String code) {
        return this.roleService.checkCodeExists(roleId, principal.getTenantId(), code);
    }

    @Operation(summary = "停用角色")
    @PutMapping(value = "/{roleId}/disable")
    @PreAuthorize("@rbacService.hasPermission('role:disable')")
    public void disable(@PathVariable(name = "roleId") Long roleId) {
        this.roleService.changeStatus(roleId, RoleStatus.DISABLE);
    }

    @Operation(summary = "启用角色")
    @PutMapping(value = "/{roleId}/enable")
    @PreAuthorize("@rbacService.hasPermission('role:enable')")
    public void enable(@PathVariable(name = "roleId") Long roleId) {
        this.roleService.changeStatus(roleId, RoleStatus.ACTIVE);
    }

    @Operation(summary = "查询角色权限列表")
    @GetMapping(value = "/{roleId}/permission")
    @PreAuthorize("@rbacService.hasPermission('role:query')")
    public List<Long> listRolePermission(@PathVariable(name = "roleId") Long roleId) {
        return this.rolePermissionService.listRolePermission(roleId);
    }

    @Operation(summary = "绑定角色权限")
    @PostMapping(value = "/{roleId}/permission")
    @PreAuthorize("@rbacService.hasPermission('role:permission-bind')")
    public void createRolePermissionBind(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "roleId") Long roleId, @RequestBody List<Long> permissionIds) {
        this.rolePermissionService.create(principal.getTenantId(), roleId, permissionIds);
    }

    @Operation(summary = "解绑角色权限")
    @PutMapping(value = "/{roleId}/permission/unbind")
    @PreAuthorize("@rbacService.hasPermission('role:permission-unbind')")
    public void unbindRolePermission(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "roleId") Long roleId, @RequestBody List<Long> permissionIds) {
        this.rolePermissionService.delete(principal.getTenantId(), roleId, permissionIds);
    }

}
