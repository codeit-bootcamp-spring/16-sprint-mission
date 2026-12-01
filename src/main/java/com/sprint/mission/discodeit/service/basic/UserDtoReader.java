package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserDtoReader {
    private final UserRepository userRepository;

    UserDto findById(UUID id) {
        return userRepository.findSummariesByIds(List.of(id)).stream()
                .findFirst()
                .map(this::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("사용자를 찾을 수 없습니다."));
    }

    List<UserDto> findAll() {
        return userRepository.findAllSummaries().stream().map(this::toDto).toList();
    }

    Map<UUID, UserDto> findByIds(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userRepository.findSummariesByIds(ids).stream()
                .map(this::toDto)
                .collect(Collectors.toMap(UserDto::id, Function.identity()));
    }

    private UserDto toDto(UserRepository.UserSummary user) {
        BinaryContentDto profile = user.getProfileId() == null ? null
                : new BinaryContentDto(user.getProfileId(), user.getFileName(), user.getSize(), user.getContentType(), null);
        return new UserDto(user.getId(), user.getUsername(), user.getEmail(), profile,
                UserStatus.isOnline(user.getLastActiveAt()), user.getCreatedAt(), user.getUpdatedAt());
    }
}
