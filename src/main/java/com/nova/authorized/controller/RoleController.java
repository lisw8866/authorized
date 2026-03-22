package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.SecurityContext;
import com.nova.authorized.auth.TokenInfo;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Tag(name = "角色管理")
@RestController
@RequestMapping(value = "/role")
public class RoleController {

    private final RoleService roleService;
    private final RolePermissionService rolePermissionService;
    private final SecurityContext securityContext;

    public RoleController(RoleService roleService, RolePermissionService rolePermissionService, SecurityContext securityContext) {
        this.roleService = roleService;
        this.rolePermissionService = rolePermissionService;
        this.securityContext = securityContext;
    }

    @Operation(summary = "创建角色")
    @PostMapping
    public void create(@RequestBody @Valid RoleCreateRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.roleService.create(principal.getTenantId(), request);
    }

    @Operation(summary = "更新角色")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody @Valid RoleUpdateRequest dto) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.roleService.updateById(principal.getTenantId(), dto);
    }

    @Operation(summary = "分页查询角色")
    @GetMapping
    public IPage<RoleVO> pageList(RoleQueryRequest request, ApiPageParam apiPageParam) {
        TokenInfo principal = securityContext.getCurrentUser();
        request.setTenantId(principal.getTenantId());
        return this.roleService.pageList(request, apiPageParam);
    }

    @Operation(summary = "查询角色列表")
    @GetMapping(value = "/list")
    public List<RoleVO> list(RoleQueryRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        request.setTenantId(principal.getTenantId());
        return this.roleService.list(request);
    }

    @Operation(summary = "检查角色编码是否存在")
    @GetMapping("/exists/code")
    public boolean checkCodeExists(@RequestParam(name = "roleId", required = false) Long roleId, @RequestParam(name = "code") String code) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.roleService.checkCodeExists(roleId, principal.getTenantId(), code);
    }

    @Operation(summary = "停用角色")
    @PutMapping(value = "/{roleId}/disable")
    public void disable(@PathVariable(name = "roleId") Long roleId) {
        this.roleService.changeStatus(roleId, RoleStatus.DISABLE);
    }

    @Operation(summary = "启用角色")
    @PutMapping(value = "/{roleId}/enable")
    public void enable(@PathVariable(name = "roleId") Long roleId) {
        this.roleService.changeStatus(roleId, RoleStatus.ACTIVE);
    }

    @Operation(summary = "查询角色权限列表")
    @GetMapping(value = "/{roleId}/permission")
    public List<Long> listRolePermission(@PathVariable(name = "roleId") Long roleId) {
        return this.rolePermissionService.listRolePermission(roleId);
    }

    @Operation(summary = "绑定角色权限")
    @PostMapping(value = "/{roleId}/permission")
    public void createRolePermissionBind(@PathVariable(name = "roleId") Long roleId, @RequestBody List<Long> permissionIds) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.rolePermissionService.create(principal.getTenantId(), roleId, permissionIds);
    }

    @Operation(summary = "解绑角色权限")
    @PutMapping(value = "/{roleId}/permission/unbind")
    public void unbindRolePermission(@PathVariable(name = "roleId") Long roleId, @RequestBody List<Long> permissionIds) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.rolePermissionService.delete(principal.getTenantId(), roleId, permissionIds);
    }

}
