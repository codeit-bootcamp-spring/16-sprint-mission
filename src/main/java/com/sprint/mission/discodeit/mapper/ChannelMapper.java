package com.sprint.mission.discodeit.mapper;


import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import org.mapstruct.Mapper;

import java.time.Instant;
import java.util.List;

/*
MapStructr를 사용해 ChannelMapper를 리팩터링할 때,
데이터 조회 로직은 서비스 레이어에서 처리하고
Mapper는 매핑 로직만 담당하도록 하는 것이 좋습니다.
따라서, 현재 ChannelMapper의 데이터 조회 로직을 BasicChannelService에 구현합니다.
 */
@Mapper(componentModel = "spring")
public interface ChannelMapper {

    ChannelDto toDto(
            Channel channel,
            List<UserDto> participants,
            Instant lastMessageAt
    );
}
//import com.sprint.mission.discodeit.dto.channel.ChannelDto;
//import com.sprint.mission.discodeit.dto.channel.ChannelResponse;
//import com.sprint.mission.discodeit.dto.user.UserDto;
//import com.sprint.mission.discodeit.entity.base.BaseEntity;
//import com.sprint.mission.discodeit.entity.Channel;
//import com.sprint.mission.discodeit.repository.MessageRepository;
//import com.sprint.mission.discodeit.repository.ReadStatusRepository;
//import lombok.RequiredArgsConstructor;
//import org.springframework.stereotype.Component;
//
//import java.time.Instant;
//import java.util.List;
//import java.util.Set;
//import java.util.UUID;
//
//
//@Component
//@RequiredArgsConstructor
//public class ChannelMapper {
//    private final MessageRepository messageRepository;
//    private final ReadStatusRepository readStatusRepository;
//    private final UserMapper userMapper;
//
//    public ChannelDto toDto(Channel channel) {
//        return new ChannelDto(
//                channel.getId(),
//                channel.getType(),
//                channel.getName(),
//                channel.getDescription(),
//                this.readStatusRepository.findAllByChannelId(channel.getId()).stream()
//                        .map(r -> this.userMapper.toDto(r.getUser()))
//                        .toList(),
//                this.messageRepository.findFirstByChannelOrderByCreatedAtDesc(channel)
//                        .map(BaseEntity::getCreatedAt)
//                        .orElse(null)
//        );
//    }
//
//    public ChannelDto toDto(Channel channel, List<UserDto> participants, Instant lastMessageAt) {
//        return new ChannelDto(
//                channel.getId(),
//                channel.getType(),
//                channel.getName(),
//                channel.getDescription(),
//                participants,
//                lastMessageAt
//        );
//    }
//
//    public ChannelResponse toChannelResponse(Channel channel,
//                                             Set<UUID> participantIds,
//                                             Instant lastMessageAt) {
//        return new ChannelResponse(
//                channel.getId(),
//                channel.getType(),
//                channel.getName(),
//                channel.getDescription(),
//                participantIds,
//                lastMessageAt
//        );
//    }
//
//    /*
//    public PrivateChannelResponseByUserId toPrivateChannelResponseByUserId(
//            Channel channel,
//            Set<UUID> participantIds,
//            Instant lastMessageAt
//    ) {
//        return new PrivateChannelResponseByUserId(
//                channel.getId(),
//                channel.getType(),
//                channel.getName(),
//                channel.getDescription(),
//                participantIds,
//                lastMessageAt
//        );
//    }
//
//    public PublicChannelResponse toPublicChannelResponse(
//            Channel channel,
//            Instant lastMessageAt
//    ) {
//        return new PublicChannelResponse(
//                channel.getId(),
//                channel.getType(),
//                channel.getName(),
//                channel.getDescription(),
//                lastMessageAt
//        );
//    }
//     */
//}
