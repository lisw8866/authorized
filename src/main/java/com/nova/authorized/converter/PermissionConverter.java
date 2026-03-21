package com.nova.authorized.converter;

import com.nova.authorized.entity.dto.permission.PermissionCreateRequest;
import com.nova.authorized.entity.dto.permission.PermissionUpdateRequest;
import com.nova.authorized.entity.po.Permission;
import com.nova.authorized.entity.vo.PermissionVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface PermissionConverter {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "resource", expression = "java(request.getResource().toUpperCase())")
    @Mapping(target = "action", expression = "java(request.getAction().toUpperCase())")
    Permission toPermission(PermissionCreateRequest request);


    Permission toPermission(PermissionUpdateRequest request);

    PermissionVO toPermissionVO(Permission po);


    default List<PermissionVO> toPermissionVO(List<Permission> entities) {
        return entities.stream().map(this::toPermissionVO).collect(Collectors.toList());
    }
}
