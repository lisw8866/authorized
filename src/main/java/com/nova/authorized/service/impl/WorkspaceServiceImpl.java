package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.WorkspaceConverter;
import com.nova.authorized.dao.*;
import com.nova.authorized.entity.po.*;
import com.nova.authorized.entity.dto.WorkspaceCreateRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceQueryRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceUpdateRequest;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.entity.vo.WorkspaceInviteVO;
import com.nova.authorized.entity.vo.WorkspaceMemberVO;
import com.nova.authorized.entity.vo.WorkspaceVO;
import com.nova.authorized.enums.WorkspaceStatus;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.WorkspaceService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(rollbackFor = Exception.class)
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceConverter workspaceConverter;
    private final WorkspaceDao workspaceDao;
    private final UserWorkspaceDao userWorkspaceDao;
    private final WorkspaceInviteDao workspaceInviteDao;
    private final UserRoleDao userRoleDao;
    private final RoleDao roleDao;
    private final UserTenantDao userTenantDao;

    public WorkspaceServiceImpl(WorkspaceConverter workspaceConverter,
                                 WorkspaceDao workspaceDao,
                                 UserWorkspaceDao userWorkspaceDao,
                                 WorkspaceInviteDao workspaceInviteDao,
                                 UserRoleDao userRoleDao,
                                 RoleDao roleDao,
                                 UserTenantDao userTenantDao) {
        this.workspaceConverter = workspaceConverter;
        this.workspaceDao = workspaceDao;
        this.userWorkspaceDao = userWorkspaceDao;
        this.workspaceInviteDao = workspaceInviteDao;
        this.userRoleDao = userRoleDao;
        this.roleDao = roleDao;
        this.userTenantDao = userTenantDao;
    }

    @Override
    public void create(Long tenantId, WorkspaceCreateRequest dto) {
        Workspace workspace = this.workspaceConverter.toWorkspace(tenantId, dto);
        this.workspaceDao.insert(workspace);
    }

    @Override
    public void updateById(Long tenantId, Long id, WorkspaceUpdateRequest request) {
        Workspace workspace = this.workspaceDao.selectOne(new LambdaQueryWrapper<Workspace>()
                .eq(Workspace::getTenantId, tenantId).eq(Workspace::getId, id));
        if (workspace == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "工作空间不存在");
        this.workspaceDao.update(new LambdaUpdateWrapper<Workspace>()
                .eq(Workspace::getId, id)
                .set(Workspace::getName, request.getName())
                .set(Workspace::getDescription, request.getDescription()));
    }

    @Override
    public IPage<WorkspaceVO> pageList(Long tenantId, WorkspaceQueryRequest request, ApiPageParam apiPageParam) {
        Page<WorkspaceVO> page = ApiPageAdapter.toPage(apiPageParam);
        return this.workspaceDao.pageList(tenantId, request, page);
    }

    @Override
    public List<WorkspaceVO> list(Long tenantId, WorkspaceQueryRequest request) {
        return this.workspaceDao.list(tenantId, request);
    }

    @Override
    public WorkspaceVO getDetailById(Long tenantId, Long id) {
        Workspace workspace = this.workspaceDao.selectOne(new LambdaQueryWrapper<Workspace>()
                .eq(Workspace::getTenantId, tenantId).eq(Workspace::getId, id));
        if (workspace == null) return null;
        return workspaceConverter.toVO(workspace);
    }

    @Override
    public boolean checkCodeExists(Long tenantId, Long workspaceId, String code) {
        LambdaQueryWrapper<Workspace> wrapper = new LambdaQueryWrapper<Workspace>()
                .eq(Workspace::getTenantId, tenantId).eq(Workspace::getCode, code);
        if (workspaceId != null) wrapper.ne(Workspace::getId, workspaceId);
        return this.workspaceDao.selectCount(wrapper) > 0;
    }

    @Override
    public void changeStatus(Long tenantId, Long id, WorkspaceStatus status) {
        Workspace workspace = this.workspaceDao.selectOne(new LambdaQueryWrapper<Workspace>()
                .eq(Workspace::getTenantId, tenantId).eq(Workspace::getId, id));
        if (workspace == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "工作空间不存在");
        this.workspaceDao.update(new LambdaUpdateWrapper<Workspace>()
                .eq(Workspace::getId, id).set(Workspace::getStatus, status.getCode()));
    }

    @Override
    public void archive(Long tenantId, Long id) {
        this.changeStatus(tenantId, id, WorkspaceStatus.ARCHIVED);
    }

    @Override
    public void invite(Long tenantId, Long workspaceId, List<Long> userIdList) {
        for (Long userId : userIdList) {
            Long count = this.workspaceInviteDao.selectCount(new LambdaQueryWrapper<WorkspaceInvite>()
                    .eq(WorkspaceInvite::getTenantId, tenantId)
                    .eq(WorkspaceInvite::getWorkspaceId, workspaceId)
                    .eq(WorkspaceInvite::getUserId, userId)
                    .eq(WorkspaceInvite::getStatus, 0));
            if (count > 0) {
                continue;
            }
            WorkspaceInvite invite = new WorkspaceInvite();
            invite.setTenantId(tenantId);
            invite.setWorkspaceId(workspaceId);
            invite.setUserId(userId);
            invite.setInviterId(userId);
            invite.setStatus(0);
            this.workspaceInviteDao.insert(invite);
        }
    }

    @Override
    public void join(Long tenantId, Long workspaceId, Long userId) {
        WorkspaceInvite invite = this.workspaceInviteDao.selectOne(new LambdaQueryWrapper<WorkspaceInvite>()
                .eq(WorkspaceInvite::getTenantId, tenantId)
                .eq(WorkspaceInvite::getWorkspaceId, workspaceId)
                .eq(WorkspaceInvite::getUserId, userId)
                .eq(WorkspaceInvite::getStatus, 0));
        if (invite == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "邀请不存在或已处理");
        }
        this.workspaceInviteDao.update(new LambdaUpdateWrapper<WorkspaceInvite>()
                .eq(WorkspaceInvite::getId, invite.getId())
                .set(WorkspaceInvite::getStatus, 1));
        Long count = this.userWorkspaceDao.selectCount(new LambdaQueryWrapper<UserWorkspace>()
                .eq(UserWorkspace::getTenantId, tenantId)
                .eq(UserWorkspace::getUserId, userId)
                .eq(UserWorkspace::getWorkspaceId, workspaceId));
        if (count == 0) {
            UserWorkspace userWorkspace = new UserWorkspace();
            userWorkspace.setTenantId(tenantId);
            userWorkspace.setUserId(userId);
            userWorkspace.setWorkspaceId(workspaceId);
            this.userWorkspaceDao.insert(userWorkspace);
        }
    }

    @Override
    public void decline(Long tenantId, Long workspaceId, Long userId) {
        WorkspaceInvite invite = this.workspaceInviteDao.selectOne(new LambdaQueryWrapper<WorkspaceInvite>()
                .eq(WorkspaceInvite::getTenantId, tenantId)
                .eq(WorkspaceInvite::getWorkspaceId, workspaceId)
                .eq(WorkspaceInvite::getUserId, userId)
                .eq(WorkspaceInvite::getStatus, 0));
        if (invite == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "邀请不存在或已处理");
        }
        this.workspaceInviteDao.update(new LambdaUpdateWrapper<WorkspaceInvite>()
                .eq(WorkspaceInvite::getId, invite.getId())
                .set(WorkspaceInvite::getStatus, 2));
    }

    @Override
    public void addMember(Long tenantId, Long workspaceId, List<Long> userIdList) {
        for (Long userId : userIdList) {
            Long count = this.userWorkspaceDao.selectCount(new LambdaQueryWrapper<UserWorkspace>()
                    .eq(UserWorkspace::getTenantId, tenantId)
                    .eq(UserWorkspace::getUserId, userId)
                    .eq(UserWorkspace::getWorkspaceId, workspaceId));
            if (count > 0) {
                continue;
            }
            UserWorkspace userWorkspace = new UserWorkspace();
            userWorkspace.setTenantId(tenantId);
            userWorkspace.setUserId(userId);
            userWorkspace.setWorkspaceId(workspaceId);
            this.userWorkspaceDao.insert(userWorkspace);
        }
    }

    @Override
    public void removeMember(Long tenantId, Long workspaceId, List<Long> userIdList) {
        this.userWorkspaceDao.delete(new LambdaQueryWrapper<UserWorkspace>()
                .eq(UserWorkspace::getTenantId, tenantId)
                .eq(UserWorkspace::getWorkspaceId, workspaceId)
                .in(UserWorkspace::getUserId, userIdList));
    }

    @Override
    public IPage<WorkspaceMemberVO> pageMemberList(Long tenantId, Long workspaceId, ApiPageParam apiPageParam) {
        Page<WorkspaceMemberVO> page = ApiPageAdapter.toPage(apiPageParam);
        return this.workspaceDao.pageListMemberDetail(tenantId, workspaceId, page);
    }

    @Override
    public void bindMemberRole(Long tenantId, Long workspaceId, Long userId, Long roleId) {
        Long memberCount = this.userWorkspaceDao.selectCount(new LambdaQueryWrapper<UserWorkspace>()
                .eq(UserWorkspace::getTenantId, tenantId)
                .eq(UserWorkspace::getUserId, userId)
                .eq(UserWorkspace::getWorkspaceId, workspaceId));
        if (memberCount == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "用户不是工作空间成员");
        }
        Long roleCount = this.userRoleDao.selectCount(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getTenantId, tenantId)
                .eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, roleId));
        if (roleCount > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "角色绑定已存在");
        }
        UserRole userRole = new UserRole();
        userRole.setTenantId(tenantId);
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        this.userRoleDao.insert(userRole);
    }

    @Override
    public void unbindMemberRole(Long tenantId, Long workspaceId, Long userId, Long roleId) {
        this.userRoleDao.delete(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getTenantId, tenantId)
                .eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, roleId));
    }

    @Override
    public List<RoleVO> getMemberRoles(Long tenantId, Long workspaceId, Long userId) {
        Long memberCount = this.userWorkspaceDao.selectCount(new LambdaQueryWrapper<UserWorkspace>()
                .eq(UserWorkspace::getTenantId, tenantId)
                .eq(UserWorkspace::getUserId, userId)
                .eq(UserWorkspace::getWorkspaceId, workspaceId));
        if (memberCount == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "用户不是工作空间成员");
        }
        return this.roleDao.listByUserId(tenantId, userId);
    }

    @Override
    public List<WorkspaceInviteVO> listInvites(Long tenantId, Long workspaceId) {
        List<WorkspaceInvite> invites = this.workspaceInviteDao.selectList(new LambdaQueryWrapper<WorkspaceInvite>()
                .eq(WorkspaceInvite::getTenantId, tenantId)
                .eq(WorkspaceInvite::getWorkspaceId, workspaceId)
                .orderByDesc(WorkspaceInvite::getCreatedAt));
        List<WorkspaceInviteVO> result = new ArrayList<>();
        for (WorkspaceInvite invite : invites) {
            WorkspaceInviteVO vo = new WorkspaceInviteVO();
            vo.setId(invite.getId());
            vo.setUserId(invite.getUserId());
            vo.setInviterId(invite.getInviterId());
            vo.setStatus(invite.getStatus());
            vo.setCreatedAt(invite.getCreatedAt());
            UserTenant userTenant = this.userTenantDao.selectOne(new LambdaQueryWrapper<UserTenant>()
                    .eq(UserTenant::getTenantId, tenantId)
                    .eq(UserTenant::getUserId, invite.getUserId()));
            vo.setUsername(userTenant != null ? userTenant.getUsername() : null);
            result.add(vo);
        }
        return result;
    }
}
