package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.dept.DeptCreateRequest;
import com.nova.authorized.entity.dto.dept.DeptQueryRequest;
import com.nova.authorized.entity.dto.dept.DeptUpdateRequest;
import com.nova.authorized.entity.dto.dept.DeptUserQueryRequest;
import com.nova.authorized.entity.vo.DeptUserDetailVO;
import com.nova.authorized.entity.vo.DeptVO;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.DeptStatus;
import com.nova.authorized.service.DeptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "部门管理")
@RestController
@RequestMapping(value = "/dept")
public class DeptController {

    private final DeptService deptService;

    public DeptController(DeptService deptService) {
        this.deptService = deptService;
    }

    @Operation(summary = "创建部门")
    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('dept:create')")
    public void create(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid DeptCreateRequest request) {
        this.deptService.create(principal.getTenantId(), request);
    }

    @Operation(summary = "更新部门")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('dept:update')")
    public void update(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody @Valid DeptUpdateRequest request) {
        this.deptService.update(principal.getTenantId(), id, request);
    }

    @Operation(summary = "分页查询部门")
    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('dept:query')")
    public IPage<DeptVO> pageList(@AuthenticationPrincipal AuthUser principal, DeptQueryRequest request, ApiPageParam apiPageParam) {
        return this.deptService.pageList(principal.getTenantId(), request, apiPageParam);
    }

    @Operation(summary = "树形查询部门")
    @GetMapping("/tree")
    @PreAuthorize("@rbacService.hasPermission('dept:query')")
    public List<DeptVO> treeList(@AuthenticationPrincipal AuthUser principal) {
        return this.deptService.treeList(principal.getTenantId());
    }

    @Operation(summary = "部门详情")
    @GetMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('dept:query')")
    public DeptVO getDetailById(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        return this.deptService.getDetailById(principal.getTenantId(), id);
    }

    @Operation(summary = "检查部门编码是否存在")
    @GetMapping("/exists/code")
    @PreAuthorize("@rbacService.hasPermission('dept:query')")
    public boolean checkCodeExists(@AuthenticationPrincipal AuthUser principal,
                                   @RequestParam(name = "deptId", required = false) Long deptId,
                                   @RequestParam(name = "code") String code) {
        return this.deptService.checkCodeExists(principal.getTenantId(), deptId, code);
    }

    @Operation(summary = "启用部门")
    @PutMapping("/{id}/enable")
    @PreAuthorize("@rbacService.hasPermission('dept:enable')")
    public void enable(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        this.deptService.changeStatus(principal.getTenantId(), id, DeptStatus.ACTIVE);
    }

    @Operation(summary = "禁用部门")
    @PutMapping("/{id}/disable")
    @PreAuthorize("@rbacService.hasPermission('dept:disable')")
    public void disable(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        this.deptService.changeStatus(principal.getTenantId(), id, DeptStatus.DISABLED);
    }

    // ===== 部门成员管理 =====

    @Operation(summary = "添加部门成员")
    @PostMapping("/{id}/member")
    @PreAuthorize("@rbacService.hasPermission('dept-member:add')")
    public void addMember(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody List<Long> userIdList) {
        this.deptService.addMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "移除部门成员")
    @PutMapping("/{id}/member/remove")
    @PreAuthorize("@rbacService.hasPermission('dept-member:remove')")
    public void removeMember(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody List<Long> userIdList) {
        this.deptService.removeMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "查询部门成员")
    @GetMapping("/{id}/member")
    @PreAuthorize("@rbacService.hasPermission('dept-member:query')")
    public IPage<DeptUserDetailVO> pageMemberList(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id,
                                                   DeptUserQueryRequest request, ApiPageParam apiPageParam) {
        return this.deptService.pageMemberList(principal.getTenantId(), id, request, apiPageParam);
    }

    @Operation(summary = "绑定部门成员角色")
    @PostMapping("/{id}/member/{userId}/role")
    @PreAuthorize("@rbacService.hasPermission('dept-member:role-bind')")
    public void bindMemberRole(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id,
                               @PathVariable Long userId, @RequestBody Long roleId) {
        this.deptService.bindMemberRole(principal.getTenantId(), id, userId, roleId);
    }

    @Operation(summary = "解绑部门成员角色")
    @PutMapping("/{id}/member/{userId}/role/unbind")
    @PreAuthorize("@rbacService.hasPermission('dept-member:role-unbind')")
    public void unbindMemberRole(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id,
                                 @PathVariable Long userId, @RequestBody Long roleId) {
        this.deptService.unbindMemberRole(principal.getTenantId(), id, userId, roleId);
    }

    @Operation(summary = "查询部门成员角色")
    @GetMapping("/{id}/member/{userId}/role")
    @PreAuthorize("@rbacService.hasPermission('dept-member:query')")
    public List<RoleVO> getMemberRoles(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id,
                                       @PathVariable Long userId) {
        return this.deptService.getMemberRoles(principal.getTenantId(), id, userId);
    }
}
