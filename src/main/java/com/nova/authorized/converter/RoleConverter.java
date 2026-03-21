package com.nova.authorized.converter;

import com.nova.authorized.entity.dto.role.RoleCreateRequest;
import com.nova.authorized.entity.dto.role.RoleUpdateRequest;
import com.nova.authorized.entity.po.Role;
import com.nova.authorized.entity.vo.RoleVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface RoleConverter {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", source = "tenantId")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Role toRole(Long tenantId, RoleCreateRequest dto);

//    @Mapping(target = "id", source = "dto.id")
//    @Mapping(target = "tenantId", ignore = true)
//    @Mapping(target = "username", source = "dto.username")
//    @Mapping(target = "password", ignore = true)
//    @Mapping(target = "status", source = "dto.status")
//    @Mapping(target = "createdAt", ignore = true)
//    @Mapping(target = "updatedAt", ignore = true)
//    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
//    User toUser(UserUpdateRequest dto);


    @Mapping(target = "tenantId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Role toRole(Long tenantId, RoleUpdateRequest dto);

    RoleVO toRoleVO(Role po);

    default List<RoleVO> toRoleVO(List<Role> entities) {
        return entities.stream().map(this::toRoleVO).collect(Collectors.toList());
    }

}
