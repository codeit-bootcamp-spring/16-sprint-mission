package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR,
        uses = BinaryContentMapper.class, injectionStrategy = InjectionStrategy.CONSTRUCTOR, imports = UserStatus.class)
public interface UserMapper {
    @Mapping(target = "online", source = "status", qualifiedByName = "online")
    UserDto toDto(User user);

    @Mapping(target = "online", expression = "java(UserStatus.isOnline(user.getLastActiveAt()))")
    @Mapping(target = "profile", source = "user", qualifiedByName = "summaryProfile")
    UserDto toDto(UserRepository.UserSummary user);

    @Named("online")
    default boolean isOnline(UserStatus status) {
        return status != null && status.isOnline();
    }
}
