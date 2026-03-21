package com.nova.authorized.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.tenant.UserTenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantQueryRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantUpdateRequest;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import com.nova.authorized.enums.UserTenantStatus;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface UserTenantService {

    IPage<TenantUserDetailVO> pageDetailList(UserTenantQueryRequest request, ApiPageParam apiPageParam);

    List<TenantUserDetailVO> listDetail(UserTenantQueryRequest request);

    List<TenantUserDetailVO> getDetailByUserId(@NotNull(message = "User ID can not be null") Long userId);

    TenantUserDetailVO getDetailById(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId
    );

    void create(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId,
            @NotNull(message = "Create user tenant params can not be null") UserTenantCreateRequest request
    );

    void update(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId,
            @NotNull(message = "Update user tenant params can not be null") UserTenantUpdateRequest request
    );

    void changeStatus(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId,
            @NotNull(message = "Status can not be null") UserTenantStatus status
    );

    void delete(
            @NotNull(message = "Tenant ID can not be null") Long currentTenantId,
            @NotNull(message = "User ID can not be null") Long userId
    );

    boolean exists(Long currentTenantId, Long userId);

    boolean existsByUsername(Long tenantId, String username);

}
