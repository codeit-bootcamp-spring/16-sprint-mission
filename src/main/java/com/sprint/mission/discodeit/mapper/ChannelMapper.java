package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.type.ChannelType;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ChannelMapper {

    // 채널의 최근 메시지와 참여자 정보를 조회하기 위한 Repository
    private final MessageRepository messageRepository;
    private final ReadStatusRepository readStatusRepository;

    // 채널 참여자를 UserDto로 변환하기 위한 Mapper
    private final UserMapper userMapper;

    // Channel 엔티티를 ChannelDto로 변환한다.
    public ChannelDto toDto(Channel channel) {

        // 1. PRIVATE 채널의 참여자 정보를 조회하여 DTO로 변환한다.
        List<UserDto> participants =
                channel.getType() == ChannelType.PRIVATE
                        ? readStatusRepository
                        .findAllByChannel_Id(channel.getId())
                        .stream()
                        .map(ReadStatus::getUser)
                        .map(userMapper::toDto)
                        .toList()
                        : List.of();

        // 2. 해당 채널의 가장 최근 메시지 생성 시각을 조회한다.
        Instant lastMessageAt = findLastMessageAt(channel.getId());

        // 3. 채널 정보를 ChannelDto로 변환하여 반환한다.
        return new ChannelDto(
                channel.getId(),
                channel.getType(),
                channel.getName(),
                channel.getDescription(),
                participants,
                lastMessageAt
        );
    }

    // 해당 채널의 가장 최근 메시지 생성 시각을 조회한다.
    private Instant findLastMessageAt(UUID channelId) {

        return messageRepository.findAllByChannel_Id(channelId)
                .stream()
                .map(Message::getCreatedAt)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }
}
