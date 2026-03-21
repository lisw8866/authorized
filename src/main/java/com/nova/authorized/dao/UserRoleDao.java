package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nova.authorized.entity.po.UserRole;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRoleDao extends BaseMapper<UserRole>  {


    @Select("SELECT * FROM sys_user_role WHERE tenant_id = #{tenantId} and user_id = #{userId}")
    List<UserRole> findByUser(@Param("tenantId") Long tenantId, @Param("userId") Long userId);
}
