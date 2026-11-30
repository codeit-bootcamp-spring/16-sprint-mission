package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.user.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.dto.response.user.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.UserService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class BasicUserService implements UserService {

    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentService binaryContentService;
    private final UserStatusRepository userStatusRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;

    @Override
    public UserDto create(UserCreateRequest request) {
        return create(request, null);
    }

    @Override
    public UserDto create(UserCreateRequest request, MultipartFile profile) {
        if (request == null) {
            throw new IllegalArgumentException("사용자 생성 정보는 필수입니다.");
        }

        validateUnique(request.username(), request.email(), null);

        User user = new User(
                request.username(),
                request.email(),
                request.password()
        );

        if (profile != null && !profile.isEmpty()) {
            BinaryContentDto image = binaryContentService.create(profile);

            BinaryContent binaryContent = binaryContentService
                    .findEntityById(image.id())
                    .orElseThrow(() ->
                            new IllegalArgumentException("프로필 파일을 찾을 수 없습니다.")
                    );

            user.updateProfile(binaryContent);
        }

        userRepository.save(user);
        userStatusRepository.save(new UserStatus(user));

        return toDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UserDto> findById(UUID id) {
        return userRepository.findById(id).map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        return userRepository.findAll()
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public UserDto update(
            UUID userId,
            UserUpdateRequest request,
            MultipartFile profile
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("사용자를 찾을 수 없습니다.")
                );

        validateUnique(
                request.newUsername(),
                request.newEmail(),
                userId
        );

        BinaryContent newProfile = user.getProfile();

        if (profile != null && !profile.isEmpty()) {
            BinaryContentDto image = binaryContentService.create(profile);

            newProfile = binaryContentService
                    .findEntityById(image.id())
                    .orElseThrow(() ->
                            new IllegalArgumentException("프로필 파일을 찾을 수 없습니다.")
                    );

            if (user.getProfile() != null) {
                binaryContentRepository.deleteById(user.getProfile().getId());
            }
        }

        user.update(
                request.newUsername(),
                request.newEmail(),
                request.newPassword(),
                newProfile
        );

        return toDto(user);
    }

    @Override
    public void deleteById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("사용자를 찾을 수 없습니다.")
                );

        for (Message message : messageRepository.findAll()) {
            if (message.getAuthor() != null
                    && id.equals(message.getAuthor().getId())) {

                for (BinaryContent attachment : message.getAttachments()) {
                    binaryContentRepository.deleteById(attachment.getId());
                }

                messageRepository.deleteById(message.getId());
            }
        }

        for (ReadStatus readStatus : readStatusRepository.findAllByUser_Id(id)) {
            readStatusRepository.deleteById(readStatus.getId());
        }

        BinaryContent profile = user.getProfile();

        if (profile != null) {
            binaryContentRepository.deleteById(profile.getId());
        }

        userStatusRepository.findByUser_Id(id)
                .ifPresent(status ->
                        userStatusRepository.deleteById(status.getId())
                );

        userRepository.deleteById(id);
    }

    @Override
    public void addChannel(UUID userId, UUID channelId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("사용자를 찾을 수 없습니다.")
                );

        var channel = channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new IllegalArgumentException("채널을 찾을 수 없습니다.")
                );

        Optional<ReadStatus> existingReadStatus =
                readStatusRepository.findByUser_IdAndChannel_Id(userId, channelId);

        if (existingReadStatus.isPresent()) {
            throw new IllegalArgumentException("이미 참여 중인 채널입니다.");
        }

        readStatusRepository.save(new ReadStatus(user, channel));
    }

    @Override
    public void removeChannel(UUID userId, UUID channelId) {
        userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("사용자를 찾을 수 없습니다.")
                );

        ReadStatus readStatus = readStatusRepository
                .findByUser_IdAndChannel_Id(userId, channelId)
                .orElseThrow(() ->
                        new IllegalArgumentException("참여 중인 채널이 아닙니다.")
                );

        readStatusRepository.deleteById(readStatus.getId());
    }

    private UserDto toDto(User user) {
        boolean online = userStatusRepository.findByUser_Id(user.getId())
                .map(UserStatus::isOnline)
                .orElse(false);

        UUID profileId = user.getProfile() == null
                ? null
                : user.getProfile().getId();

        return new UserDto(
                user.getId(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getUsername(),
                user.getEmail(),
                profileId,
                online
        );
    }

    private void validateUnique(
            String username,
            String email,
            UUID excludeUserId
    ) {
        boolean usernameExists = userRepository.findAll()
                .stream()
                .anyMatch(user ->
                        user.getUsername().equals(username)
                                && !user.getId().equals(excludeUserId)
                );

        if (usernameExists) {
            throw new IllegalArgumentException("이미 사용 중인 사용자 이름입니다.");
        }

        boolean emailExists = userRepository.findAll()
                .stream()
                .anyMatch(user ->
                        user.getEmail().equals(email)
                                && !user.getId().equals(excludeUserId)
                );

        if (emailExists) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }
    }
}