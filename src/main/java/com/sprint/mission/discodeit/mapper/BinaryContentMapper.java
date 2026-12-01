package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;

import org.mapstruct.Mapper;

// MapStruct를 사용하여 Entity와 DTO 간의 변환 구현체를 자동으로 생성한다.
// componentModel을 spring으로 설정하여 생성된 구현체를 Spring Bean으로 등록한다.
@Mapper(componentModel = "spring")
public interface BinaryContentMapper {

    // BinaryContent 엔티티의 메타 정보를 BinaryContentDto로 변환한다.
    BinaryContentDto toDto(BinaryContent binaryContent);
}
