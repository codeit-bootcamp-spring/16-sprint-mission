package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;

import org.springframework.stereotype.Component;

@Component
public class BinaryContentMapper {

    // BinaryContent 엔티티를 BinaryContentDto로 변환한다.
    public BinaryContentDto toDto(BinaryContent binaryContent) {

        // 바이너리 콘텐츠가 존재하지 않으면 null을 반환한다.
        if (binaryContent == null) {
            return null;
        }

        return new BinaryContentDto(
                binaryContent.getId(),
                binaryContent.getFileName(),
                binaryContent.getSize(),
                binaryContent.getContentType(),
                binaryContent.getBytes()
        );
    }
}
