package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = BinaryContentMapper.class)
public interface UserMapper {
    @Mapping(target = "online", expression = "java(user.getUserStatus() != null && user.getUserStatus().isOnline())")
    UserDto.Response toDto(User user);

    List<UserDto.Response> toDtoList(List<User> users);

    User toEntity(UserDto.CreateRequest request);
}
