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
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.channel.ChannelAlreadyExistException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.InvalidChannelOperationException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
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
    public ChannelDto createPublic(PublicChannelCreateRequest request) {
        log.debug("공개 채널 생성 시작");

        if (request == null
            || request.name() == null
            || request.name().isBlank()
            || request.name().length() > 100) {
            throw new InvalidRequestException(
                "name",
                request == null ? null : request.name()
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

        log.info(
            "공개 채널 생성 완료: channelId={}",
            channel.getId()
        );

        return toDto(channel);
    }

    @Transactional
    public ChannelDto createPrivate(PrivateChannelCreateRequest request) {
        log.debug("비공개 채널 생성 시작");

        if (request == null
            || request.participantIds() == null
            || request.participantIds().isEmpty()
            || request.participantIds().stream().anyMatch(Objects::isNull)) {
            throw new InvalidRequestException(
                "participantIds",
                "invalid participants"
            );
        }

        List<UUID> participantIds = request.participantIds()
            .stream()
            .distinct()
            .toList();

        Channel channel = channelRepository.save(
            new Channel(ChannelType.PRIVATE, null, null)
        );

        for (UUID userId : participantIds) {
            User user = userRepository.findById(userId)
                .orElseThrow(() ->
                    new UserNotFoundException(userId)
                );

            readStatusRepository.save(
                new ReadStatus(user, channel, Instant.now())
            );
        }

        log.info(
            "비공개 채널 생성 완료: channelId={}, participants={}",
            channel.getId(),
            participantIds.size()
        );

        return toDto(channel);
    }

    @Transactional(readOnly = true)
    public List<ChannelDto> findAll(UUID userId) {
        log.debug("채널 목록 조회: userId={}", userId);

        if (userId == null) {
            throw new InvalidRequestException("userId", null);
        }

        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        List<Channel> channels = channelRepository.findAccessible(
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
        log.debug("채널 수정 시작: channelId={}", channelId);

        if (request == null) {
            throw new InvalidRequestException("request", null);
        }

        Channel channel = requireChannel(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new InvalidChannelOperationException(
                "PRIVATE 채널은 수정할 수 없습니다."
            );
        }

        String name = request.newName() == null
            ? channel.getName()
            : request.newName().trim();

        String description = request.newDescription() == null
            ? channel.getDescription()
            : request.newDescription();

        if (name == null || name.isBlank()
            || name.length() > 100) {
            throw new InvalidRequestException("newName", name);
        }

        checkPublicDuplicate(name, channelId);

        channel.update(name, description);

        log.info("채널 수정 완료: channelId={}", channelId);

        return toDto(channel);
    }

    @Transactional
    public void delete(UUID channelId) {
        log.debug("채널 삭제 시작: channelId={}", channelId);

        Channel channel = requireChannel(channelId);

        messageService.deleteAllByChannel(channelId);
        channelRepository.delete(channel);

        log.info(
            "채널 삭제 완료: channelId={}",
            channelId
        );
    }

    private Channel requireChannel(UUID channelId) {
        if (channelId == null) {
            throw new InvalidRequestException("channelId", null);
        }

        return channelRepository.findById(channelId)
            .orElseThrow(() ->
                new ChannelNotFoundException(channelId)
            );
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
                    && channel.getName().equalsIgnoreCase(name)
            );

        if (duplicate) {
            throw new ChannelAlreadyExistException(name);
        }
    }

    private ChannelDto toDto(Channel channel) {
        return toDtos(List.of(channel)).get(0);
    }

    private List<ChannelDto> toDtos(List<Channel> channels) {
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
            ).add(userMapper.toDto(status.getUser()));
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
                lastMessageAtByChannel.get(channel.getId())
            ))
            .toList();
    }
}