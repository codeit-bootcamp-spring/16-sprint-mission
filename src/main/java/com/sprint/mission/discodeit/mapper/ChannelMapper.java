package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;

@Mapper(componentModel = "spring")
public abstract class ChannelMapper {
    @Autowired
    protected ReadStatusRepository readStatusRepository;
    @Autowired
    protected MessageRepository messageRepository;
    @Autowired
    protected UserMapper userMapper;

    @Mapping(target = "participants", expression = "java(mapParticipants(channel))")
    @Mapping(target = "lastMessageAt", expression = "java(mapLastMessageAt(channel))")
    public abstract ChannelDto toDto(Channel channel);

    public List<UserDto> mapParticipants(Channel channel) {
        if (channel == null) return List.of();
        return this.readStatusRepository.findAllByChannelId(channel.getId())
                .stream()
                .map(readStatus -> userMapper.toDto(readStatus.getUser()))
                .toList();
    }

    public Instant mapLastMessageAt(Channel channel) {
        return this.messageRepository.findTopByChannelIdOrderByCreatedAtDesc(channel.getId())
                .map(BaseEntity::getCreatedAt)
                .orElse(null);
    }
}
