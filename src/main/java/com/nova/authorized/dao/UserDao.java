package com.nova.authorized.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.nova.authorized.entity.dto.user.UserQueryRequest;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.vo.UserVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserDao extends BaseMapper<User>  {

    @Select("SELECT * FROM sys_user WHERE email = #{emailOrPhone} OR phone = #{emailOrPhone}")
    User findUserOne(@Param("emailOrPhone") String emailOrPhone);

    Page<UserVO> pageList(@Param("params") UserQueryRequest params, Page<User> page);


    List<UserVO> list(@Param("params") UserQueryRequest params);


    UserVO getDetailById(@Param("tenantId") Long tenantId, @Param("userId") Long userId);
}
