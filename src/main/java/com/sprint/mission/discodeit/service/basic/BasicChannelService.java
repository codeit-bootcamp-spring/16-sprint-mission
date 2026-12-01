package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class BasicChannelService implements ChannelService {

    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final MessageService messageService;
    private final UserDtoReader userDtoReader;

    @Override
    public ChannelDto createPublic(PublicChannelCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("공개 채널 생성 요청은 null일 수 없습니다.");
        }
        Channel channel = channelRepository.save(new Channel(ChannelType.PUBLIC, request.name(), request.description()));
        return toDto(channel, null, List.of());
    }

    @Override
    public ChannelDto createPrivate(PrivateChannelCreateRequest request) {
        if (request == null || request.participantUserIds() == null || request.participantUserIds().isEmpty()) {
            throw new IllegalArgumentException("비공개 채널에는 참여자가 필요합니다.");
        }

        List<User> participants = new ArrayList<>();
        for (UUID userId : new LinkedHashSet<>(request.participantUserIds())) {
            if (userId == null) {
                throw new IllegalArgumentException("참여자 ID는 null일 수 없습니다.");
            }
            participants.add(userRepository.findById(userId)
                    .orElseThrow(() -> new IllegalArgumentException("참여자를 찾을 수 없습니다: " + userId)));
        }

        Channel channel = channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));
        Instant createdAt = Instant.now();
        for (User participant : participants) {
            readStatusRepository.save(new ReadStatus(participant, channel, createdAt));
        }
        List<UUID> participantIds = participants.stream().map(User::getId).toList();
        return toDto(channel, null, resolveParticipants(participantIds, userDtoReader.findByIds(participantIds)));
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto findById(UUID id) {
        Channel channel = findChannelOrThrow(id);
        List<UUID> participants = channel.getType() == ChannelType.PRIVATE
                ? readStatusRepository.findAllByChannel_Id(id).stream().map(ReadStatus::getUserId).toList()
                : List.of();
        Instant latest = messageRepository.findFirstByChannel_IdOrderByCreatedAtDesc(id)
                .map(Message::getCreatedAt)
                .orElse(null);
        return toDto(channel, latest, resolveParticipants(participants, userDtoReader.findByIds(participants)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> findAllByUserId(UUID userId) {
        Map<UUID, Channel> visible = new LinkedHashMap<>();
        channelRepository.findAllByType(ChannelType.PUBLIC)
                .forEach(channel -> visible.put(channel.getId(), channel));
        for (ReadStatus status : readStatusRepository.findAllByUser_Id(userId)) {
            Channel channel = status.getChannel();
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
                : readStatusRepository.findAllByChannel_IdIn(privateIds).stream()
                        .collect(Collectors.groupingBy(ReadStatus::getChannelId,
                                Collectors.mapping(ReadStatus::getUserId, Collectors.toList())));

        List<UUID> participantIds = participants.values().stream().flatMap(List::stream).distinct().toList();
        Map<UUID, UserDto> users = userDtoReader.findByIds(participantIds);
        return visible.values().stream()
                .map(channel -> toDto(channel, latest.get(channel.getId()),
                        resolveParticipants(participants.getOrDefault(channel.getId(), List.of()), users)))
                .toList();
    }

    @Override
    public void update(ChannelUpdateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("채널 수정 요청은 null일 수 없습니다.");
        }
        Channel channel = findChannelOrThrow(request.channelId());
        if (channel.getType() == ChannelType.PRIVATE) {
            throw new IllegalArgumentException("비공개 채널은 수정할 수 없습니다.");
        }
        String name = request.name() == null ? channel.getName() : request.name();
        String description = request.description() == null ? channel.getDescription() : request.description();
        channel.update(name, description);
    }

    @Override
    public void delete(UUID id) {
        Channel channel = findChannelOrThrow(id);
        messageService.deleteAllByChannelId(id);
        channelRepository.delete(channel);
    }

    private Channel findChannelOrThrow(UUID id) {
        return channelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("채널을 찾을 수 없습니다: " + id));
    }

    private List<UserDto> resolveParticipants(List<UUID> ids, Map<UUID, UserDto> users) {
        return ids.stream().map(users::get).filter(Objects::nonNull).toList();
    }

    private ChannelDto toDto(Channel channel, Instant lastMessageAt, List<UserDto> participants) {
        return new ChannelDto(channel.getId(), channel.getType(), channel.getName(), channel.getDescription(),
                channel.getCreatedAt(), channel.getUpdatedAt(), lastMessageAt, participants);
    }
}
