package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import java.time.Instant;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring")
public abstract class ChannelMapper {

  @Autowired protected MessageRepository messageRepository;
  @Autowired protected ReadStatusRepository readStatusRepository;
  @Autowired protected UserMapper userMapper;

  @Mapping(target = "lastMessageAt", expression = "java(findLastMessageAt(channel))")
  @Mapping(target = "participantIds", expression = "java(findParticipants(channel))")
  public abstract ChannelDto toDto(Channel channel);

  protected Instant findLastMessageAt(Channel channel) {
    return messageRepository
        .findTopByChannelIdOrderByCreatedAtDesc(channel.getId())
        .map(Message::getCreatedAt)
        .orElse(null);
  }

  protected List<UserDto> findParticipants(Channel channel) {
    if (channel.getType() != ChannelType.PRIVATE) {
      return List.of();
    }
    return readStatusRepository.findAllByChannelId(channel.getId()).stream()
        .map(readStatus -> userMapper.toDto(readStatus.getUser()))
        .toList();
  }
}
