package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.DeptConverter;
import com.nova.authorized.dao.DeptDao;
import com.nova.authorized.entity.dto.dept.DeptCreateRequest;
import com.nova.authorized.entity.dto.dept.DeptQueryRequest;
import com.nova.authorized.entity.dto.dept.DeptUpdateRequest;
import com.nova.authorized.entity.dto.dept.DeptUserQueryRequest;
import com.nova.authorized.entity.po.Dept;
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

    public DeptServiceImpl(DeptDao deptDao, DeptConverter deptConverter) {
        this.deptDao = deptDao;
        this.deptConverter = deptConverter;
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
        // TODO: implement delete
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
        // TODO: implement paginated dept query
        return null;
    }

    @Override
    public DeptVO getDetailById(Long tenantId, Long id) {
        Dept dept = this.deptDao.selectOne(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getTenantId, tenantId).eq(Dept::getId, id));
        if (dept == null) return null;
        // TODO: add parentName and childCount via converter
        return deptConverter.toVO(dept);
    }

    @Override
    public List<DeptVO> treeList(Long tenantId) {
        // TODO: implement tree structure query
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
        // TODO: implement add member
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public void removeMember(Long tenantId, Long deptId, List<Long> userIdList) {
        // TODO: implement remove member
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public IPage<DeptUserDetailVO> pageMemberList(Long tenantId, Long deptId, DeptUserQueryRequest request, ApiPageParam apiPageParam) {
        // TODO: implement paginated member list
        return null;
    }

    @Override
    public void bindMemberRole(Long tenantId, Long deptId, Long userId, Long roleId) {
        // TODO: implement bind role
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public void unbindMemberRole(Long tenantId, Long deptId, Long userId, Long roleId) {
        // TODO: implement unbind role
        throw new BusinessException(5000, "TODO: not implemented");
    }

    @Override
    public List<RoleVO> getMemberRoles(Long tenantId, Long deptId, Long userId) {
        // TODO: implement get member roles
        return List.of();
    }
}
