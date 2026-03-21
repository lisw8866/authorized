package com.nova.authorized.converter;

import com.nova.authorized.entity.dto.tenant.TenantCreateRequest;
import com.nova.authorized.entity.dto.tenant.TenantUpdateRequest;
import com.nova.authorized.entity.po.Tenant;
import com.nova.authorized.entity.vo.TenantVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface TenantConverter {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Tenant toTenant(TenantCreateRequest dto);

    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Tenant toTenant(TenantUpdateRequest dto);

    TenantVO toTenantVO(Tenant po);

    default List<TenantVO> toTenantVO(List<Tenant> entities) {
        return entities.stream().map(this::toTenantVO).collect(Collectors.toList());
    }


//    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
//    void updateUserFromDto(UserUpdateRequest dto, @MappingTarget User user);

    /* ========= PO → VO ========= */

//    UserVO toVO(User user);
}
