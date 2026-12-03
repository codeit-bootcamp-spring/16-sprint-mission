package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface BinaryContentMapper {
    BinaryContentDto.Response toDto(BinaryContent binaryContent);

    List<BinaryContentDto.Response> toDtoList(List<BinaryContent> binaryContents);

    @Mapping(source = "filename", target = "fileName")
    BinaryContent toEntity(BinaryContentDto.Request request);
}
