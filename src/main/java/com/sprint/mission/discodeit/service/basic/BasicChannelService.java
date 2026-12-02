package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.channel.ChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.channel.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.request.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.response.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.response.user.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.DuplicateResourceException;
import com.sprint.mission.discodeit.exception.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.ChannelService;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BasicChannelService implements ChannelService {

    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;
    private final ReadStatusRepository readStatusRepository;
    private final BinaryContentService binaryContentService;
    private final UserMapper userMapper;

    @Override
    public ChannelDto createPublic(ChannelCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("채널 생성 요청은 필수입니다.");
        }

        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("채널 이름은 필수입니다.");
        }

        boolean duplicate = channelRepository.findAll().stream()
                .anyMatch(channel ->
                        channel.getType() == ChannelType.PUBLIC
                                && Objects.equals(channel.getName(), request.name())
                );

        if (duplicate) {
            throw new DuplicateResourceException("이미 사용 중인 채널 이름입니다.");
        }

        Channel channel = new Channel(
                request.name(),
                request.description(),
                ChannelType.PUBLIC
        );

        return toDto(channelRepository.save(channel));
    }

    @Override
    public ChannelDto createPrivate(PrivateChannelCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("비공개 채널 생성 요청은 필수입니다.");
        }

        List<UUID> participantIds = request.participantIds();

        if (participantIds == null || participantIds.isEmpty()) {
            throw new IllegalArgumentException("비공개 채널에는 참여자가 필요합니다.");
        }

        if (participantIds.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("참여자 ID는 null일 수 없습니다.");
        }

        if (participantIds.size() != participantIds.stream().distinct().count()) {
            throw new DuplicateResourceException("중복된 참여자가 있습니다.");
        }

        List<User> participants = participantIds.stream()
                .map(participantId -> userRepository.findById(participantId)
                        .orElseThrow(() ->
                                new UserNotFoundException("존재하지 않는 사용자입니다.")
                        ))
                .toList();

        Channel channel = new Channel(null, null, ChannelType.PRIVATE);
        Channel savedChannel = channelRepository.save(channel);

        for (User participant : participants) {
            readStatusRepository.save(
                    new ReadStatus(participant, savedChannel)
            );
        }

        return toDto(savedChannel);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ChannelDto> findById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        return channelRepository.findById(id)
                .map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> findAll() {
        return channelRepository.findAll().stream()
                .filter(channel -> channel.getType() == ChannelType.PUBLIC)
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> findAllByUserId(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("사용자 ID는 필수입니다.");
        }

        userRepository.findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException("존재하지 않는 사용자입니다.")
                );

        return channelRepository.findAll().stream()
                .filter(channel ->
                        channel.getType() == ChannelType.PUBLIC
                                || readStatusRepository
                                .findByUser_IdAndChannel_Id(userId, channel.getId())
                                .isPresent()
                )
                .map(this::toDto)
                .toList();
    }

    @Override
    public ChannelDto update(UUID channelId, ChannelUpdateRequest request) {
        if (channelId == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        if (request == null) {
            throw new IllegalArgumentException("채널 수정 요청은 필수입니다.");
        }

        if (request.newName() == null && request.newDescription() == null) {
            throw new IllegalArgumentException("수정할 내용이 없습니다.");
        }

        if (request.newName() != null && request.newName().isBlank()) {
            throw new IllegalArgumentException("채널 이름은 공백일 수 없습니다.");
        }

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new ChannelNotFoundException("존재하지 않는 채널입니다.")
                );

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new IllegalArgumentException("비공개 채널은 수정할 수 없습니다.");
        }

        if (request.newName() != null) {
            boolean duplicate = channelRepository.findAll().stream()
                    .anyMatch(other ->
                            !other.getId().equals(channel.getId())
                                    && other.getType() == ChannelType.PUBLIC
                                    && Objects.equals(other.getName(), request.newName())
                    );

            if (duplicate) {
                throw new DuplicateResourceException("이미 사용 중인 채널 이름입니다.");
            }
        }

        channel.update(request.newName(), request.newDescription());

        return toDto(channel);
    }

    @Override
    public void delete(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        channelRepository.findById(id)
                .orElseThrow(() ->
                        new ChannelNotFoundException("존재하지 않는 채널입니다.")
                );

        List<Message> messagesToDelete = messageRepository.findAll().stream()
                .filter(message -> id.equals(message.getChannel().getId()))
                .toList();

        for (Message message : messagesToDelete) {
            for (var attachment : message.getAttachments()) {
                binaryContentService.deleteStorageById(attachment.getId());
            }

            messageRepository.delete(message);
        }

        List<ReadStatus> readStatusesToDelete =
                readStatusRepository.findAll().stream()
                        .filter(status ->
                                id.equals(status.getChannel().getId())
                        )
                        .toList();

        for (ReadStatus status : readStatusesToDelete) {
            readStatusRepository.deleteById(status.getId());
        }

        channelRepository.deleteById(id);
    }

    @Override
    public void join(UUID channelId, UUID userId) {
        if (channelId == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        if (userId == null) {
            throw new IllegalArgumentException("사용자 ID는 필수입니다.");
        }

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new ChannelNotFoundException("존재하지 않는 채널입니다.")
                );

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException("존재하지 않는 사용자입니다.")
                );

        if (channel.getType() == ChannelType.PUBLIC) {
            return;
        }

        if (readStatusRepository.findByUser_IdAndChannel_Id(userId, channelId)
                .isPresent()) {
            throw new DuplicateResourceException("이미 참여 중인 채널입니다.");
        }

        readStatusRepository.save(new ReadStatus(user, channel));
    }

    @Override
    public void leave(UUID channelId, UUID userId) {
        if (channelId == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        if (userId == null) {
            throw new IllegalArgumentException("사용자 ID는 필수입니다.");
        }

        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new ChannelNotFoundException("존재하지 않는 채널입니다.")
                );

        userRepository.findById(userId)
                .orElseThrow(() ->
                        new UserNotFoundException("존재하지 않는 사용자입니다.")
                );

        if (channel.getType() == ChannelType.PUBLIC) {
            return;
        }

        ReadStatus readStatus = readStatusRepository
                .findByUser_IdAndChannel_Id(userId, channelId)
                .orElseThrow(() ->
                        new IllegalArgumentException("참여 중인 채널이 아닙니다.")
                );

        readStatusRepository.deleteById(readStatus.getId());
    }

    private ChannelDto toDto(Channel channel) {
        Instant lastMessageAt = messageRepository.findAll().stream()
                .filter(message ->
                        channel.getId().equals(message.getChannel().getId())
                )
                .map(Message::getCreatedAt)
                .filter(Objects::nonNull)
                .max(Instant::compareTo)
                .orElse(null);

        List<UserDto> participants =
                channel.getType() == ChannelType.PRIVATE
                        ? readStatusRepository.findAll().stream()
                        .filter(status ->
                                channel.getId().equals(status.getChannel().getId())
                        )
                        .map(ReadStatus::getUser)
                        .map(user -> userMapper.toDto(
                                user,
                                user.getStatus() != null
                                        && user.getStatus().isOnline()
                        ))
                        .toList()
                        : List.of();

        return new ChannelDto(
                channel.getId(),
                channel.getName(),
                channel.getDescription(),
                channel.getType(),
                channel.getCreatedAt(),
                channel.getUpdatedAt(),
                lastMessageAt,
                participants
        );
    }
}