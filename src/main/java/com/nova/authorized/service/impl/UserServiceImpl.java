package com.nova.authorized.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.auth.AuthHolder;
import com.nova.authorized.common.ApiPageAdapter;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.converter.UserConverter;
import com.nova.authorized.dao.PermissionDao;
import com.nova.authorized.dao.RoleDao;
import com.nova.authorized.dao.UserDao;
import com.nova.authorized.entity.dto.tenant.UserTenantUpdateRequest;
import com.nova.authorized.entity.dto.user.*;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.vo.UserVO;
import com.nova.authorized.enums.UserStatus;
import com.nova.authorized.exception.BusinessException;
import com.nova.authorized.service.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(rollbackFor = Exception.class)
public class UserServiceImpl implements UserService {

    private final UserConverter userConverter;

    private final PasswordEncoder passwordEncoder;

    private final UserDao userDao;

    private final TenantService tenantService;

    private final UserTenantService userTenantService;

    private final UserRoleService userRoleService;

    private final RoleService roleService;

    private final RolePermissionService rolePermissionService;

    private final RoleDao roleDao;

    private final PermissionDao permissionDao;

    public UserServiceImpl(
            UserConverter userConverter,
            PasswordEncoder passwordEncoder,
            UserDao userDao,
            TenantService tenantService,
            UserTenantService userTenantService,
            UserRoleService userRoleService,
            RoleService roleService,
            RolePermissionService rolePermissionService,
            RoleDao roleDao,
            PermissionDao permissionDao
    ) {
        this.userConverter = userConverter;
        this.passwordEncoder = passwordEncoder;
        this.userDao = userDao;
        this.tenantService = tenantService;
        this.userTenantService = userTenantService;
        this.userRoleService = userRoleService;
        this.roleService = roleService;
        this.rolePermissionService = rolePermissionService;
        this.roleDao = roleDao;
        this.permissionDao = permissionDao;
    }



    @Override
    public Long create(Long tenantId, UserCreateRequest request) {
        User user = this.userConverter.toUser(request);
        user.setPassword(this.passwordEncoder.encode(request.getPassword()));
        this.userDao.insert(user);
        return user.getId();
    }

    @Override
    public void updateById(Long tenantId, UserUpdateRequest request) {
        if (AuthHolder.isLoggedIn() && !AuthHolder.isPlatformAdmin()) {
            // 非平台超管用户 不能 操作其他租户 的用户
            if (!tenantId.equals(AuthHolder.getLoginUser().getTenantId())) {
                throw new BusinessException(HttpStatus.FORBIDDEN, "Invalid tenant id");
            }
        }
        User user = this.userConverter.toUser(request);
        this.userDao.updateById(user);
        UserTenantUpdateRequest userTenantUpdateRequest = new UserTenantUpdateRequest();
        userTenantUpdateRequest.setUsername(request.getUsername());
        this.userTenantService.update(tenantId, user.getId(), userTenantUpdateRequest);
    }

    @Override
    public void deleteById(Long tenantId, Long id) {
        this.userDao.deleteById(id);
    }

    @Override
    public IPage<UserVO> pageList(UserQueryRequest request, ApiPageParam apiPageParam) {
        Page<User> page = ApiPageAdapter.toPage(apiPageParam);
        return this.userDao.pageList(request, page);
    }

    @Override
    public void changePassword(Long tenantId, Long userId, UserPasswordChangeRequest dto) {
        // 查询是否存在此用户
        User currentUser = this.userDao.selectById(userId);
        if (currentUser == null) {
            throw new BusinessException(500, "this user does not exist");
        }
//        if(!currentUser.getTenantId().equals(tenantId)) {
//            throw new BusinessException(HttpStatus.FORBIDDEN, "This user does not belong to the tenant");
//        }
        // 验证密码
        if (StringUtils.isBlank(dto.getOldPassword())) {
            throw new BusinessException(500, "old password can not be empty");
        }
        if (StringUtils.isBlank(dto.getNewPassword())) {
            throw new BusinessException(500, "new password can not be empty");
        }
        if (!passwordEncoder.matches(dto.getOldPassword(), currentUser.getPassword())) {
            throw new BusinessException(500, "old password does not match");
        }
        // 修改密码
        this.userDao.update(new UpdateWrapper<User>().eq("id", userId).set("password", passwordEncoder.encode(dto.getNewPassword())));
    }

    @Override
    public void changeStatus(Long id, UserStatus status) {
        this.userDao.update(new UpdateWrapper<User>().eq("id", id).set("status", status.getCode()));

    }

    @Override
    public UserVO getDetailById(Long tenantId, Long userId) {
        return this.userDao.getDetailById(tenantId, userId);
    }

    @Override
    public boolean checkEmailExists(Long userId, String email) {
        if (userId != null) {
            return this.userDao.exists(new QueryWrapper<User>().eq("email", email).ne("id", userId));
        }
        return this.userDao.exists(new QueryWrapper<User>().eq("email", email));
    }

    @Override
    public boolean checkPhoneExists(Long userId, String phone) {
        if (userId != null) {
            return this.userDao.exists(new QueryWrapper<User>().eq("phone", phone).ne("id", userId));
        }
        return this.userDao.exists(new QueryWrapper<User>().eq("phone", phone));
    }
}
