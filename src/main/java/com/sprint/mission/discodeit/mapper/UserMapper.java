package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;

import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserMapper {

    // 프로필 이미지의 DTO 변환을 담당하는 Mapper
    private final BinaryContentMapper binaryContentMapper;

    // User 엔티티를 UserDto로 변환한다.
    public UserDto toDto(User user) {

        // 사용자가 존재하지 않으면 null을 반환한다.
        if (user == null) {
            return null;
        }

        // 사용자 상태 객체를 조회한다.
        UserStatus userStatus = user.getStatus();

        // 사용자 상태가 존재하지 않으면 예외를 발생시킨다.
        if (userStatus == null) {
            throw new ResourceNotFoundException(
                    "유저 상태를 찾을 수 없습니다.");
        }

        // 사용자 정보와 연관 객체를 DTO로 변환한다.
        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                binaryContentMapper.toDto(user.getProfile()),
                userStatus.isOnline()
        );
    }
}
