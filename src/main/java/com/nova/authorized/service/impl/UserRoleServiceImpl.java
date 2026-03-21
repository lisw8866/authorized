package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.google.common.collect.Lists;
import com.nova.authorized.auth.AuthHolder;
import com.nova.authorized.dao.UserRoleDao;
import com.nova.authorized.entity.po.UserRole;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.entity.vo.UserVO;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.RoleService;
import com.nova.authorized.service.UserRoleService;
import com.nova.authorized.service.UserTenantService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(rollbackFor = Exception.class)
public class UserRoleServiceImpl implements UserRoleService {

    private final UserRoleDao userRoleDao;

    private final UserTenantService userTenantService;

    private final RoleService roleService;

    public UserRoleServiceImpl(UserRoleDao userRoleDao, UserTenantService userTenantService, RoleService roleService) {
        this.userRoleDao = userRoleDao;
        this.userTenantService = userTenantService;
        this.roleService = roleService;
    }


    @Override
    public List<UserRole> list(Long tenantId, Long userId) {
        // 非平台级别超管用户 需要验证用户是否属于当前租户
        if (AuthHolder.getLoginUser() != null && AuthHolder.getLoginUser().getTenantId() != 0L) {
            // 不能查其他租户的用户绑定角色
            if (!AuthHolder.getLoginUser().getTenantId().equals(tenantId)) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Invalid tenant ID");
            }
            // 校验是否属于该租户 和 判空
            TenantUserDetailVO vo = this.userTenantService.getDetailById(tenantId, userId);
            if (vo == null) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "This user does not exist or does not belong to the tenant");
            }
        }
        return this.userRoleDao.findByUser(tenantId, userId);
    }

    @Override
    public void create(Long tenantId, Long userId, List<Long> roleIds) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            // 非平台超管用户 不能 操作其他租户数据
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Invalid tenant id");
            }
        }
        List<UserRole> result = Lists.newArrayList();
        for (Long roleId : roleIds) {
            validate(tenantId, userId, roleId);
            // 判断 是否已经存在绑定关系
            if (exists(tenantId, userId, roleId)) {
                throw new BusinessException(HttpStatus.BAD_REQUEST, "User is already assigned to this role");
            }
            // 添加用户-角色绑定关系
            UserRole userRole = new UserRole();
            userRole.setTenantId(tenantId);
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            result.add(userRole);
        }
        this.userRoleDao.insert(result);
    }

    @Override
    public void delete(Long tenantId, Long userId, List<Long> roleIds) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            // 非平台超管用户 不能 操作其他租户数据
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Invalid tenant id");
            }
        }
        for (Long roleId : roleIds) {
            validate(tenantId, userId, roleId);
        }
        this.userRoleDao.delete(new QueryWrapper<UserRole>().eq("tenant_id", tenantId).eq("user_id", userId).in("role_id", roleIds));
    }

    @Override
    public boolean exists(Long tenantId, Long userId, Long roleId) {
        return this.userRoleDao.exists(new QueryWrapper<UserRole>().eq("tenant_id", tenantId).eq("user_id", userId).eq("role_id", roleId));
    }



    // 判断 是否允许给该用户分配该角色（权限校验）可选
    /**
     * 当前操作者 是否有 assign_role 权限
     * 是否只能分配自己 scope 内的角色
     */
    private void checkAssignRolePermission(UserVO operator, RoleVO role) {
//        // 判断操作者是否有 assign_role 权限
//        if (!operator.getPermissions().contains("ROLE:ASSIGN")) {
//            throw new BusinessException(HttpStatus.FORBIDDEN, "You do not have permission to assign roles");
//        }
//
//        // 判断操作者是否只能分配自己 scope 内的角色
//        switch (role.getScopeType()) {
//            case "PLATFORM":
//                // 平台角色：只有平台管理员可以分配
//                if (!operator.isPlatformAdmin()) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN, "You can only assign roles within your own scope");
//                }
//                break;
//            case "TENANT":
//                if (!operator.getTenantId().equals(role.getScopeId())) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN, "You can only assign roles within your own tenant");
//                }
//                break;
//            case "DEPARTMENT":
//                if (!operator.getDepartmentIds().contains(role.getScopeId())) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN, "You can only assign roles within your own department");
//                }
//                break;
//            case "PROJECT":
//                if (!operator.getProjectIds().contains(role.getScopeId())) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN, "You can only assign roles within your own project");
//                }
//                break;
//            default:
//                throw new BusinessException(HttpStatus.BAD_REQUEST, "Unknown role scope type: " + role.getScopeType());
//        }
    }


    /**
     *  --- 删除 操作中如果 user 不存在那就是脏数据了 需要人肉处理
     * 判断 用户是否存在
     * 判断 用户是否属于该租户
     * 判断 角色是否存在
     * 判断 角色是否属于该租户
     * 判断 作用域合法(角色作用域是否 '覆盖' 该用户)
     */
    private void validate(Long tenantId, Long userId, Long roleId) {
        // 判断 用户是否存在 / 是否属于该租户
        TenantUserDetailVO user = this.userTenantService.getDetailById(tenantId, userId);
        if (user == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "User not found or does not belong to current tenant");
        }
        // 判断 角色是否存在
        RoleVO role = this.roleService.getRoleById(roleId);
        if (role == null) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Role not found");
        }
        // 判断 角色是否属于该租户
        if (!tenantId.equals(role.getTenantId())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Role " + role.getName() + " does not belong to tenant current");
        }
        // 判断 作用域合法(角色作用域是否 '覆盖' 该用户)
//        switch (role.getScopeType()) {
//            case "PLATFORM":
//                // 平台级角色只能分配给 平台管理员, 也就是 租户ID = 0 的用户
//                if (user.getTenantId() != 0L) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN,  String.format("Cannot assign platform role '%s' to user '%s'. This user is not super administrator",
//                            role.getName(), user.getUsername())
//                    );
//                }
//                break;
//            case "TENANT":
//                if (!user.getTenantId().equals(role.getScopeId())) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN, String.format("Cannot assign tenant role '%s' to user '%s' (userTenantId=%d). Tenant roles must be assigned to users with in the same tenant (tenantId=%d).",
//                            role.getName(), user.getUsername(), user.getTenantId(), role.getScopeId())
//                    );
//                }
//                break;
//            case "DEPARTMENT":
//                if (!user.getDepartmentId().equals(role.getScopeId())) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN, "User does not belong to the department scope of the role");
//                }
//                break;
//            case "PROJECT":
//                if (!user.getProjectIds().contains(role.getScopeId())) {
//                    throw new BusinessException(HttpStatus.FORBIDDEN, "User does not belong to the project scope of the role");
//                }
//                break;
//            default:
//                throw new BusinessException(HttpStatus.BAD_REQUEST, "Unknown role scope type: " + role.getScopeType());
//        }

    }

}
