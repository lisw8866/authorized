package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.member.MemberCreateRequest;
import com.nova.authorized.entity.dto.member.MemberUpdateRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantQueryRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantUpdateRequest;
import com.nova.authorized.entity.po.UserRole;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.enums.UserTenantStatus;
import com.nova.authorized.service.UserRoleService;
import com.nova.authorized.service.UserTenantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@Tag(name = "租户成员管理")
@RestController
@RequestMapping(value = "/member")
public class MemberController {

    private final UserTenantService userTenantService;

    private final UserRoleService userRoleService;

    public MemberController(UserTenantService userTenantService, UserRoleService userRoleService) {
        this.userTenantService = userTenantService;
        this.userRoleService = userRoleService;
    }

    @Operation(summary = "分页查询成员")
    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('member:query')")
    public IPage<TenantUserDetailVO> pageList(@AuthenticationPrincipal AuthUser principal, UserTenantQueryRequest request, ApiPageParam apiPageParam) {
        request.setTenantId(principal.getTenantId());
        return this.userTenantService.pageDetailList(request, apiPageParam);
    }

    @Operation(summary = "查询成员详情")
    @GetMapping(value = "/{userId}")
    @PreAuthorize("@rbacService.hasPermission('member:query')")
    public TenantUserDetailVO getDetailById(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId) {
        return this.userTenantService.getDetailById(principal.getTenantId(), userId);
    }

    @Operation(summary = "创建成员")
    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('member:create')")
    public void create(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid MemberCreateRequest request) {
        UserTenantCreateRequest createRequest = new UserTenantCreateRequest();
        createRequest.setUsername(request.getUsername());
        this.userTenantService.create(principal.getTenantId(), request.getUserId(), createRequest);
        if (request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            this.userRoleService.create(principal.getTenantId(), request.getUserId(), request.getRoleIds());
        }
    }

    @Operation(summary = "更新成员")
    @PutMapping(value = "/{userId}")
    @PreAuthorize("@rbacService.hasPermission('member:update')")
    public void update(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId, @RequestBody @Valid MemberUpdateRequest request) {
        UserTenantUpdateRequest updateRequest = new UserTenantUpdateRequest();
        updateRequest.setUsername(request.getUsername());
        this.userTenantService.update(principal.getTenantId(), userId, updateRequest);
    }

    @Operation(summary = "停用成员")
    @PutMapping(value = "/{userId}/disable")
    @PreAuthorize("@rbacService.hasPermission('member:disable')")
    public void disable(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId) {
        this.userTenantService.changeStatus(principal.getTenantId(), userId, UserTenantStatus.DISABLED);
    }

    @Operation(summary = "启用成员")
    @PutMapping(value = "/{userId}/enable")
    @PreAuthorize("@rbacService.hasPermission('member:enable')")
    public void enable(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId) {
        this.userTenantService.changeStatus(principal.getTenantId(), userId, UserTenantStatus.ACTIVE);
    }

    @Operation(summary = "解锁成员")
    @PutMapping(value = "/{userId}/unlock")
    @PreAuthorize("@rbacService.hasPermission('member:enable')")
    public void unlock(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId) {
        this.userTenantService.changeStatus(principal.getTenantId(), userId, UserTenantStatus.ACTIVE);
    }

    @Operation(summary = "查询成员角色")
    @GetMapping(value = "/{userId}/role")
    @PreAuthorize("@rbacService.hasPermission('member:role-query')")
    public List<UserRole> listUserRoleBind(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId) {
        return this.userRoleService.list(principal.getTenantId(), userId);
    }

    @Operation(summary = "绑定成员角色")
    @PostMapping(value = "/{userId}/role")
    @PreAuthorize("@rbacService.hasPermission('member:role-bind')")
    public void bindUserRole(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId, @RequestBody List<Long> roleIds) {
        this.userRoleService.create(principal.getTenantId(), userId, roleIds);
    }

    @Operation(summary = "解绑成员角色")
    @PutMapping(value = "/{userId}/role/unbind")
    @PreAuthorize("@rbacService.hasPermission('member:role-unbind')")
    public void unbindUserRole(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId, @RequestBody List<Long> roleIds) {
        this.userRoleService.delete(principal.getTenantId(), userId, roleIds);
    }

    @Operation(summary = "检查用户名是否存在")
    @GetMapping("/exists/username")
    @PreAuthorize("@rbacService.hasPermission('member:query')")
    public boolean checkUsernameExists(@AuthenticationPrincipal AuthUser principal, @RequestParam(name = "username") String username) {
        return this.userTenantService.existsByUsername(principal.getTenantId(), username);
    }

}
