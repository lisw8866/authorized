package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.nova.authorized.auth.*;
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
import com.nova.authorized.service.*;
import io.jsonwebtoken.Claims;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserDao userDao;
    private final UserTenantDao userTenantDao;
    private final RoleDao roleDao;
    private final PermissionDao permissionDao;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(UserDao userDao, UserTenantDao userTenantDao, RoleDao roleDao, PermissionDao permissionDao, JwtProvider jwtProvider, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.userTenantDao = userTenantDao;
        this.roleDao = roleDao;
        this.permissionDao = permissionDao;
        this.jwtProvider = jwtProvider;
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
        // 过滤不 active 的角色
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
        AuthUser loginUser = AuthHolder.getLoginUser();
        if (loginUser == null) {
            return null;
        }
        Collection<? extends GrantedAuthority> authorities = loginUser.getAuthorities();
        List<String> roles = authorities.stream().map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .toList();
        // loadAuthorize 返回的是 roles + AUTHORIZE_xxx，需要过滤出纯权限编码
        List<String> permissionCodes =  authorities.stream().map(GrantedAuthority::getAuthority)
                .filter(p -> p.startsWith("AUTHORIZE_")).map(p -> p.substring("AUTHORIZE_".length()))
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
        // 校验原密码
        if (!this.passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(5008, "原密码错误");
        }
        // 校验密码策略
        if (!isValidPassword(request.getNewPassword())) {
            throw new BusinessException(5009, "密码不符合策略");
        }
        // 更新密码
        this.userDao.update(new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getPassword, this.passwordEncoder.encode(request.getNewPassword())));
    }

    @Override
    public LoginResponse refreshToken(String refreshToken) {
        // TODO 目标阶段：校验 RefreshToken 是否在 Redis 中有效
        // 当前阶段：仅验证 JWT 签名和有效期
        Claims claims;
        try {
            claims = this.jwtProvider.parseToken(refreshToken);
        } catch (Exception e) {
            throw new BusinessException(5013, "RefreshToken已过期或无效");
        }
        String type = claims.get("type", String.class);
        if (!"REFRESH".equals(type)) {
            throw new BusinessException(5013, "RefreshToken已过期或无效");
        }
        Long userId = Long.valueOf(claims.getSubject());
        Long tenantId = claims.get("tenantId", Long.class);

        TenantUserDetailVO vo = this.userTenantDao.getDetailById(tenantId, userId);
        if (vo == null) {
            throw new BusinessException(5013, "RefreshToken已过期或无效");
        }
        List<String> roles = this.loadRoles(tenantId, userId);
        String newAccessToken = this.jwtProvider.generateAccessToken(tenantId, userId, vo.getUsername(), roles);

        LoginResponse response = new LoginResponse();
        response.setAccessToken(newAccessToken);
        response.setRefreshToken(refreshToken);
        response.setTenantId(vo.getTenantId());
        response.setTenantName(vo.getTenantName());
        response.setUserId(vo.getId());
        response.setUsername(vo.getUsername());
        response.setExpiresIn(this.jwtProvider.getAccessTokenExpireSeconds());
        return response;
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
