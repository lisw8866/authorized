package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.auth.AuthHolder;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.UserTenantConverter;
import com.nova.authorized.dao.UserTenantDao;
import com.nova.authorized.entity.dto.tenant.UserTenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantQueryRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantUpdateRequest;
import com.nova.authorized.entity.po.UserTenant;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.enums.UserTenantStatus;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.UserTenantService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserTenantServiceImpl implements UserTenantService {

    private final UserTenantDao userTenantDao;

    private final UserTenantConverter userTenantConverter;

    public UserTenantServiceImpl(UserTenantDao userTenantDao, UserTenantConverter userTenantConverter) {
        this.userTenantDao = userTenantDao;
        this.userTenantConverter = userTenantConverter;
    }

    @Override
    public IPage<TenantUserDetailVO> pageDetailList(UserTenantQueryRequest request, ApiPageParam apiPageParam) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            request.setTenantId(AuthHolder.getLoginUser().getTenantId());
        }
        return this.userTenantDao.pageDetailList(request, ApiPageAdapter.toPage(apiPageParam));
    }

    @Override
    public List<TenantUserDetailVO> listDetail(UserTenantQueryRequest request) {
        return this.userTenantDao.listDetail(request);
    }

    @Override
    public List<TenantUserDetailVO> getDetailByUserId(Long userId) {
        UserTenantQueryRequest request = new UserTenantQueryRequest();
        request.setUserId(userId);
        return listDetail(request);
    }

    @Override
    public TenantUserDetailVO getDetailById(Long tenantId, Long userId) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Requires platform super administrator privileges");
            }
        }
        return this.userTenantDao.getDetailById(tenantId, userId);
    }

    @Override
    public void create(Long tenantId, Long userId, UserTenantCreateRequest request) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Requires platform super administrator privileges");
            }
        }
        if (exists(tenantId, userId)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "User is already assigned to this tenant");
        }
        UserTenant userTenant = this.userTenantConverter.toUserTenant(request);
        userTenant.setTenantId(tenantId);
        userTenant.setUserId(userId);
        this.userTenantDao.insert(userTenant);
    }

    @Override
    public void update(Long tenantId, Long userId, UserTenantUpdateRequest request) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Requires platform super administrator privileges");
            }
        }
        QueryWrapper<UserTenant> wrapper = new QueryWrapper<UserTenant>()
                .eq("tenant_id", tenantId).eq("user_id", userId);
        UserTenant userTenant = this.userTenantConverter.toUserTenant(request);
        this.userTenantDao.update(userTenant, wrapper);
    }

    @Override
    public void changeStatus(Long tenantId, Long userId, UserTenantStatus status) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Requires platform super administrator privileges");
            }
        }
        QueryWrapper<UserTenant> wrapper = new QueryWrapper<UserTenant>().eq("user_id", userId).eq("tenant_id", tenantId);
        UserTenant userTenant = this.userTenantDao.selectOne(wrapper);
        if (null == userTenant) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "User is already assigned to this tenant");
        }
        // 状态不能是到期状态
        if (userTenant.getStatus().equals(UserTenantStatus.EXPIRED.getCode())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "This user's tenant subscription has expired");
        }
        this.userTenantDao.update(new UpdateWrapper<UserTenant>().eq("user_id", userId).eq("tenant_id", tenantId).set("status", status.getCode()));

    }

    @Override
    public void delete(Long tenantId, Long userId) {

    }

    @Override
    public boolean exists(Long tenantId, Long userId) {
        return this.userTenantDao.exists(new QueryWrapper<UserTenant>().eq("tenant_id", tenantId).eq("user_id", userId));
    }

    @Override
    public boolean existsByUsername(Long tenantId, String username) {
        return this.userTenantDao.exists(new QueryWrapper<UserTenant>().eq("tenant_id", tenantId).eq("username", username));
    }


}
