package com.nova.authorized.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.WorkspaceCreateRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceUpdateRequest;
import com.nova.authorized.entity.dto.workspace.WorkspaceQueryRequest;
import com.nova.authorized.entity.vo.WorkspaceVO;
import com.nova.authorized.entity.vo.WorkspaceMemberVO;
import com.nova.authorized.entity.vo.WorkspaceInviteVO;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.WorkspaceStatus;

import java.util.List;

public interface WorkspaceService {
    void create(Long tenantId, WorkspaceCreateRequest request);
    void updateById(Long tenantId, Long id, WorkspaceUpdateRequest request);
    IPage<WorkspaceVO> pageList(Long tenantId, WorkspaceQueryRequest request, ApiPageParam apiPageParam);
    List<WorkspaceVO> list(Long tenantId, WorkspaceQueryRequest request);
    WorkspaceVO getDetailById(Long tenantId, Long id);
    boolean checkCodeExists(Long tenantId, Long workspaceId, String code);
    void changeStatus(Long tenantId, Long id, WorkspaceStatus status);
    void archive(Long tenantId, Long id);
    void invite(Long tenantId, Long workspaceId, List<Long> userIdList);
    void join(Long tenantId, Long workspaceId, Long userId);
    void decline(Long tenantId, Long workspaceId, Long userId);
    void addMember(Long tenantId, Long workspaceId, List<Long> userIdList);
    void removeMember(Long tenantId, Long workspaceId, List<Long> userIdList);
    IPage<WorkspaceMemberVO> pageMemberList(Long tenantId, Long workspaceId, ApiPageParam apiPageParam);
    void bindMemberRole(Long tenantId, Long workspaceId, Long userId, Long roleId);
    void unbindMemberRole(Long tenantId, Long workspaceId, Long userId, Long roleId);
    List<RoleVO> getMemberRoles(Long tenantId, Long workspaceId, Long userId);
    List<WorkspaceInviteVO> listInvites(Long tenantId, Long workspaceId);
}
