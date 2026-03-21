package com.nova.authorized.converter;

import com.nova.authorized.entity.dto.dept.DeptCreateRequest;
import com.nova.authorized.entity.po.Dept;
import com.nova.authorized.entity.vo.DeptVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface DeptConverter {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Dept toDept(DeptCreateRequest dto);

    DeptVO toVO(Dept po);

    default List<DeptVO> toVOList(List<Dept> entities) {
        return entities.stream().map(this::toVO).toList();
    }
}
