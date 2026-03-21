package com.nova.authorized.converter;

import com.nova.authorized.entity.dto.workspace.WorkspaceCreateRequest;
import com.nova.authorized.entity.po.Workspace;
import com.nova.authorized.entity.vo.WorkspaceVO;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring")
public interface WorkspaceConverter {


    @Mapping(target = "tenantId", source = "tenantId")
    @Mapping(target = "code", source = "dto.code")
    @Mapping(target = "name", source = "dto.name")
    @BeanMapping(ignoreByDefault = true, nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    Workspace toWorkspace(Long tenantId, WorkspaceCreateRequest dto);

    WorkspaceVO toVO(Workspace po);

    default List<WorkspaceVO> toVOList(List<Workspace> entities) {
        return entities.stream().map(this::toVO).toList();
    }
}
