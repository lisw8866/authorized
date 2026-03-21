package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.collect.Lists;
import com.nova.authorized.auth.AuthHolder;
import com.nova.authorized.dao.RolePermissionDao;
import com.nova.authorized.entity.dto.permission.PermissionQueryRequest;
import com.nova.authorized.entity.po.RolePermission;
import com.nova.authorized.entity.vo.PermissionVO;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.PermissionScope;
import com.nova.authorized.enums.PermissionStatus;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.PermissionService;
import com.nova.authorized.service.RolePermissionService;
import com.nova.authorized.service.RoleService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(rollbackFor = Exception.class)
public class RolePermissionServiceImpl implements RolePermissionService {

    private final RolePermissionDao rolePermissionDao;

    private final RoleService roleService;

    private final PermissionService permissionService;

    public RolePermissionServiceImpl(RolePermissionDao rolePermissionDao, RoleService roleService, PermissionService permissionService) {
        this.rolePermissionDao = rolePermissionDao;
        this.roleService = roleService;
        this.permissionService = permissionService;
    }

    /**
     * Role 是否可分配
     * Permission 是否允许被该类型 Role 使用
     * 是否是系统内置 / 禁用权限
     * 检查重复绑定（只针对创建）
     */
    @Override
    public void create(Long tenantId, Long roleId, List<Long> permissionIds) {

        validate(tenantId, roleId, permissionIds);
        // 检查是否被重复绑定 (过滤掉就行)
        QueryWrapper<RolePermission> wrapper = new QueryWrapper<RolePermission>().eq("role_id", roleId);
        List<RolePermission> rolePermissions = this.rolePermissionDao.selectList(wrapper);
        List<Long> rolePermissionsIds = rolePermissions.stream().map(RolePermission::getPermissionId).toList();
        List<Long> addIds = permissionIds.stream().filter(id -> !rolePermissionsIds.contains(id)).toList();

        // 添加
        List<RolePermission> result = Lists.newArrayList();
        for (Long permissionId : addIds) {
            RolePermission rolePermission = new RolePermission();
            rolePermission.setRoleId(roleId);
            rolePermission.setPermissionId(permissionId);
            result.add(rolePermission);
        }
        if (!result.isEmpty()) {
            this.rolePermissionDao.insert(result);
        }
    }

    @Override
    public void delete(Long tenantId, Long roleId, List<Long> permissionIds) {
        RoleVO role = this.roleService.getRoleById(roleId);
        // 检查 Role 是否存在
        if (role == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Role not found: " + roleId);
        }
        // 检查 Role 和 Permission 是否属于同一租户
        if (!tenantId.equals(role.getTenantId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "This Role does not belong to the tenant");
        }
        this.rolePermissionDao.delete(new QueryWrapper<RolePermission>().eq("role_id", roleId).in("permission_id", permissionIds));
    }


    private void validate(Long tenantId, Long roleId, List<Long> permissionIds) {
        RoleVO role = this.roleService.getRoleById(roleId);
        // 检查 Role 是否存在
        if (role == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Role not found: " + roleId);
        }
        // 检查 Role 和 Permission 是否属于同一租户
        if (!tenantId.equals(role.getTenantId())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "This Role does not belong to the tenant");
        }
        // 检查 Permission 是否存在
        List<PermissionVO> permissions = this.permissionService.findPermissionById(permissionIds);
        if (permissions.size() != permissionIds.size()) {
            // 把查到的 id 提取出来
            Set<Long> existIds = permissions.stream().map(PermissionVO::getId).collect(Collectors.toSet());
            // 找出不存在的 id
            List<Long> nonexistent = permissionIds.stream().filter(id -> !existIds.contains(id)).toList();
            // 如果有不存在的，抛异常
            if (!nonexistent.isEmpty()) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "Permission not found: " + nonexistent);
            }
        }
        // 检查 Permission 是否被弃用
        List<Long> deprecatedIds = permissions.stream()
                .filter(p -> p.getStatus() == PermissionStatus.DEPRECATED.getCode()).map(PermissionVO::getId).toList();
        if (!deprecatedIds.isEmpty()) {
            throw new BusinessException(HttpStatus.FORBIDDEN,  "Permissions are deprecated: " + deprecatedIds);
        }
        // 检查 Role 和 Permission 是否属于同作用域
//        List<Long> invalidScopeIds = permissions.stream()
//                .filter(p -> !p.getScopeType().equalsIgnoreCase(role.getScopeType()))
//                .map(PermissionVO::getId).toList();
//        if (!invalidScopeIds.isEmpty()) {
//            throw new BusinessException(HttpStatus.FORBIDDEN, "Permissions scope mismatch with role: " + invalidScopeIds);
//        }
    }



    @Override
    public boolean exists(Long roleId, Long permissionId) {
        return this.rolePermissionDao.exists(new QueryWrapper<RolePermission>().eq("role_id", roleId).eq("permission_id", permissionId));
    }

    @Override
    public List<Long> listRolePermission(Long roleId) {
        RoleVO vo = this.roleService.getRoleById(roleId);
        // 验证此角色是否为空
        if (vo == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "This role does not exist");
        }
        // 验证此角色是否属于此租户
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            if (!Objects.equals(vo.getTenantId(), AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "This role does not belong to the current tenant");
            }
        }

        QueryWrapper<RolePermission> wrapper = new QueryWrapper<RolePermission>().eq("role_id", roleId);
        List<RolePermission> rolePermissions = this.rolePermissionDao.selectList(wrapper);
        return rolePermissions.stream().map(RolePermission::getPermissionId).collect(Collectors.toList());

    }


    @Override
    public void bindAllPermissionByScope(Long tenantId, Long roleId, PermissionScope scope) {
        PermissionQueryRequest request = new PermissionQueryRequest();
        request.setScopeType(scope.getCode());
        List<Long> permissionIds = this.permissionService.list(request).stream().map(PermissionVO::getId).toList();
        if (!permissionIds.isEmpty()) {
            create(tenantId, roleId, permissionIds);
        }
    }
}
