
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.binarycontent.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface BinaryContentService {

    BinaryContentDto create(BinaryContentCreateRequest request);

    BinaryContentDto create(MultipartFile file);

    Optional<BinaryContentDto> findById(UUID id);

    Optional<BinaryContent> findEntityById(UUID id);

    List<BinaryContentDto> findAllByIdIn(List<UUID> ids);

    ResponseEntity<?> download(UUID id);

    // 첨부파일 DB 정보와 실제 파일을 모두 삭제
    void deleteById(UUID id);

    // 실제 파일만 삭제하고 DB 정보는 유지
    void deleteStorageById(UUID id);
}