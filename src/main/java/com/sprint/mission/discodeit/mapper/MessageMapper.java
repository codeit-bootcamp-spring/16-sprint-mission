package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.Message;

import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

// MapStruct를 통해 Message 엔티티의 DTO 변환 구현체를 자동으로 생성한다.
@Mapper(
        componentModel = "spring",
        uses = {
                BinaryContentMapper.class,
                UserMapper.class
        },
        // MapStruct가 구현체를 생성할 때 생성자를 통한 의존성 주입 방식을 사용하도록 설정
        injectionStrategy = InjectionStrategy.CONSTRUCTOR
)
public interface MessageMapper {

    // Channel 엔티티의 ID를 MessageDto의 channelId 속성에 매핑한다.
    // 작성자와 첨부파일은 지정된 Mapper를 활용하여 자동으로 변환한다.
    @Mapping(source = "channel.id", target = "channelId")
    MessageDto toDto(Message message);
}
