package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.entity.dto.role.RoleQueryRequest;
import com.nova.authorized.entity.po.Role;
import com.nova.authorized.entity.vo.RoleVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoleDao extends BaseMapper<Role>  {

//    @Select("""
//        SELECT EXISTS (
//            SELECT 1
//            FROM sys_role
//            WHERE tenant_id = #{tenantId}
//              AND scope_type = #{scopeType}
//              AND scope_id = #{scopeId}
//              AND code = #{code}
//        )
//    """)
//    boolean exists(@Param("tenantId") Long tenantId, @Param("scopeType") String scopeType, @Param("scopeId") Long scopeId, @Param("code") String code);

    Page<RoleVO> pageList(@Param("params") RoleQueryRequest params, Page<Role> page);

    List<RoleVO> list(@Param("params") RoleQueryRequest params);

    RoleVO getDetailById(@Param("roleId") Long roleId);

    List<RoleVO> listByUserId(@Param("tenantId") Long tenantId, @Param("userId") Long userId);

}
