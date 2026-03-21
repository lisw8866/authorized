package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.auth.AuthHolder;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.RoleConverter;
import com.nova.authorized.dao.RoleDao;
import com.nova.authorized.entity.dto.role.RoleCreateRequest;
import com.nova.authorized.entity.dto.role.RoleQueryRequest;
import com.nova.authorized.entity.dto.role.RoleUpdateRequest;
import com.nova.authorized.entity.po.Role;
import com.nova.authorized.entity.po.Tenant;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.RoleStatus;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.RoleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@Transactional(rollbackFor = Exception.class)
public class RoleServiceImpl implements RoleService {


    private final RoleConverter roleConverter;

    private final RoleDao roleDao;

    public RoleServiceImpl(RoleConverter roleConverter, RoleDao roleDao) {
        this.roleConverter = roleConverter;
        this.roleDao = roleDao;
    }


    @Override
    public Long create(Long tenantId, RoleCreateRequest request) {
        if (AuthHolder.getLoginUser().getTenantId() != 0L) {
            // 非平台超管用户 不能创建平台级别角色
//            if (request.getScopeType().equals(PermissionScope.PLATFORM.getCode())) {
//                throw new BusinessException(HttpStatus.FORBIDDEN, "Invalid role scope type");
//            }
//            // 非平台超管用户 创建租户级别角色, scopeId 需要和当前登陆用户的 tenantId 相同
//            if (request.getScopeType().equals(PermissionScope.TENANT.getCode()) && !tenantId.equals(request.getScopeId())) {
//                throw new BusinessException(HttpStatus.FORBIDDEN, "Invalid role scope id");
//            }
            //  非平台超管用户 不能创建其他租户的角色
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Invalid tenant id");
            }
        }
        assertRoleCodeUnique(tenantId, request);
        Role role = this.roleConverter.toRole(tenantId, request);
        this.roleDao.insert(role);
        return role.getId();
    }

    /**
     * 判断角色code是否作用域内唯一
     */
    private void assertRoleCodeUnique(Long tenantId, RoleCreateRequest request) {
        boolean exists = roleDao.exists(new QueryWrapper<Role>().eq("tenant_id", tenantId).eq("code", request.getCode()));
        if (exists) {
            throw new BusinessException(400, "Role code already exists in current tenant & scope: " + request.getCode());
        }
    }

    @Override
    public void updateById(Long tenantId, RoleUpdateRequest dto) {
        Role role = this.roleConverter.toRole(tenantId, dto);
        this.roleDao.updateById(role);
    }

    @Override
    public void changeStatus(Long roleId, RoleStatus roleStatus) {
        UpdateWrapper<Role> wrapper = new UpdateWrapper<Role>().eq("id", roleId).set("status", roleStatus.getCode());
        this.roleDao.update(wrapper);
    }

    @Override
    public IPage<RoleVO> pageList(RoleQueryRequest request, ApiPageParam apiPageParam) {
        Page<Role> page = ApiPageAdapter.toPage(apiPageParam);
        // 非平台级超管用户 只能查询当前租户信息
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            request.setTenantId(AuthHolder.getLoginUser().getTenantId());
        }
        return this.roleDao.pageList(request, page);
    }

    @Override
    public List<RoleVO> list(RoleQueryRequest request) {
        // 非平台级超管用户 只能查询当前租户信息
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            request.setTenantId(AuthHolder.getLoginUser().getTenantId());
        }
        return this.roleDao.list(request);
    }

    @Override
    public RoleVO getRoleById(Long roleId) {
        return this.roleDao.getDetailById(roleId);
    }

    @Override
    public boolean checkCodeExists(Long roleId, Long tenantId, String code) {
        if (roleId != null) {
            return this.roleDao.exists(new QueryWrapper<Role>().eq("code", code).eq("tenant_id", tenantId).ne("id", roleId));
        }
        return this.roleDao.exists(new QueryWrapper<Role>().eq("code", code).eq("tenant_id", tenantId));
    }
}
