package com.nova.authorized.converter;

import com.nova.authorized.entity.dto.user.UserCreateRequest;
import com.nova.authorized.entity.dto.user.UserDTO;
import com.nova.authorized.entity.dto.user.UserUpdateRequest;
import com.nova.authorized.entity.po.User;
import com.nova.authorized.entity.vo.UserVO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public interface UserConverter {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    User toUser(UserCreateRequest dto);

    @Mapping(target = "password", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    User toUser(UserUpdateRequest dto);

    UserVO toUserVO(User po);

    default List<UserVO> toUserVO(List<User> entities) {
        return entities.stream().map(this::toUserVO).collect(Collectors.toList());
    }

    UserDTO toUserDTO(User po);

    default List<UserDTO> toUserDTO(List<User> entities) {
        return entities.stream().map(this::toUserDTO).collect(Collectors.toList());
    }


//    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
//    void updateUserFromDto(UserUpdateRequest dto, @MappingTarget User user);

    /* ========= PO → VO ========= */

//    UserVO toVO(User user);
}
