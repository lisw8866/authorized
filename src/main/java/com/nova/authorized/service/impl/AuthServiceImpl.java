package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.nova.authorized.auth.AuthCurrentResponse;
import com.nova.authorized.dao.PermissionDao;
import com.nova.authorized.dao.RoleDao;
import com.nova.authorized.dao.UserDao;
import com.nova.authorized.dao.UserTenantDao;
import com.nova.authorized.entity.dto.tenant.UserTenantQueryRequest;
import com.nova.authorized.entity.dto.user.ChangePasswordRequest;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.po.UserTenant;
import com.nova.authorized.entity.vo.PermissionVO;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.enums.PermissionStatus;
import com.nova.authorized.enums.RoleStatus;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserDao userDao;
    private final UserTenantDao userTenantDao;
    private final RoleDao roleDao;
    private final PermissionDao permissionDao;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(UserDao userDao, UserTenantDao userTenantDao, RoleDao roleDao,
                           PermissionDao permissionDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.userTenantDao = userTenantDao;
        this.roleDao = roleDao;
        this.permissionDao = permissionDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User loadByEmailOrPhone(String emailOrPhone) {
        return this.userDao.findUserOne(emailOrPhone);
    }

    @Override
    public List<String> loadAuthorize(Long tenantId, Long userId) {
        List<RoleVO> roles = this.roleDao.listByUserId(tenantId, userId);
        if (roles.isEmpty()) {
            return List.of();
        }
        List<RoleVO> activeRoles = roles.stream().filter(role -> role.getStatus().equals(RoleStatus.ACTIVE.getCode())).toList();
        List<String> roleCodes = this.loadRoles(tenantId, userId);
        List<PermissionVO> permissions = permissionDao.listByRoleId(activeRoles.stream().map(RoleVO::getId).toList());
        List<String> permissionCodes = permissions.stream()
                .filter(permission -> permission.getStatus().equals(PermissionStatus.ACTIVE.getCode()))
                .map(permission -> "AUTHORIZE_" + permission.getCode()).toList();
        return new ArrayList<>(roleCodes) {{
            addAll(permissionCodes);
        }};
    }

    @Override
    public TenantUserDetailVO loadUserTenantDetailById(Long tenantId, Long userId) {
        return this.userTenantDao.getDetailById(tenantId, userId);
    }

    @Override
    public List<TenantUserDetailVO> loadUserTenantDetailByUserId(Long userId) {
        UserTenantQueryRequest request = new UserTenantQueryRequest();
        request.setUserId(userId);
        return this.userTenantDao.listDetail(request);
    }

    @Override
    public AuthCurrentResponse loadAuthCurrentInfo(Long tenantId, Long userId) {
        TenantUserDetailVO vo = this.userTenantDao.getDetailById(tenantId, userId);
        if (vo == null) {
            return null;
        }
        List<String> authorities = this.loadAuthorize(tenantId, userId);
        List<String> roles = authorities.stream()
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .toList();
        List<String> permissionCodes = authorities.stream()
                .filter(p -> p.startsWith("AUTHORIZE_"))
                .map(p -> p.substring("AUTHORIZE_".length()))
                .toList();

        AuthCurrentResponse response = new AuthCurrentResponse();
        response.setUserId(vo.getId());
        response.setTenantId(vo.getTenantId());
        response.setTenantName(vo.getTenantName());
        response.setTenantType(vo.getTenantType());
        response.setUsername(vo.getUsername());
        response.setEmail(vo.getEmail());
        response.setPhone(vo.getPhone());
        response.setUserTenantStatus(vo.getUserTenantStatus());
        response.setRoles(roles);
        response.setPermissions(permissionCodes);
        return response;
    }

    @Override
    public List<String> loadRoles(Long tenantId, Long userId) {
        List<RoleVO> roles = this.roleDao.listByUserId(tenantId, userId);
        return roles.stream()
                .filter(role -> role.getStatus().equals(RoleStatus.ACTIVE.getCode()))
                .map(role -> "ROLE_" + role.getCode())
                .toList();
    }

    @Override
    public void changePassword(Long tenantId, Long userId, ChangePasswordRequest request) {
        UserTenant userTenant = this.userTenantDao.selectOne(
                new LambdaQueryWrapper<UserTenant>()
                        .eq(UserTenant::getTenantId, tenantId)
                        .eq(UserTenant::getUserId, userId)
        );
        if (userTenant == null) {
            throw new BusinessException(1006, "用户不存在");
        }
        User user = this.userDao.selectById(userId);
        if (user == null) {
            throw new BusinessException(1006, "用户不存在");
        }
        if (!this.passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(5008, "原密码错误");
        }
        if (!isValidPassword(request.getNewPassword())) {
            throw new BusinessException(5009, "密码不符合策略");
        }
        this.userDao.update(new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getPassword, this.passwordEncoder.encode(request.getNewPassword())));
    }

    private boolean isValidPassword(String password) {
        if (password == null || password.length() < 8) return false;
        boolean hasUpper = false, hasLower = false, hasDigit = false;
        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            if (Character.isLowerCase(c)) hasLower = true;
            if (Character.isDigit(c)) hasDigit = true;
        }
        return hasUpper && hasLower && hasDigit;
    }
}
