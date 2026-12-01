package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;

import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

// MapStruct를 통해 User 엔티티의 DTO 변환 구현체를 자동으로 생성한다.
@Mapper(
        componentModel = "spring",
        uses = BinaryContentMapper.class,
        // MapStruct가 구현체를 생성할 때 생성자를 통한 의존성 주입 방식을 사용하도록 설정
        injectionStrategy = InjectionStrategy.CONSTRUCTOR
)
public interface UserMapper {

    // 사용자 정보와 프로필 이미지를 DTO로 변환한다.
    // 온라인 상태는 별도의 사용자 정의 메서드를 통해 매핑한다.
    @Mapping(target = "online",
            expression = "java(resolveOnline(user))")
    UserDto toDto(User user);

    // 사용자 상태를 확인하고 온라인 여부를 반환한다.
    default boolean resolveOnline(User user) {

        // 1. 사용자 상태 객체를 조회한다.
        UserStatus userStatus = user.getStatus();

        // 2. 사용자 상태가 존재하지 않으면 예외를 발생시킨다.
        if (userStatus == null) {
            throw new ResourceNotFoundException(
                    "유저 상태를 찾을 수 없습니다.");
        }

        // 3. 사용자의 온라인 상태를 반환한다.
        return userStatus.isOnline();
    }
}
