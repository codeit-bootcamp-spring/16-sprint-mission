package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ChannelMapper {

    private final MessageRepository messageRepository;
    private final ReadStatusRepository readStatusRepository;
    private final UserDtoReader userDtoReader;

    public ChannelDto toDto(Channel channel) {
        List<UUID> participants = channel.getType() == ChannelType.PRIVATE
                ? readStatusRepository.findAllByChannel_Id(channel.getId()).stream().map(ReadStatus::getUserId).toList()
                : List.of();
        Instant latest = messageRepository.findFirstByChannel_IdOrderByCreatedAtDesc(channel.getId())
                .map(Message::getCreatedAt)
                .orElse(null);
        return toDto(channel, latest, participants, userDtoReader.findByIds(participants));
    }

    public ChannelDto toDto(Channel channel, Instant lastMessageAt, List<UUID> participantIds, Map<UUID, UserDto> users) {
        List<UserDto> participants = participantIds.stream().map(users::get).filter(Objects::nonNull).toList();
        return new ChannelDto(channel.getId(), channel.getType(), channel.getName(), channel.getDescription(),
                channel.getCreatedAt(), channel.getUpdatedAt(), lastMessageAt, participants);
    }
}
