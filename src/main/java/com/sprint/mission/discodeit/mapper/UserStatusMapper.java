package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.UserStatus;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

// MapStruct를 통해 UserStatus 엔티티의 DTO 변환 구현체를 자동으로 생성한다.
@Mapper(componentModel = "spring")
public interface UserStatusMapper {

    // User 엔티티의 ID를 UserStatusDto의 userId 속성에 매핑한다.
    @Mapping(source = "user.id", target = "userId")
    UserStatusDto toDto(UserStatus userStatus);
}
