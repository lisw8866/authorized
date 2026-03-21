package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.auth.AuthHolder;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.PermissionConverter;
import com.nova.authorized.dao.PermissionDao;
import com.nova.authorized.entity.dto.permission.PermissionCreateRequest;
import com.nova.authorized.entity.dto.permission.PermissionQueryRequest;
import com.nova.authorized.entity.dto.permission.PermissionUpdateRequest;
import com.nova.authorized.entity.po.Permission;
import com.nova.authorized.entity.po.Role;
import com.nova.authorized.entity.vo.PermissionVO;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.PermissionScope;
import com.nova.authorized.enums.PermissionStatus;
import com.nova.authorized.enums.TenantType;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.PermissionService;
import com.nova.authorized.service.RoleService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional(rollbackFor = Exception.class)
public class PermissionServiceImpl implements PermissionService {


    private final PermissionConverter permissionConverter;

    private final PermissionDao permissionDao;

    private final RoleService roleService;

    public PermissionServiceImpl(PermissionConverter permissionConverter, PermissionDao permissionDao, RoleService roleService) {
        this.permissionConverter = permissionConverter;
        this.permissionDao = permissionDao;
        this.roleService = roleService;
    }


    @Override
    public void create(PermissionCreateRequest dto) {
        Permission permission = this.permissionConverter.toPermission(dto);
        if (StringUtils.isBlank(permission.getResource())) {
            throw new BusinessException(500, "permission resource can not be empty");
        }
        if (StringUtils.isBlank(permission.getAction())) {
            throw new BusinessException(500, "permission action can not be empty");
        }
        String code = permission.getResource().toUpperCase() + ":" +permission.getAction().toUpperCase();
        if (null != this.permissionDao.findByCode(code)) {
            throw new BusinessException(500, "There is already the same permission, permission code is " + code);
        }

        permission.setCode(code);
        this.permissionDao.insert(permission);
    }

    @Override
    public void updateById(PermissionUpdateRequest dto) {
        Permission permission = this.permissionConverter.toPermission(dto);
        if (!StringUtils.isBlank(permission.getResource()) && !StringUtils.isBlank(permission.getAction())) {
            permission.setCode(permission.getResource() + ":" +permission.getAction());
        } else {
            permission.setCode(null);
            permission.setResource(null);
            permission.setAction(null);
        }
        this.permissionDao.updateById(permission);
    }

    @Override
    public void changeStatus(Long permissionId, PermissionStatus permissionStatus) {
        UpdateWrapper<Permission> wrapper = new UpdateWrapper<Permission>().eq("id", permissionId)
                .set("status", permissionStatus.getCode());
        this.permissionDao.update(wrapper);
    }

    @Override
    public boolean checkCodeExists(String code) {
        return this.permissionDao.exists(new QueryWrapper<Permission>().eq("code", code.toUpperCase()));
    }


    @Override
    public IPage<PermissionVO> pageList(PermissionQueryRequest request, ApiPageParam apiPageParam) {
        // 非平台级超管用户 只能查 特定权限 / 并不能查 (PLATFORM) 级别权限
        Page<Permission> page = ApiPageAdapter.toPage(apiPageParam);
        return this.permissionDao.pageList(AuthHolder.getLoginUser().getTenantId(), request, page);
    }

    @Override
    public List<PermissionVO> list(PermissionQueryRequest request) {
        // 非平台级超管用户 只能查 特定权限 / 并不能查 (PLATFORM) 级别权限
        return this.permissionDao.list(AuthHolder.getLoginUser().getTenantId(), request);
    }


    @Override
    public List<PermissionVO> findPermissionByRoleId(Long roleId) {

        RoleVO vo = this.roleService.getRoleById(roleId);
        // 验证此角色是否为空
        if (vo == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "This role does not exist");
        }
        // 非平台级超管用户 需要验证
        if (AuthHolder.getLoginUser().getTenantId() != 0L) {
            // 此角色是否属于此租户
            if  (!Objects.equals(vo.getTenantId(), AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "This role does not belong to the current tenant");
            }
        }
        PermissionQueryRequest request = new PermissionQueryRequest();
        if (!vo.getTenantType().equals(TenantType.PLATFORM.getCode())) {
            request.setNotScopeType(PermissionScope.PLATFORM.getCode());
        }
        return this.permissionDao.list(AuthHolder.getLoginUser().getTenantId(), request);
    }



    @Override
    public List<PermissionVO> findPermissionById(List<Long> permissionIds) {
        List<Permission> list = this.permissionDao.selectByIds(permissionIds);
        return this.permissionConverter.toPermissionVO(list);
    }



    @Override
    public PermissionVO getPermissionById(Long permissionId) {
        Permission permission = this.permissionDao.selectById(permissionId);
        return this.permissionConverter.toPermissionVO(permission);
    }

    @Override
    public boolean isActive(Long permissionId) {
        Permission permission = this.permissionDao.selectById(permissionId);
        if (null == permission) {
            return false;
        }
        return PermissionStatus.ACTIVE.getCode() == permission.getStatus();
    }
}
