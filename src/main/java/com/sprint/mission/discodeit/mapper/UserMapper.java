package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.user.UserResponse;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(
        componentModel = "spring",
        uses = BinaryContentMapper.class // 다른 매퍼를 매핑에 활용합니다.
)
public interface UserMapper {

    @Mapping(
            source = "userStatus",
            target = "online",
            // 특정 커스텀 매핑 메서드를 지정합니다.
            qualifiedByName = "resolvedOnlineStatus")
    UserDto toDto(User user);
    // MapStruct는 프로퍼티의 값을 가져와 매핑할 수는 있지만,
    // updateOnlineStatus()를 먼저 호출해야 한다는 사실까지 알아서 판단하지는 못합니다.
    // 따라서 커스텀 매핑 메서드를 정의하여, DTO를 생성하는 매퍼 내부에서 실행하게 하여 online 값을
    // 할당하게 해야합니다.

    // MapStruct는 toDto()의 구현체를 실행하는 도중,
    // online 프로퍼티를 매핑할 때 커스텀 매핑 메서드를 호출하여 값을 할당합니다.
    @Named("resolvedOnlineStatus") // 커스텀 매핑 메서드에 이름 부여합니다.
    default Boolean resolveOnlineStatus(UserStatus userStatus) {
        if (userStatus == null) {
            return false;
        }

        userStatus.updateOnlineStatus();
        return userStatus.isOnline();
    }
    /*
    참고로, qualifiedByName과 @Named에 지정한 문자열은 서로 일치해야 하지만,
    실제 메서드 이름인 resolveOnlineStatus()와는 일치하지 않아도 됩니다.
     */

    @Mapping(source = "user.id", target = "id")
    @Mapping(source = "user.createdAt", target = "createdAt")
    @Mapping(source = "user.updatedAt", target = "updatedAt")
    @Mapping(source = "user.profile.id", target = "profileId")
    @Mapping(source = "userStatus.online", target = "online")
    UserResponse toUserResponse(User user, UserStatus userStatus);
}

/*
import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.user.UserResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserMapper {
    private final BinaryContentMapper binaryContentMapper;

    public UserDto toDto(User user) {
        BinaryContentDto profile = null;
        Boolean online = false;

        if (user.getProfile() != null) {
            profile = this.binaryContentMapper.toDto(user.getProfile());
        }

        if (user.getUserStatus() != null) {
            user.getUserStatus().updateOnlineStatus();
            online = user.getUserStatus().isOnline();
        }

        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                profile,
                online
        );
    }

    public UserResponse toUserResponse(User user, UserStatus userStatus) {
        UUID profileId = null;

        if (user.getProfile() != null) {
            profileId = user.getProfile().getId();
        }

        return new UserResponse(
                user.getId(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getUsername(),
                userStatus.isOnline(),
                user.getEmail(),
                profileId
        );
    }
}
 */