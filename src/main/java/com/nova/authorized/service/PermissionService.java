package com.nova.authorized.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.permission.PermissionCreateRequest;
import com.nova.authorized.entity.dto.permission.PermissionQueryRequest;
import com.nova.authorized.entity.dto.permission.PermissionUpdateRequest;
import com.nova.authorized.entity.vo.PermissionVO;
import com.nova.authorized.enums.PermissionStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public interface PermissionService {

    void create(PermissionCreateRequest dto);

    void updateById(PermissionUpdateRequest dto);

    void changeStatus(Long permissionId, PermissionStatus permissionStatus);

    boolean checkCodeExists(@NotNull(message = "Permission code can not be null") String code);

    IPage<PermissionVO> pageList(Long tenantId, PermissionQueryRequest request, ApiPageParam apiPageParam);

    List<PermissionVO> list(Long tenantId, PermissionQueryRequest request);


    List<PermissionVO> findPermissionByRoleId(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "Role ID can not be null") Long roleId
    );

    List<PermissionVO> findPermissionById(
            @NotNull(message = "Permissions ID can not be null") @Size(min = 1, message = "Permissions ID can not be empty") List<Long> permissionIds
    );

    PermissionVO getPermissionById(Long permissionId);

    boolean isActive(Long permissionId);



}