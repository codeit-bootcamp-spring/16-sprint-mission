package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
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
    private final UserMapper userMapper;

    public UserDto findById(UUID id) {
        return userRepository.findSummariesByIds(List.of(id)).stream()
                .findFirst()
                .map(userMapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("사용자를 찾을 수 없습니다.", Map.of("userId", id)));
    }

    List<UserDto> findAll() {
        return userRepository.findAllSummaries().stream().map(userMapper::toDto).toList();
    }

    public Map<UUID, UserDto> findByIds(Collection<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userRepository.findSummariesByIds(ids).stream()
                .map(userMapper::toDto)
                .collect(Collectors.toMap(UserDto::id, Function.identity()));
    }
}
