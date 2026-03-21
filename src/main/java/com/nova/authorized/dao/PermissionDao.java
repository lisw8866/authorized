package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.entity.dto.permission.PermissionQueryRequest;
import com.nova.authorized.entity.po.Permission;
import com.nova.authorized.entity.vo.PermissionVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PermissionDao extends BaseMapper<Permission>  {

    @Select("select * from sys_permission where code = #{code}")
    Permission findByCode(@Param("code") String code);

    Page<PermissionVO> pageList(@Param("tenantId") Long tenantId, @Param("params")PermissionQueryRequest request, Page<Permission> page);

    List<PermissionVO> list(@Param("tenantId") Long tenantId, @Param("params")PermissionQueryRequest request);

    List<PermissionVO> listByRoleId(@Param("roleIds") List<Long> roleIds);


}
