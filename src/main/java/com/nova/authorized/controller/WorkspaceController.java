package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.SecurityContext;
import com.nova.authorized.auth.TokenInfo;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.workspace.WorkspaceCreateRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceQueryRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceUpdateRequest;
import com.nova.authorized.entity.vo.WorkspaceInviteVO;
import com.nova.authorized.entity.vo.WorkspaceMemberVO;
import com.nova.authorized.entity.vo.WorkspaceVO;
import com.nova.authorized.enums.WorkspaceStatus;
import com.nova.authorized.service.WorkspaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "工作空间管理")
@RestController
@RequestMapping(value = "/workspace")
public class WorkspaceController {

    private final WorkspaceService workspaceService;
    private final SecurityContext securityContext;

    public WorkspaceController(WorkspaceService workspaceService, SecurityContext securityContext) {
        this.workspaceService = workspaceService;
        this.securityContext = securityContext;
    }

    @Operation(summary = "创建工作空间")
    @PostMapping
    public void create(@RequestBody @Valid WorkspaceCreateRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.create(principal.getTenantId(), request);
    }

    @Operation(summary = "更新工作空间")
    @PutMapping("/{id}")
    public void update(@PathVariable Long id, @RequestBody @Valid WorkspaceUpdateRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.updateById(principal.getTenantId(), id, request);
    }

    @Operation(summary = "分页查询工作空间")
    @GetMapping
    public IPage<WorkspaceVO> pageList(WorkspaceQueryRequest request, ApiPageParam apiPageParam) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.workspaceService.pageList(principal.getTenantId(), request, apiPageParam);
    }

    @Operation(summary = "列表查询工作空间")
    @GetMapping("/list")
    public List<WorkspaceVO> list(WorkspaceQueryRequest request) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.workspaceService.list(principal.getTenantId(), request);
    }

    @Operation(summary = "工作空间详情")
    @GetMapping("/{id}")
    public WorkspaceVO getDetailById(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.workspaceService.getDetailById(principal.getTenantId(), id);
    }

    @Operation(summary = "检查编码是否存在")
    @GetMapping("/exists/code")
    public boolean checkCodeExists(@RequestParam(name = "workspaceId", required = false) Long workspaceId,
                                   @RequestParam(name = "code") String code) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.workspaceService.checkCodeExists(principal.getTenantId(), workspaceId, code);
    }

    @Operation(summary = "启用工作空间")
    @PutMapping("/{id}/enable")
    public void enable(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.changeStatus(principal.getTenantId(), id, WorkspaceStatus.ACTIVE);
    }

    @Operation(summary = "禁用工作空间")
    @PutMapping("/{id}/disable")
    public void disable(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.changeStatus(principal.getTenantId(), id, WorkspaceStatus.DISABLED);
    }

    @Operation(summary = "归档工作空间")
    @PutMapping("/{id}/archive")
    public void archive(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.archive(principal.getTenantId(), id);
    }

    // ===== 邀请/加入 =====

    @Operation(summary = "邀请用户加入工作空间")
    @PostMapping("/{id}/invite")
    public void invite(@PathVariable Long id, @RequestBody List<Long> userIdList) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.invite(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "接受邀请")
    @PostMapping("/{id}/join")
    public void join(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.join(principal.getTenantId(), id, principal.getUserId());
    }

    @Operation(summary = "拒绝邀请")
    @PutMapping("/{id}/join/decline")
    public void decline(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.decline(principal.getTenantId(), id, principal.getUserId());
    }

    // ===== 成员管理 =====

    @Operation(summary = "添加工作空间成员")
    @PostMapping("/{id}/member")
    public void addMember(@PathVariable Long id, @RequestBody List<Long> userIdList) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.addMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "移除工作空间成员")
    @PutMapping("/{id}/member/remove")
    public void removeMember(@PathVariable Long id, @RequestBody List<Long> userIdList) {
        TokenInfo principal = securityContext.getCurrentUser();
        this.workspaceService.removeMember(principal.getTenantId(), id, userIdList);
    }

    @Operation(summary = "查询工作空间成员")
    @GetMapping("/{id}/member")
    public IPage<WorkspaceMemberVO> pageMemberList(@PathVariable Long id, ApiPageParam apiPageParam) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.workspaceService.pageMemberList(principal.getTenantId(), id, apiPageParam);
    }

    @Operation(summary = "查询工作空间邀请列表")
    @GetMapping("/{id}/invite")
    public List<WorkspaceInviteVO> listInvites(@PathVariable Long id) {
        TokenInfo principal = securityContext.getCurrentUser();
        return this.workspaceService.listInvites(principal.getTenantId(), id);
    }
}
