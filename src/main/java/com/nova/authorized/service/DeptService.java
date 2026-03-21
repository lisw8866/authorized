package com.nova.authorized.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.dept.DeptCreateRequest;
import com.nova.authorized.entity.dto.dept.DeptQueryRequest;
import com.nova.authorized.entity.dto.dept.DeptUpdateRequest;
import com.nova.authorized.entity.dto.dept.DeptUserQueryRequest;
import com.nova.authorized.entity.vo.DeptUserDetailVO;
import com.nova.authorized.entity.vo.DeptVO;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.DeptStatus;

import java.util.List;

public interface DeptService {

    Long create(Long tenantId, DeptCreateRequest request);

    void update(Long tenantId, Long id, DeptUpdateRequest request);

    void delete(Long id);

    List<DeptVO> list(DeptQueryRequest request);

    IPage<DeptUserDetailVO> pageListUser(DeptUserQueryRequest request, ApiPageParam apiPageParam);

    IPage<DeptVO> pageList(Long tenantId, DeptQueryRequest request, ApiPageParam apiPageParam);

    DeptVO getDetailById(Long tenantId, Long id);

    List<DeptVO> treeList(Long tenantId);

    boolean checkCodeExists(Long tenantId, Long deptId, String code);

    void changeStatus(Long tenantId, Long id, DeptStatus status);

    void addMember(Long tenantId, Long deptId, List<Long> userIdList);

    void removeMember(Long tenantId, Long deptId, List<Long> userIdList);

    IPage<DeptUserDetailVO> pageMemberList(Long tenantId, Long deptId, DeptUserQueryRequest request, ApiPageParam apiPageParam);

    void bindMemberRole(Long tenantId, Long deptId, Long userId, Long roleId);

    void unbindMemberRole(Long tenantId, Long deptId, Long userId, Long roleId);

    List<RoleVO> getMemberRoles(Long tenantId, Long deptId, Long userId);

}
