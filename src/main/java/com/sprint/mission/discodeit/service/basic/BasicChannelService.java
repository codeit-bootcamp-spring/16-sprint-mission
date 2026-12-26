package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.PrivateChannelMinimumParticipantsException;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class BasicChannelService implements ChannelService {

    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final MessageService messageService;
    private final UserDtoReader userDtoReader;
    private final ChannelMapper channelMapper;

    @Override
    public ChannelDto createPublic(PublicChannelCreateRequest request) {
        if (request == null) {
            throw new InvalidInputException("공개 채널 생성 요청은 null일 수 없습니다.");
        }
        log.debug("채널 생성 처리 channelType={}", ChannelType.PUBLIC);
        Channel channel = channelRepository.save(new Channel(ChannelType.PUBLIC, request.name(), request.description()));
        return channelMapper.toDto(channel, null, List.of(), Map.of());
    }

    @Override
    public ChannelDto createPrivate(PrivateChannelCreateRequest request) {
        if (request == null || request.participantUserIds() == null) {
            throw new PrivateChannelMinimumParticipantsException();
        }

        List<UUID> participantIds = new LinkedHashSet<>(request.participantUserIds()).stream().toList();
        if (participantIds.stream().anyMatch(Objects::isNull)) {
            throw new InvalidInputException("참여자 ID는 null일 수 없습니다.");
        }
        if (participantIds.size() < 2) {
            throw new PrivateChannelMinimumParticipantsException();
        }

        Map<UUID, User> participants = userRepository.findAllById(participantIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        for (UUID participantId : participantIds) {
            if (!participants.containsKey(participantId)) {
                throw new ResourceNotFoundException("참여자를 찾을 수 없습니다: " + participantId);
            }
        }

        log.debug("채널 생성 처리 channelType={} participantCount={}", ChannelType.PRIVATE, participantIds.size());
        Channel channel = channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));
        Instant createdAt = Instant.now();
        for (UUID participantId : participantIds) {
            readStatusRepository.save(new ReadStatus(participants.get(participantId), channel, createdAt));
        }
        return channelMapper.toDto(channel, null, participantIds, userDtoReader.findByIds(participantIds));
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto findById(UUID id) {
        Channel channel = findChannelOrThrow(id);
        List<UUID> participants = channel.getType() == ChannelType.PRIVATE
                ? readStatusRepository.findParticipantsByChannelIds(List.of(id)).stream()
                        .map(ReadStatusRepository.ChannelParticipant::getUserId).toList()
                : List.of();
        Instant latest = messageRepository.findLatestByChannelIds(List.of(id)).stream()
                .findFirst()
                .map(MessageRepository.LatestMessage::getCreatedAt)
                .orElse(null);
        return channelMapper.toDto(channel, latest, participants, userDtoReader.findByIds(participants));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> findAllByUserId(UUID userId) {
        Map<UUID, Channel> visible = new LinkedHashMap<>();
        channelRepository.findAllByType(ChannelType.PUBLIC)
                .forEach(channel -> visible.put(channel.getId(), channel));
        for (Channel channel : readStatusRepository.findChannelsByUserId(userId)) {
            visible.putIfAbsent(channel.getId(), channel);
        }
        if (visible.isEmpty()) {
            return List.of();
        }

        var latest = messageRepository.findLatestByChannelIds(visible.keySet()).stream()
                .collect(Collectors.toMap(MessageRepository.LatestMessage::getChannelId,
                        MessageRepository.LatestMessage::getCreatedAt));
        List<UUID> privateIds = visible.values().stream()
                .filter(channel -> channel.getType() == ChannelType.PRIVATE)
                .map(Channel::getId)
                .toList();
        Map<UUID, List<UUID>> participants = privateIds.isEmpty()
                ? Map.of()
                : readStatusRepository.findParticipantsByChannelIds(privateIds).stream()
                        .collect(Collectors.groupingBy(ReadStatusRepository.ChannelParticipant::getChannelId,
                                Collectors.mapping(ReadStatusRepository.ChannelParticipant::getUserId, Collectors.toList())));

        List<UUID> participantIds = participants.values().stream().flatMap(List::stream).distinct().toList();
        Map<UUID, UserDto> users = userDtoReader.findByIds(participantIds);
        return visible.values().stream()
                .map(channel -> channelMapper.toDto(channel, latest.get(channel.getId()),
                        participants.getOrDefault(channel.getId(), List.of()), users))
                .toList();
    }

    @Override
    public void update(ChannelUpdateRequest request) {
        if (request == null) {
            throw new InvalidInputException("채널 수정 요청은 null일 수 없습니다.");
        }
        log.debug("채널 수정 처리 channelId={}", request.channelId());
        Channel channel = findChannelOrThrow(request.channelId());
        if (channel.getType() == ChannelType.PRIVATE) {
            throw new PrivateChannelUpdateException(channel.getId());
        }
        String name = request.name() == null ? channel.getName() : request.name();
        String description = request.description() == null ? channel.getDescription() : request.description();
        channel.update(name, description);
    }

    @Override
    public void delete(UUID id) {
        log.debug("채널 삭제 처리 channelId={}", id);
        Channel channel = findChannelOrThrow(id);
        messageService.deleteAllByChannelId(id);
        channelRepository.delete(channel);
    }

    private Channel findChannelOrThrow(UUID id) {
        return channelRepository.findById(id)
                .orElseThrow(() -> new ChannelNotFoundException(id));
    }
}
