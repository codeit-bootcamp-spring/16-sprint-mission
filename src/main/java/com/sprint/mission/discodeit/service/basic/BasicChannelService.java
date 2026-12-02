package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.ChannelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@RequiredArgsConstructor
@Service
public class BasicChannelService implements ChannelService {
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final ChannelMapper channelMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public Channel create(PublicChannelCreateRequest request) {
        Channel channel = new Channel(ChannelType.PUBLIC, request.name(), request.description());
        return channelRepository.save(channel);
    }

    @Override
    @Transactional
    public ChannelDto create(PrivateChannelCreateRequest request) {
        List<UUID> participantIds = request.participantIds();
        if (participantIds == null || participantIds.isEmpty()) {
            throw new IllegalArgumentException("비공개 채널을 생성하려면 최소 1명 이상의 참여자가 지정되어야 합니다.");
        }
        List<User> participants = new ArrayList<>();
        for (UUID userId : participantIds) {
            if (userId == null) {
                throw new IllegalArgumentException("참여자 식별자(ID)는 null 일 수 없습니다.");
            }
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new NoSuchElementException("식별자가 " + userId + "인 사용자가 존재하지 않습니다."));
            participants.add(user);
        }
        Channel createdChannel = channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));

        List<ReadStatus> readStatuses = participants.stream()
                .map(user -> new ReadStatus(user, createdChannel, Instant.MIN))
                .toList();
        readStatusRepository.saveAll(readStatuses);

        return createdChannel;
    }

    @Override
    public ChannelDto find(UUID channelId) {
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new NoSuchElementException("Channel not found"));


        List<Message> messages = messageRepository.findAllByChannelId(channel.getId());
        List<ReadStatus> readStatuses = readStatusRepository.findAllByChannelId(channel.getId());

        return channelMapper.toDtoWithEntities(channel, messages, readStatuses, userMapper);
    }
}

    @Override
    public List<ChannelDto> findAllByUserId(UUID userId) {
        List<UUID> mySubscribedChannelIds = readStatusRepository.findAllByUserId(userId).stream()
                .map(ReadStatus::getChannelId)
                .toList();

        return channelRepository.findAll().stream()
                .filter(channel ->
                        channel.getType().equals(ChannelType.PUBLIC)
                                || mySubscribedChannelIds.contains(channel.getId())
                )
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public Channel update(UUID channelId, PublicChannelUpdateRequest request) {
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new NoSuchElementException("Channel with id " + channelId + " not found"));

        if (channel.getType().equals(ChannelType.PRIVATE)) {
            throw new IllegalArgumentException("Private channel cannot be updated");
        }
        channel.update(request.newName(), request.newDescription());
        return channel;
    }

    @Override
    @Transactional
    public void delete(UUID channelId) {
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new NoSuchElementException("Channel with id " + channelId + " not found"));

        List<Message> channelMessages = messageRepository.findAllByChannelId(channel.getId());
        messageRepository.deleteAll(channelMessages);

        readStatusRepository.deleteAllByChannelId(channel.getId());
        channelRepository.delete(channel);
    }


    private ChannelDto toDto(Channel channel) {
        Instant lastMessageAt = messageRepository.findAllByChannelId(channel.getId()).stream()
                .map(Message::getCreatedAt)
                .max(Comparator.naturalOrder())
                .orElse(Instant.MIN);

        List<UUID> participantIds = new ArrayList<>();
        if (channel.getType().equals(ChannelType.PRIVATE)) {
            readStatusRepository.findAllByChannelId(channel.getId()).stream()
                    .map(ReadStatus::getUserId)
                    .forEach(participantIds::add);
        }

        return new ChannelDto(
                channel.getId(),
                channel.getType(),
                channel.getName(),
                channel.getDescription(),
                participantIds,
                lastMessageAt
        );
    }
}
