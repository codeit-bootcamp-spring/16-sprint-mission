package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring", uses = BinaryContentMapper.class)
public interface UserMapper {

  @Mapping(target = "profile", source = "profile")
  @Mapping(target = "online", expression = "java(isOnline(user))")
  UserDto toDto(User user, BinaryContentDto profile);

  default boolean isOnline(User user) {
    return user.getStatus() != null && user.getStatus().isOnline();
  }
}
