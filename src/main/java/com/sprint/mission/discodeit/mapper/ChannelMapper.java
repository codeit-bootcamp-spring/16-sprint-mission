package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring")
public abstract class ChannelMapper {

    @Autowired
    protected MessageRepository messageRepository;

    @Autowired
    protected ReadStatusRepository readStatusRepository;

    @Autowired
    protected UserMapper userMapper;

    @Mapping(target = "participants", expression = "java(getParticipants(channel))")
    @Mapping(target = "lastMessageAt", expression = "java(getLastMessageAt(channel))")
    public abstract ChannelDto channelToChannelDto(Channel channel);

    @Mapping(target = "participants", source = "participants")
    @Mapping(target = "lastMessageAt", source = "lastMessageAt")
    public abstract ChannelDto channelToChannelDto(
            Channel channel,
            List<UserDto> participants,
            Instant lastMessageAt
    );

    public List<ChannelDto> channelsToChannelDtos(
            List<Channel> channels
    ) {
        if (channels == null || channels.isEmpty()) {
            return List.of();
        }

        List<UUID> channelIds = channels.stream()
                .map(Channel::getId)
                .toList();

        Map<UUID, List<UserDto>> participantsMap =
                readStatusRepository.findByChannelIdIn(channelIds)
                        .stream()
                        .collect(Collectors.groupingBy(
                                readStatus -> readStatus.getChannel().getId(),
                                Collectors.mapping(
                                        readStatus -> userMapper.userToUserDto(
                                                readStatus.getUser()
                                        ),
                                        Collectors.toList()
                                )
                        ));

        Map<UUID, Instant> lastMessageAtMap =
                messageRepository.findLastMessageAtByChannelIds(channelIds)
                        .stream()
                        .collect(Collectors.toMap(
                                row -> (UUID) row[0],
                                row -> (Instant) row[1]
                        ));

        return channels.stream()
                .map(channel -> channelToChannelDto(
                        channel,
                        participantsMap.getOrDefault(
                                channel.getId(), List.of()
                        ),
                        lastMessageAtMap.get(channel.getId())
                ))
                .toList();
    }

    protected List<UserDto> getParticipants(Channel channel) {
        return readStatusRepository.findByChannelId(channel.getId())
                .stream()
                .map(ReadStatus::getUser)
                .map(userMapper::userToUserDto)
                .toList();
    }

    protected Instant getLastMessageAt(Channel channel) {
        return messageRepository
                .findFirstByChannelIdOrderByCreatedAtDesc(channel.getId())
                .map(Message::getCreatedAt)
                .orElse(null);
    }
}
