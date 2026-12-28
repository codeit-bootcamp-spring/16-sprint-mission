package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.List;

// participants, lastMessageAt은 Channel 엔티티에 없는 값이라 서비스에서 조회해서 넘겨받음
@Mapper(componentModel = "spring", uses = UserMapper.class)
public interface ChannelMapper {
    @Mapping(target = "id", source = "channel.id")
    @Mapping(target = "participants", source = "participants")
    @Mapping(target = "lastMessageAt", source = "lastMessageAt")
    ChannelDto.Response toDto(Channel channel, List<User> participants, Instant lastMessageAt);

    @Mapping(target = "type", ignore = true) // 타입은 서비스가 생성 경로에 따라 정함
    Channel toEntity(ChannelDto.PublicCreateRequest request);
}
