package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nova.authorized.entity.po.RolePermission;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

@Repository
public interface RolePermissionDao extends BaseMapper<RolePermission>  {

    @Select("SELECT * FROM sys_role_permission where role_id = #{roleId} and permission_id = #{permissionId}")
    RolePermission findById(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);
}
