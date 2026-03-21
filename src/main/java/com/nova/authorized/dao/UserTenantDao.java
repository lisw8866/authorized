package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.entity.dto.tenant.UserTenantQueryRequest;
import com.nova.authorized.entity.po.UserTenant;
import com.nova.authorized.entity.vo.TenantUserDetailVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserTenantDao extends BaseMapper<UserTenant>  {

    IPage<TenantUserDetailVO> pageDetailList(@Param("params") UserTenantQueryRequest request, Page<Object> page);

    List<TenantUserDetailVO> listDetail(@Param("params") UserTenantQueryRequest request);

    TenantUserDetailVO getDetailById(@Param("tenantId") Long tenantId, @Param("userId") Long userId);
}
