package com.nova.authorized.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.nova.authorized.common.ApiPageParam;
import com.nova.authorized.entity.dto.user.*;
import com.nova.authorized.entity.vo.UserVO;
import com.nova.authorized.enums.UserStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public interface UserService {

    Long register( UserCreateRequest request);

    Long create(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            UserCreateRequest request
    );

    void updateById(Long tenantId, UserUpdateRequest dto);

    void deleteById(Long tenantId, Long id);

    IPage<UserVO> pageList(UserQueryRequest dto, ApiPageParam apiPageParam);

    void changePassword(Long tenantId, Long userId, UserPasswordChangeRequest dto);

    void changeStatus(Long id, UserStatus status);

    UserVO getDetailById(
            @NotNull(message = "Tenant ID can not be null") Long tenantId,
            @NotNull(message = "User ID can not be null") Long userId
    );

    /**
     * 验证 email 是否存在
     * @param userId 不为空时, 不验证此条数据
     * @param email 邮件地址
     * @return boolean
     */
    boolean checkEmailExists(
            Long userId,
            @NotBlank(message = "Email can not be blank") String email
    );

    /**
     * 验证 phone 是否存在
     * @param userId 不为空时, 不验证此条数据
     * @param phone 手机号
     * @return boolean
     */
    boolean checkPhoneExists(
            Long userId,
            @NotBlank(message = "Phone can not be blank") String phone
    );
}