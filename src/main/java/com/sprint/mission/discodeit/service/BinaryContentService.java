package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;

public interface BinaryContentService {
    BinaryContentDto create(MultipartFile createRequest);

    BinaryContent createAndSaveEntityFromMultipartFile(MultipartFile multipartFile);

    BinaryContentDto findById(UUID id);

    List<BinaryContentDto> findAll();

    List<BinaryContentDto> findAllByIdIn(List<UUID> binaryContentIds);

    void delete(UUID id);
}
