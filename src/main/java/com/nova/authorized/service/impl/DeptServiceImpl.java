package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.DeptConverter;
import com.nova.authorized.dao.DeptDao;
import com.nova.authorized.dao.RoleDao;
import com.nova.authorized.dao.UserDeptDao;
import com.nova.authorized.dao.UserRoleDao;
import com.nova.authorized.entity.dto.dept.DeptCreateRequest;
import com.nova.authorized.entity.dto.dept.DeptQueryRequest;
import com.nova.authorized.entity.dto.dept.DeptUpdateRequest;
import com.nova.authorized.entity.dto.dept.DeptUserQueryRequest;
import com.nova.authorized.entity.po.Dept;
import com.nova.authorized.entity.po.UserDept;
import com.nova.authorized.entity.po.UserRole;
import com.nova.authorized.entity.vo.DeptUserDetailVO;
import com.nova.authorized.entity.vo.DeptVO;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.DeptStatus;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.DeptService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeptServiceImpl implements DeptService {

    private final DeptDao deptDao;
    private final DeptConverter deptConverter;
    private final UserDeptDao userDeptDao;
    private final UserRoleDao userRoleDao;
    private final RoleDao roleDao;

    public DeptServiceImpl(DeptDao deptDao, DeptConverter deptConverter,
                           UserDeptDao userDeptDao, UserRoleDao userRoleDao, RoleDao roleDao) {
        this.deptDao = deptDao;
        this.deptConverter = deptConverter;
        this.userDeptDao = userDeptDao;
        this.userRoleDao = userRoleDao;
        this.roleDao = roleDao;
    }

    @Override
    public Long create(Long tenantId, DeptCreateRequest request) {
        Dept dept = this.deptConverter.toDept(request);
        // 父部门
        Dept parentDept = null;
        if (request.getParentId() != null) {
            parentDept = this.deptDao.selectById(request.getParentId());
            if (parentDept == null) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "父部门不存在");
            }
        }
        dept.setTenantId(tenantId);
        this.deptDao.insert(dept);
        return dept.getId();
    }

    @Override
    public void update(Long tenantId, Long id, DeptUpdateRequest request) {
        Dept dept = this.deptDao.selectOne(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId).eq(Dept::getId, id));
        if (dept == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "部门不存在");
        this.deptDao.update(new LambdaUpdateWrapper<Dept>()
                .eq(Dept::getId, id)
                .set(Dept::getName, request.getName())
                .set(Dept::getDescription, request.getDescription())
                .set(Dept::getSortOrder, request.getSortOrder()));
    }

    @Override
    public void delete(Long id) {
        this.deptDao.deleteById(id);
        this.userDeptDao.delete(new LambdaQueryWrapper<UserDept>()
                .eq(UserDept::getDeptId, id));
    }

    @Override
    public List<DeptVO> list(DeptQueryRequest request) {
        return this.deptDao.list(request);
    }

    @Override
    public IPage<DeptUserDetailVO> pageListUser(DeptUserQueryRequest request, ApiPageParam apiPageParam) {
        Page<DeptUserDetailVO> page = ApiPageAdapter.toPage(apiPageParam);
        return this.deptDao.pageListUserDetail(request, page);
    }

    @Override
    public IPage<DeptVO> pageList(Long tenantId, DeptQueryRequest request, ApiPageParam apiPageParam) {
        request.setTenantId(tenantId);
        Page<DeptVO> page = ApiPageAdapter.toPage(apiPageParam);
        return this.deptDao.pageList(request, page);
    }

    @Override
    public DeptVO getDetailById(Long tenantId, Long id) {
        Dept dept = this.deptDao.selectOne(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId).eq(Dept::getId, id));
        if (dept == null) return null;
        return deptConverter.toVO(dept);
    }

    @Override
    public List<DeptVO> treeList(Long tenantId) {
        List<Dept> depts = this.deptDao.selectList(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId)
                .eq(Dept::getStatus, DeptStatus.ACTIVE.getCode())
                .orderByAsc(Dept::getSortOrder));
        return deptConverter.toVOList(depts);
    }

    @Override
    public boolean checkCodeExists(Long tenantId, Long deptId, String code) {
        LambdaQueryWrapper<Dept> wrapper = new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId).eq(Dept::getCode, code);
        if (deptId != null) wrapper.ne(Dept::getId, deptId);
        return this.deptDao.selectCount(wrapper) > 0;
    }

    @Override
    public void changeStatus(Long tenantId, Long id, DeptStatus status) {
        Dept dept = this.deptDao.selectOne(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId).eq(Dept::getId, id));
        if (dept == null) throw new BusinessException(HttpStatus.BAD_REQUEST, "部门不存在");
        this.deptDao.update(new LambdaUpdateWrapper<Dept>()
                .eq(Dept::getId, id).set(Dept::getStatus, status.getCode()));
    }

    @Override
    public void addMember(Long tenantId, Long deptId, List<Long> userIdList) {
        for (Long userId : userIdList) {
            Long count = this.userDeptDao.selectCount(new LambdaQueryWrapper<UserDept>()
                    .eq(UserDept::getTenantId, tenantId)
                    .eq(UserDept::getUserId, userId)
                    .eq(UserDept::getDeptId, deptId));
            if (count > 0) continue;
            UserDept userDept = new UserDept();
            userDept.setTenantId(tenantId);
            userDept.setUserId(userId);
            userDept.setDeptId(deptId);
            this.userDeptDao.insert(userDept);
        }
    }

    @Override
    public void removeMember(Long tenantId, Long deptId, List<Long> userIdList) {
        this.userDeptDao.delete(new LambdaQueryWrapper<UserDept>()
                .eq(UserDept::getTenantId, tenantId)
                .eq(UserDept::getDeptId, deptId)
                .in(UserDept::getUserId, userIdList));
    }

    @Override
    public IPage<DeptUserDetailVO> pageMemberList(Long tenantId, Long deptId, DeptUserQueryRequest request, ApiPageParam apiPageParam) {
        Page<DeptUserDetailVO> page = ApiPageAdapter.toPage(apiPageParam);
        return this.deptDao.pageListMemberDetail(tenantId, deptId, request, page);
    }

    @Override
    public void bindMemberRole(Long tenantId, Long deptId, Long userId, Long roleId) {
        Long memberCount = this.userDeptDao.selectCount(new LambdaQueryWrapper<UserDept>()
                .eq(UserDept::getTenantId, tenantId)
                .eq(UserDept::getDeptId, deptId)
                .eq(UserDept::getUserId, userId));
        if (memberCount == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该用户不是此部门的成员");
        }
        Long roleCount = this.userRoleDao.selectCount(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getTenantId, tenantId)
                .eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, roleId));
        if (roleCount > 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该用户已绑定此角色");
        }
        UserRole userRole = new UserRole();
        userRole.setTenantId(tenantId);
        userRole.setUserId(userId);
        userRole.setRoleId(roleId);
        this.userRoleDao.insert(userRole);
    }

    @Override
    public void unbindMemberRole(Long tenantId, Long deptId, Long userId, Long roleId) {
        this.userRoleDao.delete(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getTenantId, tenantId)
                .eq(UserRole::getUserId, userId)
                .eq(UserRole::getRoleId, roleId));
    }

    @Override
    public List<RoleVO> getMemberRoles(Long tenantId, Long deptId, Long userId) {
        Long memberCount = this.userDeptDao.selectCount(new LambdaQueryWrapper<UserDept>()
                .eq(UserDept::getTenantId, tenantId)
                .eq(UserDept::getDeptId, deptId)
                .eq(UserDept::getUserId, userId));
        if (memberCount == 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "该用户不是此部门的成员");
        }
        return this.roleDao.listByUserId(tenantId, userId);
    }
}
