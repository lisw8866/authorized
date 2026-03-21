package com.nova.authorized.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.role.RoleCreateRequest;
import com.nova.authorized.entity.dto.role.RoleQueryRequest;
import com.nova.authorized.entity.dto.role.RoleUpdateRequest;
import com.nova.authorized.entity.vo.RoleVO;
import com.nova.authorized.enums.PermissionScope;
import com.nova.authorized.enums.RoleStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public interface RoleService {

    Long create(Long tenantId, RoleCreateRequest dto);

    void updateById(Long tenantId, RoleUpdateRequest dto);

    void changeStatus(Long roleId, RoleStatus roleStatus);

    IPage<RoleVO> pageList(RoleQueryRequest request, ApiPageParam apiPageParam);

    List<RoleVO> list(RoleQueryRequest request);

    RoleVO getRoleById(Long roleId);

    boolean checkCodeExists(
            Long roleId,
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotBlank(message = "Code can not be blank") String code
    );

}
