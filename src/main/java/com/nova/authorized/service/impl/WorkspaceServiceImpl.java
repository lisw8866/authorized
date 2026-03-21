package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.WorkspaceConverter;
import com.nova.authorized.dao.WorkspaceDao;
import com.nova.authorized.entity.dto.WorkspaceCreateRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceQueryRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceUpdateRequest;
import com.nova.authorized.entity.po.Workspace;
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

import java.util.List;

@Service
@Transactional(rollbackFor = Exception.class)
public class WorkspaceServiceImpl implements WorkspaceService {

    private final WorkspaceConverter workspaceConverter;

    private final WorkspaceDao workspaceDao;

    public WorkspaceServiceImpl(WorkspaceConverter workspaceConverter, WorkspaceDao workspaceDao) {
        this.workspaceConverter = workspaceConverter;
        this.workspaceDao = workspaceDao;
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
        // TODO: implement paginated workspace query
        return null;
    }

    @Override
    public List<WorkspaceVO> list(Long tenantId, WorkspaceQueryRequest request) {
        // TODO: implement workspace list query
        List<Workspace> workspaces = this.workspaceDao.selectList(new LambdaQueryWrapper<Workspace>()
                .eq(Workspace::getTenantId, tenantId));
        return workspaceConverter.toVOList(workspaces);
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
        // TODO: implement invite
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public void join(Long tenantId, Long workspaceId, Long userId) {
        // TODO: implement join
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public void decline(Long tenantId, Long workspaceId, Long userId) {
        // TODO: implement decline
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public void addMember(Long tenantId, Long workspaceId, List<Long> userIdList) {
        // TODO: implement add member
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public void removeMember(Long tenantId, Long workspaceId, List<Long> userIdList) {
        // TODO: implement remove member
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public IPage<WorkspaceMemberVO> pageMemberList(Long tenantId, Long workspaceId, ApiPageParam apiPageParam) {
        // TODO: implement paginated member list
        return null;
    }

    @Override
    public void bindMemberRole(Long tenantId, Long workspaceId, Long userId, Long roleId) {
        // TODO: implement bind role
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public void unbindMemberRole(Long tenantId, Long workspaceId, Long userId, Long roleId) {
        // TODO: implement unbind role
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public List<RoleVO> getMemberRoles(Long tenantId, Long workspaceId, Long userId) {
        // TODO: implement get member roles
        return List.of();
    }

    @Override
    public List<WorkspaceInviteVO> listInvites(Long tenantId, Long workspaceId) {
        // TODO: implement list invites
        return List.of();
    }
}
