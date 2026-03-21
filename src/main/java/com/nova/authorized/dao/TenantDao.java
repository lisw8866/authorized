package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.entity.dto.tenant.TenantQueryRequest;
import com.nova.authorized.entity.po.Tenant;
import com.nova.authorized.entity.vo.TenantVO;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TenantDao extends BaseMapper<Tenant>  {

    Page<TenantVO> pageList(@Param("params") TenantQueryRequest request, Page<Tenant> page);
}
