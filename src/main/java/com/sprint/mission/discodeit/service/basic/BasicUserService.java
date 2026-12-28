package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.exception.user.DuplicateUserException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.UserService;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class BasicUserService implements UserService {
    private final BinaryContentService binaryContentService;
    private final UserRepository userRepository;
    private final UserStatusRepository userStatusRepository;
    private final ReadStatusRepository readStatusRepository;
    private final UserMapper userMapper;
    private final PageableMapper pageableMapper;

    @Override
    public UserDto create(UserCreateRequest createRequest, MultipartFile profileImage) {
        String username = createRequest.username();
        String email = createRequest.email();
        String password = createRequest.password();
        boolean hasProfileImage = (profileImage != null && !profileImage.isEmpty());

        log.debug("[User] 사용자 생성(회원가입) 시작 - username={}, hasProfileImage={}", username, hasProfileImage);

        if (userRepository.existsByUsername(username)) {
            throw DuplicateUserException.withUsername(username);
        }

        if (userRepository.existsByEmail(email)) {
            throw DuplicateUserException.withEmail(email);
        }

        User user = new User(username, email, password);

        if (hasProfileImage) {
            BinaryContent binaryContent = binaryContentService.createAndSaveEntityFromMultipartFile(profileImage);
            user.setProfile(binaryContent);
            log.debug("[User] 프로필 이미지 등록 완료 - username={}, binaryContentId={}",
                    username, binaryContent.getId());
        }
        User savedUser = userRepository.save(user);

        UserStatus userStatus = new UserStatus(savedUser, Instant.now());
        userStatusRepository.save(userStatus);

        log.info("[User] 사용자 생성(회원가입) 완료 - userId={}, username={}, hasProfileImage={}",
                savedUser.getId(), username, hasProfileImage);
        return userMapper.toDto(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto findById(UUID id) {
        log.debug("[User] 단건 조회 요청 - userId={}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> UserNotFoundException.withId(id));

        return userMapper.toDto(user);
    }

    @Transactional(readOnly = true)
    @Override
    public PageResponse<UserDto> findAll(Instant requestCursor, Pageable pageable) {
        Instant cursor = requestCursor != null ? requestCursor : Instant.now();

        log.debug("[User] 사용자 목록 조회 시작 - cursor={}, pageSize={}", cursor, pageable.getPageSize());

        Slice<User> slice = userRepository.findAllByCreatedAtLessThanOrderByCreatedAtDesc(cursor, pageable);

        log.debug("[User] 사용자 목록 조회 완료 - fetchedCount={}, hasNext={}",
                slice.getNumberOfElements(), slice.hasNext());

        return pageableMapper.toPageResponse(slice, BaseEntity::getCreatedAt, userMapper::toDto);
    }

    @Override
    public UserDto update(UUID userId, UserUpdateRequest updateRequest, MultipartFile profileImage) {
        boolean hasProfileImage = (profileImage != null && !profileImage.isEmpty());
        log.debug("[User] 사용자 정보 수정 시작 - userId={}, hasProfileImage={}", userId, hasProfileImage);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> UserNotFoundException.withId(userId));

        String newName = updateRequest.newUsername();
        String newEmail = updateRequest.newEmail();
        String newPassword = updateRequest.newPassword();

        userRepository.findByUsername(newName).ifPresent((existingUser) -> {
            if (!existingUser.getId().equals(userId)) {
                throw DuplicateUserException.withUsername(newName);
            }
        });
        userRepository.findByEmail(newEmail).ifPresent((existingUser) -> {
            if (!existingUser.getId().equals(userId)) {
                throw DuplicateUserException.withEmail(newEmail);
            }
        });

        user.update(newName, newEmail, newPassword);

        if (hasProfileImage) {
            BinaryContent binaryContent = binaryContentService.createAndSaveEntityFromMultipartFile(profileImage);
            user.setProfile(binaryContent);
            log.debug("[User] 프로필 이미지 변경 완료 - userId={}, binaryContentId={}",
                    userId, binaryContent.getId());
        }

        log.info("[User] 사용자 정보 수정 완료 - userId={}, username={}, profileUpdated={}",
                userId, user.getUsername(), hasProfileImage);
        return userMapper.toDto(user);
    }

    @Override
    public void delete(UUID id) {
        log.debug("[User] 사용자 삭제(회원탈퇴) 시작 - userId={}", id);

        User user = userRepository.findById(id)
                .orElseThrow(() -> UserNotFoundException.withId(id));

        if (user.getProfile() != null) {
            user.setProfile(null);
            log.debug("[User] 사용자 프로필 참조 해제 완료 - userId={}", id);
        }

        var readStatuses = readStatusRepository.findAllByUserId(id);
        readStatusRepository.deleteAll(readStatuses);
        userRepository.delete(user);

        log.debug("[User] 사용자 연관 읽음 상태 삭제 완료 - userId={}, deletedReadStatuses={}",
                id, readStatuses.size());
        log.info("[User] 사용자 삭제(회원탈퇴) 완료 - userId={}, username={}", id, user.getUsername());
    }
}