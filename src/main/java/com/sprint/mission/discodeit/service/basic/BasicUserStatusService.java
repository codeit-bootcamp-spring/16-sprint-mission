package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.userstatus.UserStatusCreateRequestDto;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusResponseDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.UserStatusService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class BasicUserStatusService implements UserStatusService {

    private final UserStatusRepository userStatusRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public UserStatusResponseDto createUserStatus(
            UserStatusCreateRequestDto dto
    ) {
        User user = findUserEntity(dto.getUserId());

        if (user.getStatus() != null) {
            throw new BusinessLogicException(
                    ExceptionCode.USER_STATUS_ALREADY_EXISTS
            );
        }

        user.createStatus();

        UserStatus savedUserStatus =
                userStatusRepository.save(user.getStatus());

        return toResponseDto(savedUserStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public UserStatusResponseDto findUserStatus(UUID userStatusId) {
        UserStatus userStatus = findUserStatusEntity(userStatusId);

        return toResponseDto(userStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserStatusResponseDto> findAllUserStatuses() {
        return userStatusRepository.findAll()
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional
    public UserStatusResponseDto updateUserStatus(UUID userStatusId) {
        UserStatus userStatus = findUserStatusEntity(userStatusId);

        userStatus.updateLastActiveAt();

        return toResponseDto(userStatus);
    }

    @Override
    @Transactional
    public UserStatusResponseDto updateUserStatusByUserId(UUID userId) {
        UserStatus userStatus = userStatusRepository.findByUserId(userId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.USER_STATUS_NOT_FOUND
                        ));

        userStatus.updateLastActiveAt();

        return toResponseDto(userStatus);
    }

    @Override
    @Transactional
    public void deleteUserStatus(UUID userStatusId) {
        UserStatus userStatus = findUserStatusEntity(userStatusId);

        userStatus.getUser().deleteStatus();
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.USER_NOT_FOUND,
                                userId
                        ));
    }

    private UserStatus findUserStatusEntity(UUID userStatusId) {
        return userStatusRepository.findById(userStatusId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.USER_STATUS_NOT_FOUND
                        ));
    }

    private UserStatusResponseDto toResponseDto(UserStatus userStatus) {
        return UserStatusResponseDto.builder()
                .id(userStatus.getId())
                .createdAt(userStatus.getCreatedAt())
                .updatedAt(userStatus.getUpdatedAt())
                .userId(userStatus.getUser().getId())
                .lastActiveAt(userStatus.getLastActiveAt())
                .online(userStatus.isOnline())
                .build();
    }
}