package com.nova.authorized.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.tenant.TenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.TenantQueryRequest;
import com.nova.authorized.entity.dto.tenant.TenantRegisterRequest;
import com.nova.authorized.entity.dto.tenant.TenantUpdateRequest;
import com.nova.authorized.entity.vo.TenantVO;
import com.nova.authorized.enums.TenantStatus;
import jakarta.validation.constraints.NotBlank;

public interface TenantService {



    Long create(TenantCreateRequest request);

    void updateById(TenantUpdateRequest request);

    void changeStatus(Long id, TenantStatus status);

    IPage<TenantVO> pageList(TenantQueryRequest request, ApiPageParam apiPageParam);

    TenantVO getTenantById(Long id);

    /**
     * 验证 code 是否存在
     * @param tenantId 不为空时, 不验证此条数据
     * @param code 租户编码
     * @return boolean
     */
    boolean checkCodeExists(
            Long tenantId,
            @NotBlank(message = "Code can not be blank") String code
    );

    /**
     * 租户用户
     */
//    IPage<TenantUserVO> pageTenantUserList(TenantUserQueryRequest request, ApiPageParam apiPageParam);

//    void changeUserStatus(Long tenantId, Long userId, TenantUserStatus tenantUserStatus);
}
