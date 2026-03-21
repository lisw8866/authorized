package com.nova.authorized.service;

import com.nova.authorized.entity.dto.tenant.TenantRegisterRequest;
import com.nova.authorized.entity.dto.user.UserRegisterRequest;

public interface RegisterService {

    // 用户
    void register(UserRegisterRequest request);

    // 租户
    void register(TenantRegisterRequest request);
}
