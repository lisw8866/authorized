package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.permission.PermissionCreateRequest;
import com.nova.authorized.entity.dto.permission.PermissionQueryRequest;
import com.nova.authorized.entity.dto.permission.PermissionUpdateRequest;
import com.nova.authorized.entity.vo.PermissionVO;
import com.nova.authorized.enums.PermissionStatus;
import com.nova.authorized.service.PermissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Tag(name = "权限管理")
@RestController
@RequestMapping(value = "/internal/permission")
public class PermissionController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @Operation(summary = "创建权限")
    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('permission:create')")
    public void create(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid PermissionCreateRequest request) {
        this.permissionService.create(request);
    }

    @Operation(summary = "更新权限")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('permission:update')")
    public void update(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody @Valid PermissionUpdateRequest request) {
        this.permissionService.updateById(request);
    }

    @Operation(summary = "启用权限")
    @PutMapping("/{id}/enable")
    @PreAuthorize("@rbacService.hasPermission('permission:enable')")
    public void enable(@PathVariable(name = "id") Long id) {
        this.permissionService.changeStatus(id, PermissionStatus.ACTIVE);
    }

    @Operation(summary = "停用权限")
    @PutMapping("/{id}/disable")
    @PreAuthorize("@rbacService.hasPermission('permission:disable')")
    public void disable(@PathVariable(name = "id") Long id) {
        this.permissionService.changeStatus(id, PermissionStatus.DISABLE);
    }

    @Operation(summary = "分页查询权限")
    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('permission:query')")
    public IPage<PermissionVO> pageList(@AuthenticationPrincipal AuthUser principal, PermissionQueryRequest request, ApiPageParam apiPageParam) {
        return this.permissionService.pageList(principal.getTenantId(), request, apiPageParam);
    }

    @Operation(summary = "查询权限列表")
    @GetMapping(value = "/list")
    @PreAuthorize("@rbacService.hasPermission('permission:query')")
    public List<PermissionVO> list(@AuthenticationPrincipal AuthUser principal, PermissionQueryRequest request) {
        return this.permissionService.list(principal.getTenantId(), request);
    }

    @Operation(summary = "检查权限编码是否存在")
    @GetMapping(value = "/exists/code")
    @PreAuthorize("@rbacService.hasPermission('permission:query')")
    public boolean checkCodeExists(@RequestParam(name = "code") String code) {
        return this.permissionService.checkCodeExists(code);
    }

    @Operation(summary = "查询角色权限列表")
    @GetMapping(value = "/role/{roleId}/list")
    @PreAuthorize("@rbacService.hasPermission('permission:query')")
    public List<PermissionVO> list(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "roleId") Long roleId) {
        return this.permissionService.findPermissionByRoleId(principal.getTenantId(), roleId);
    }

}
