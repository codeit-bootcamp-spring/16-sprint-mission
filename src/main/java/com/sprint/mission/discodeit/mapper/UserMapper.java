package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring", uses = BinaryContentMapper.class)
public abstract class UserMapper {

  @Autowired
  protected UserStatusRepository userStatusRepository;

  @Mapping(target = "online", expression = "java(isOnline(user))")
  public abstract UserDto toDto(User user);

  protected boolean isOnline(User user) {
    return userStatusRepository
            .findByUserId(user.getId())
            .map(UserStatus::isOnline)
            .orElse(false);
  }
}
