package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.WorkspaceCreateRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceQueryRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceUpdateRequest;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.entity.vo.WorkspaceInviteVO;
import com.nova.authorized.entity.vo.WorkspaceMemberVO;
import com.nova.authorized.entity.vo.WorkspaceVO;
import com.nova.authorized.enums.WorkspaceStatus;
import com.nova.authorized.service.WorkspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "工作空间管理")
@RestController
@RequestMapping(value = "/workspace")
public class WorkspaceController {

    private final WorkspaceService workspaceService;

    public WorkspaceController(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Operation(summary = "创建工作空间")
    @PostMapping
    @PreAuthorize("@rbacService.hasPermission('workspace:create')")
    public void create(@AuthenticationPrincipal AuthUser principal, @RequestBody @Valid WorkspaceCreateRequest request) {
        this.workspaceService.create(principal.getTenantId(), request);
    }

    @Operation(summary = "更新工作空间")
    @PutMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('workspace:update')")
    public void update(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody @Valid WorkspaceUpdateRequest request) {
        this.workspaceService.updateById(principal.getTenantId(), id, request);
    }

    @Operation(summary = "分页查询工作空间")
    @GetMapping
    @PreAuthorize("@rbacService.hasPermission('workspace:query')")
    public IPage<WorkspaceVO> pageList(@AuthenticationPrincipal AuthUser principal, WorkspaceQueryRequest request, ApiPageParam apiPageParam) {
        return this.workspaceService.pageList(principal.getTenantId(), request, apiPageParam);
    }

    @Operation(summary = "列表查询工作空间")
    @GetMapping("/list")
    @PreAuthorize("@rbacService.hasPermission('workspace:query')")
    public List<WorkspaceVO> list(@AuthenticationPrincipal AuthUser principal, WorkspaceQueryRequest request) {
        return this.workspaceService.list(principal.getTenantId(), request);
    }

    @Operation(summary = "工作空间详情")
    @GetMapping("/{id}")
    @PreAuthorize("@rbacService.hasPermission('workspace:query')")
    public WorkspaceVO getDetailById(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        return this.workspaceService.getDetailById(principal.getTenantId(), id);
    }

    @Operation(summary = "检查编码是否存在")
    @GetMapping("/exists/code")
    @PreAuthorize("@rbacService.hasPermission('workspace:query')")
    public boolean checkCodeExists(@AuthenticationPrincipal AuthUser principal,
                                   @RequestParam(name = "workspaceId", required = false) Long workspaceId,
                                   @RequestParam(name = "code") String code) {
        return this.workspaceService.checkCodeExists(principal.getTenantId(), workspaceId, code);
    }

    @Operation(summary = "启用工作空间")
    @PutMapping("/{id}/enable")
    @PreAuthorize("@rbacService.hasPermission('workspace:enable')")
    public void enable(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        this.workspaceService.changeStatus(principal.getTenantId(), id, WorkspaceStatus.ACTIVE);
    }

    @Operation(summary = "禁用工作空间")
    @PutMapping("/{id}/disable")
    @PreAuthorize("@rbacService.hasPermission('workspace:disable')")
    public void disable(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        this.workspaceService.changeStatus(principal.getTenantId(), id, WorkspaceStatus.DISABLED);
    }

    @Operation(summary = "归档工作空间")
    @PutMapping("/{id}/archive")
    @PreAuthorize("@rbacService.hasPermission('workspace:archive')")
    public void archive(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        this.workspaceService.archive(principal.getTenantId(), id);
    }

    // ===== 邀请/加入 =====

    @Operation(summary = "邀请用户加入工作空间")
    @PostMapping("/{id}/invite")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:add')")
    public void invite(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody List<Long> userIdList) {
        this.workspaceService.invite(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "接受邀请")
    @PostMapping("/{id}/join")
    public void join(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        this.workspaceService.join(principal.getTenantId(), id, principal.getUserId());
    }

    @Operation(summary = "拒绝邀请")
    @PutMapping("/{id}/join/decline")
    public void decline(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        this.workspaceService.decline(principal.getTenantId(), id, principal.getUserId());
    }

    // ===== 成员管理 =====

    @Operation(summary = "添加工作空间成员")
    @PostMapping("/{id}/member")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:add')")
    public void addMember(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody List<Long> userIdList) {
        this.workspaceService.addMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "移除工作空间成员")
    @PutMapping("/{id}/member/remove")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:remove')")
    public void removeMember(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, @RequestBody List<Long> userIdList) {
        this.workspaceService.removeMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "查询工作空间成员")
    @GetMapping("/{id}/member")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:query')")
    public IPage<WorkspaceMemberVO> pageMemberList(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id, ApiPageParam apiPageParam) {
        return this.workspaceService.pageMemberList(principal.getTenantId(), id, apiPageParam);
    }

    @Operation(summary = "绑定成员角色")
    @PostMapping("/{id}/member/{userId}/role")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:role-bind')")
    public void bindMemberRole(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id,
                               @PathVariable Long userId, @RequestBody Long roleId) {
        this.workspaceService.bindMemberRole(principal.getTenantId(), id, userId, roleId);
    }

    @Operation(summary = "解绑成员角色")
    @PutMapping("/{id}/member/{userId}/role/unbind")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:role-unbind')")
    public void unbindMemberRole(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id,
                                 @PathVariable Long userId, @RequestBody Long roleId) {
        this.workspaceService.unbindMemberRole(principal.getTenantId(), id, userId, roleId);
    }

    @Operation(summary = "查询成员角色")
    @GetMapping("/{id}/member/{userId}/role")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:query')")
    public List<RoleVO> getMemberRoles(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id,
                                       @PathVariable Long userId) {
        return this.workspaceService.getMemberRoles(principal.getTenantId(), id, userId);
    }

    @Operation(summary = "查询工作空间邀请列表")
    @GetMapping("/{id}/invite")
    @PreAuthorize("@rbacService.hasPermission('workspace-member:query')")
    public List<WorkspaceInviteVO> listInvites(@AuthenticationPrincipal AuthUser principal, @PathVariable Long id) {
        return this.workspaceService.listInvites(principal.getTenantId(), id);
    }
}
