package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChannelService {

    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final MessageService messageService;
    private final ChannelMapper mapper;
    private final UserMapper userMapper;

    @Transactional
    public ChannelDto createPublic(
            PublicChannelCreateRequest request
    ) {
        if (request == null
                || request.name() == null
                || request.name().isBlank()
                || request.name().length() > 100) {
            throw new IllegalArgumentException(
                    "채널 이름이 올바르지 않습니다."
            );
        }

        String name = request.name().trim();

        checkPublicDuplicate(name, null);

        Channel channel = channelRepository.save(
                new Channel(
                        ChannelType.PUBLIC,
                        name,
                        request.description()
                )
        );

        return toDto(channel);
    }

    @Transactional
    public ChannelDto createPrivate(
            PrivateChannelCreateRequest request
    ) {
        if (request == null
                || request.participantIds() == null
                || request.participantIds().isEmpty()
                || request.participantIds().contains(null)) {
            throw new IllegalArgumentException(
                    "참여자 ID가 필요합니다."
            );
        }

        Channel channel = channelRepository.save(
                new Channel(
                        ChannelType.PRIVATE,
                        null,
                        null
                )
        );

        List<UUID> participantIds = request.participantIds()
                .stream()
                .distinct()
                .toList();

        for (UUID userId : participantIds) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "사용자를 찾을 수 없습니다."
                    ));

            ReadStatus readStatus = new ReadStatus(
                    user,
                    channel,
                    Instant.now()
            );

            readStatusRepository.save(readStatus);
        }

        return toDto(channel);
    }

    @Transactional(readOnly = true)
    public List<ChannelDto> findAll(UUID userId) {
        if (userId == null
                || !userRepository.existsById(userId)) {
            throw new ResourceNotFoundException(
                    "사용자를 찾을 수 없습니다."
            );
        }

        List<Channel> channels =
                channelRepository.findAccessible(
                        userId,
                        ChannelType.PUBLIC
                );

        return toDtos(channels);
    }

    @Transactional
    public ChannelDto update(
            UUID channelId,
            PublicChannelUpdateRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "채널 수정 정보가 필요합니다."
            );
        }

        Channel channel = requireChannel(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new IllegalArgumentException(
                    "PRIVATE 채널은 수정할 수 없습니다."
            );
        }

        String name = request.newName() == null
                ? channel.getName()
                : request.newName().trim();

        String description = request.newDescription() == null
                ? channel.getDescription()
                : request.newDescription();

        if (name == null
                || name.isBlank()
                || name.length() > 100) {
            throw new IllegalArgumentException(
                    "채널 이름이 올바르지 않습니다."
            );
        }

        checkPublicDuplicate(name, channelId);

        channel.update(name, description);

        return toDto(channel);
    }

    @Transactional
    public void delete(UUID channelId) {
        Channel channel = requireChannel(channelId);

        // 채널에 속한 메시지와 첨부파일을 먼저 삭제한다.
        messageService.deleteAllByChannel(channelId);

        // 메시지 삭제가 DB에 반영된 후 채널을 삭제한다.
        channelRepository.delete(channel);
    }

    private Channel requireChannel(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "채널을 찾을 수 없습니다."
                ));
    }

    private void checkPublicDuplicate(
            String name,
            UUID excludeId
    ) {
        boolean duplicate = channelRepository
                .findAllByType(ChannelType.PUBLIC)
                .stream()
                .anyMatch(channel ->
                        !channel.getId().equals(excludeId)
                                && channel.getName()
                                .equalsIgnoreCase(name)
                );

        if (duplicate) {
            throw new IllegalArgumentException(
                    "이미 존재하는 채널 이름입니다."
            );
        }
    }

    private ChannelDto toDto(Channel channel) {
        return toDtos(List.of(channel)).get(0);
    }

    private List<ChannelDto> toDtos(
            List<Channel> channels
    ) {
        if (channels.isEmpty()) {
            return List.of();
        }

        List<UUID> channelIds = channels.stream()
                .map(Channel::getId)
                .toList();

        Map<UUID, List<UserDto>> participantsByChannel =
                new HashMap<>();

        List<ReadStatus> readStatuses =
                readStatusRepository.findAllByChannel_IdIn(
                        channelIds
                );

        for (ReadStatus status : readStatuses) {
            UUID channelId = status.getChannel().getId();

            participantsByChannel.computeIfAbsent(
                    channelId,
                    id -> new ArrayList<>()
            ).add(
                    userMapper.toDto(
                            status.getUser()
                    )
            );
        }

        Map<UUID, Instant> lastMessageAtByChannel =
                new HashMap<>();

        List<Object[]> lastMessageTimes =
                messageRepository.findLastMessageTimesByChannelIds(
                        channelIds
                );

        for (Object[] row : lastMessageTimes) {
            lastMessageAtByChannel.put(
                    (UUID) row[0],
                    (Instant) row[1]
            );
        }

        return channels.stream()
                .map(channel -> mapper.toDto(
                        channel,
                        participantsByChannel.getOrDefault(
                                channel.getId(),
                                List.of()
                        ),
                        lastMessageAtByChannel.get(
                                channel.getId()
                        )
                ))
                .toList();
    }
}