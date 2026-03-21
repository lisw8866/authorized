package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.tenant.TenantQueryRequest;
import com.nova.authorized.entity.dto.tenant.TenantRegisterRequest;
import com.nova.authorized.entity.dto.tenant.TenantUpdateRequest;
import com.nova.authorized.entity.vo.TenantVO;
import com.nova.authorized.enums.TenantStatus;
import com.nova.authorized.service.RegisterService;
import com.nova.authorized.service.TenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;


@Tag(name = "租户管理")
@RestController
@RequestMapping(value = "/internal/tenant")
@Slf4j
public class TenantController {

    private final TenantService tenantService;
    private final RegisterService registerService;

    public TenantController(TenantService tenantService, RegisterService registerService) {
        this.tenantService = tenantService;
        this.registerService = registerService;
    }

    @Operation(summary = "创建租户")
    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('tenant:create')")
    public void create(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid TenantRegisterRequest request) {
        this.registerService.register(request);
    }

    @Operation(summary = "更新租户")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('tenant:update')")
    public void update(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody @Valid TenantUpdateRequest request) {
        this.tenantService.updateById(request);
    }

    @Operation(summary = "停用租户")
    @PutMapping(value = "/{id}/disable")
    @PreAuthorize("@rbacService.hasPermission('tenant:disable')")
    public void forbidden(@PathVariable(name = "id") Long id) {
        this.tenantService.changeStatus(id, TenantStatus.DISABLE);
    }

    @Operation(summary = "启用租户")
    @PutMapping(value = "/{id}/enable")
    @PreAuthorize("@rbacService.hasPermission('tenant:enable')")
    public void enable(@PathVariable(name = "id") Long id) {
        this.tenantService.changeStatus(id, TenantStatus.ACTIVE);
    }

    @Operation(summary = "分页查询租户")
    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('tenant:query')")
    public IPage<TenantVO> pageList(TenantQueryRequest request, ApiPageParam apiPageParam) {
        return this.tenantService.pageList(request, apiPageParam);
    }

    @Operation(summary = "查询租户详情")
    @GetMapping(value = "/{id}")
    @PreAuthorize("@rbacService.hasPermission('tenant:query')")
    public TenantVO getTenantById(@PathVariable(name = "id") Long id) {
        return this.tenantService.getTenantById(id);
    }

    @Operation(summary = "检查租户编码是否存在")
    @GetMapping("/exists/code")
    @PreAuthorize("@rbacService.hasPermission('tenant:query')")
    public boolean checkCodeExists(@RequestParam(name = "tenantId", required = false) Long tenantId, @RequestParam(name = "code") String code) {
        return this.tenantService.checkCodeExists(tenantId, code);
    }

}
