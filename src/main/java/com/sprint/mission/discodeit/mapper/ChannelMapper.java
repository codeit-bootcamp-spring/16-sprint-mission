package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.List;

// MapStruct를 통해 Channel 엔티티의 DTO 변환 구현체를 자동으로 생성한다.
@Mapper(componentModel = "spring")
public interface ChannelMapper {

    // TODO 4. 호출부 변경 후 인자가 하나인 toDto와 그 위의 @Mapping 두 개를 삭제한다.
    // findParticipants, findLastMessageAt, 주입 필드, setDependencies와 사용하지 않는 import를 정리한다.
    // 세 인자를 받는 toDto와 매핑은 유지한다. 구현 메서드가 없어지면 interface로 바꿔도 된다.

    // 채널 목록 조회에서 미리 조회한 참여자와 최근 메시지 시각을 전달받는다.
    // Repository를 반복 호출하지 않고 DTO로 변환하여 N+1 문제를 방지한다.
    @Mapping(target = "id", source = "channel.id")
    @Mapping(target = "type", source = "channel.type")
    @Mapping(target = "name", source = "channel.name")
    @Mapping(target = "description", source = "channel.description")
    @Mapping(target = "participants", source = "participants")
    @Mapping(target = "lastMessageAt", source = "lastMessageAt")
    ChannelDto toDto(
            Channel channel,
            List<UserDto> participants,
            Instant lastMessageAt
    );
}
