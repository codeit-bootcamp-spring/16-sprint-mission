package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChannelMapper {
    private final MessageRepository messageRepository;
    private final ReadStatusRepository readStatusRepository;
    private final UserMapper userMapper;

    public ChannelDto toDto(Channel channel) {
        return new ChannelDto(channel.getId(), channel.getType(), channel.getName(),
                channel.getDescription(), readStatusRepository.findAllByChannel_Id(channel.getId())
                    .stream().map(ReadStatus::getUser).map(userMapper::toDto).toList(),
                messageRepository.findLastMessageAt(channel.getId()));
    }
}
