package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.TenantConverter;
import com.nova.authorized.dao.TenantDao;
import com.nova.authorized.entity.dto.tenant.TenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.TenantQueryRequest;
import com.nova.authorized.entity.dto.tenant.TenantUpdateRequest;
import com.nova.authorized.entity.po.Tenant;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.vo.TenantVO;
import com.nova.authorized.enums.TenantStatus;
import com.nova.authorized.service.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
@Slf4j
public class TenantServiceImpl implements TenantService {

    private final TenantConverter tenantConverter;

    private final TenantDao tenantDao;

    private final UserTenantService userTenantService;

    private final RoleService roleService;

    private final UserRoleService userRoleService;

    private final RolePermissionService rolePermissionService;

    public TenantServiceImpl(
            TenantConverter tenantConverter,
            TenantDao tenantDao, UserTenantService userTenantService,
            RoleService roleService,
            UserRoleService userRoleService,
            RolePermissionService rolePermissionService
    ) {
        this.tenantConverter = tenantConverter;
        this.tenantDao = tenantDao;
        this.userTenantService = userTenantService;
        this.roleService = roleService;
        this.userRoleService = userRoleService;
        this.rolePermissionService = rolePermissionService;
    }

    @Override
    public Long create(TenantCreateRequest request) {
        Tenant tenant = this.tenantConverter.toTenant(request);
        this.tenantDao.insert(tenant);
        return tenant.getId();
    }

    @Override
    public void updateById(TenantUpdateRequest request) {
        Tenant tenant = this.tenantConverter.toTenant(request);
        this.tenantDao.updateById(tenant);
    }

    @Override
    public void changeStatus(Long id, TenantStatus status) {
        Tenant tenant = this.tenantDao.selectById(id);
        if (tenant == null) {
            return;
        }
        if (tenant.getStatus().equals(status.getCode())) {
            return;
        }
        if (TenantStatus.of(tenant.getStatus()) == TenantStatus.BANNED) {
            return;
        }
        this.tenantDao.update(new UpdateWrapper<Tenant>().eq("id", id).set("status", status.getCode()));
    }

    @Override
    public IPage<TenantVO> pageList(TenantQueryRequest request, ApiPageParam apiPageParam) {
        Page<Tenant> page = ApiPageAdapter.toPage(apiPageParam);
        return this.tenantDao.pageList(request, page);
    }

    @Override
    public TenantVO getTenantById(Long id) {
        return this.tenantConverter.toTenantVO(this.tenantDao.selectById(id));
    }

    @Override
    public boolean checkCodeExists(Long tenantId, String code) {
        if (tenantId != null) {
            return this.tenantDao.exists(new QueryWrapper<Tenant>().eq("code", code).ne("id", tenantId));
        }
        return this.tenantDao.exists(new QueryWrapper<Tenant>().eq("code", code));
    }

}
