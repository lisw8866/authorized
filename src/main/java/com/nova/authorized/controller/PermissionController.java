package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.SecurityContext;
import com.nova.authorized.auth.TokenInfo;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Tag(name = "权限管理")
@RestController
@RequestMapping(value = "/internal/permission")
public class PermissionController {

    private final PermissionService permissionService;
    private final SecurityContext securityContext;

    public PermissionController(PermissionService permissionService, SecurityContext securityContext) {
        this.permissionService = permissionService;
        this.securityContext = securityContext;
    }

    @Operation(summary = "创建权限")
    @PostMapping
    public void create(@RequestBody @Valid PermissionCreateRequest request) {
        this.permissionService.create(request);
    }

    @Operation(summary = "更新权限")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody @Valid PermissionUpdateRequest request) {
        this.permissionService.updateById(request);
    }

    @Operation(summary = "启用权限")
    @PutMapping("/{id}/enable")
    public void enable(@PathVariable(name = "id") Long id) {
        this.permissionService.changeStatus(id, PermissionStatus.ACTIVE);
    }

    @Operation(summary = "停用权限")
    @PutMapping("/{id}/disable")
    public void disable(@PathVariable(name = "id") Long id) {
        this.permissionService.changeStatus(id, PermissionStatus.DISABLE);
    }

    @Operation(summary = "分页查询权限")
    @GetMapping
    public IPage<PermissionVO> pageList(PermissionQueryRequest request, ApiPageParam apiPageParam) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.permissionService.pageList(principal.getTenantId(), request, apiPageParam);
    }

    @Operation(summary = "查询权限列表")
    @GetMapping(value = "/list")
    public List<PermissionVO> list(PermissionQueryRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.permissionService.list(principal.getTenantId(), request);
    }

    @Operation(summary = "检查权限编码是否存在")
    @GetMapping(value = "/exists/code")
    public boolean checkCodeExists(@RequestParam(name = "code") String code) {
        return this.permissionService.checkCodeExists(code);
    }

    @Operation(summary = "查询角色权限列表")
    @GetMapping(value = "/role/{roleId}/list")
    public List<PermissionVO> list(@PathVariable(name = "roleId") Long roleId) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.permissionService.findPermissionByRoleId(principal.getTenantId(), roleId);
    }

}
