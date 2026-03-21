package com.nova.authorized.converter;

import com.nova.authorized.entity.dto.tenant.UserTenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.UserTenantUpdateRequest;
import com.nova.authorized.entity.dto.user.UserCreateRequest;
import com.nova.authorized.entity.dto.user.UserDTO;
import com.nova.authorized.entity.dto.user.UserUpdateRequest;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.po.UserTenant;
import com.nova.authorized.entity.vo.UserVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface UserTenantConverter {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    UserTenant toUserTenant(UserTenantCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    UserTenant toUserTenant(UserTenantUpdateRequest request);
}
