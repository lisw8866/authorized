package com.nova.authorized.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthUser;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.member.MemberCreateRequest;
import com.nova.authorized.entity.dto.member.MemberUpdateRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantQueryRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantUpdateRequest;
import com.nova.authorized.entity.dto.user.UserRegisterRequest;
import com.nova.authorized.entity.po.UserRole;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.entity.vo.DeptVO;
import com.nova.authorized.entity.vo.WorkspaceVO;
import com.nova.authorized.enums.UserTenantStatus;
import com.nova.authorized.service.RegisterService;
import com.nova.authorized.service.UserRoleService;
import com.nova.authorized.service.UserTenantService;
import com.nova.authorized.dao.DeptDao;
import com.nova.authorized.dao.UserDeptDao;
import com.nova.authorized.dao.WorkspaceDao;
import com.nova.authorized.dao.UserWorkspaceDao;
import com.nova.authorized.entity.po.UserDept;
import com.nova.authorized.entity.po.UserWorkspace;
import com.nova.authorized.converter.DeptConverter;
import com.nova.authorized.converter.WorkspaceConverter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
    private final RegisterService registerService;
    private final DeptDao deptDao;
    private final UserDeptDao userDeptDao;
    private final DeptConverter deptConverter;
    private final WorkspaceDao workspaceDao;
    private final UserWorkspaceDao userWorkspaceDao;
    private final WorkspaceConverter workspaceConverter;

    public MemberController(UserTenantService userTenantService, UserRoleService userRoleService,
                             RegisterService registerService, DeptDao deptDao, UserDeptDao userDeptDao,
                             DeptConverter deptConverter, WorkspaceDao workspaceDao,
                             UserWorkspaceDao userWorkspaceDao, WorkspaceConverter workspaceConverter) {
        this.userTenantService = userTenantService;
        this.userRoleService = userRoleService;
        this.registerService = registerService;
        this.deptDao = deptDao;
        this.userDeptDao = userDeptDao;
        this.deptConverter = deptConverter;
        this.workspaceDao = workspaceDao;
        this.userWorkspaceDao = userWorkspaceDao;
        this.workspaceConverter = workspaceConverter;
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

    @Operation(summary = "查询成员所属部门")
    @GetMapping(value = "/{userId}/dept")
    @PreAuthorize("@rbacService.hasPermission('member:query')")
    public List<DeptVO> listMemberDept(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId) {
        List<UserDept> userDepts = this.userDeptDao.selectList(new LambdaQueryWrapper<UserDept>()
                .eq(UserDept::getTenantId, principal.getTenantId())
                .eq(UserDept::getUserId, userId));
        return userDepts.stream()
                .map(ud -> this.deptDao.selectById(ud.getDeptId()))
                .filter(d -> d != null)
                .map(this.deptConverter::toVO)
                .toList();
    }

    @Operation(summary = "查询成员所属工作空间")
    @GetMapping(value = "/{userId}/workspace")
    @PreAuthorize("@rbacService.hasPermission('member:query')")
    public List<WorkspaceVO> listMemberWorkspace(@AuthenticationPrincipal AuthUser principal, @PathVariable(name = "userId") Long userId) {
        List<UserWorkspace> userWorkspaces = this.userWorkspaceDao.selectList(new LambdaQueryWrapper<UserWorkspace>()
                .eq(UserWorkspace::getTenantId, principal.getTenantId())
                .eq(UserWorkspace::getUserId, userId));
        return userWorkspaces.stream()
                .map(uw -> this.workspaceDao.selectById(uw.getWorkspaceId()))
                .filter(w -> w != null)
                .map(this.workspaceConverter::toVO)
                .toList();
    }

}
