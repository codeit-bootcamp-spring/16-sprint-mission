package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.type.ChannelType;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

// MapStruct를 통해 Channel 엔티티의 DTO 변환 구현체를 자동으로 생성한다.
@Mapper(componentModel = "spring")
public abstract class ChannelMapper {

    // 채널의 최근 메시지와 참여자 정보를 조회하기 위한 Repository
    private MessageRepository messageRepository;
    private ReadStatusRepository readStatusRepository;

    // 채널 참여자를 UserDto로 변환하기 위한 Mapper
    private UserMapper userMapper;

    // 필요한 Repository와 Mapper를 주입받는다.
    @Autowired
    public void setDependencies(
            MessageRepository messageRepository,
            ReadStatusRepository readStatusRepository,
            UserMapper userMapper) {

        this.messageRepository = messageRepository;
        this.readStatusRepository = readStatusRepository;
        this.userMapper = userMapper;
    }

    // Channel 엔티티를 ChannelDto로 변환한다.
    // 자동 매핑이 불가능한 속성은 별도의 메서드를 호출하여 매핑한다.
    @Mapping(
            target = "participants",
            expression = "java(findParticipants(channel))"
    )
    @Mapping(
            target = "lastMessageAt",
            expression = "java(findLastMessageAt(channel.getId()))"
    )
    public abstract ChannelDto toDto(Channel channel);

    // PRIVATE 채널의 참여자 정보를 조회하여 DTO 목록으로 변환한다.
    protected List<UserDto> findParticipants(Channel channel) {

        return channel.getType() == ChannelType.PRIVATE
                ? readStatusRepository
                .findAllByChannel_Id(channel.getId())
                .stream()
                .map(ReadStatus::getUser)
                .map(userMapper::toDto)
                .toList()
                : List.of();
    }

    // 해당 채널의 가장 최근 메시지 생성 시각을 조회한다.
    protected Instant findLastMessageAt(UUID channelId) {

        return messageRepository.findAllByChannel_Id(channelId)
                .stream()
                .map(Message::getCreatedAt)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }
}
