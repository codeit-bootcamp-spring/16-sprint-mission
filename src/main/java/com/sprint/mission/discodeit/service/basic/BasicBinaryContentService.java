
package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.binarycontent.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class BasicBinaryContentService implements BinaryContentService {

    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;
    private final BinaryContentMapper binaryContentMapper;

    @Override
    public BinaryContentDto create(BinaryContentCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("첨부파일 생성 정보는 필수입니다.");
        }

        BinaryContent binaryContent = new BinaryContent(
                request.fileName(),
                request.contentType(),
                request.size()
        );

        BinaryContent savedContent = binaryContentRepository.save(binaryContent);

        binaryContentStorage.put(savedContent.getId(), request.data());

        return binaryContentMapper.toDto(savedContent);
    }

    @Override
    public BinaryContentDto create(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("첨부파일은 필수입니다.");
        }

        String fileName = file.getOriginalFilename();
        String contentType = file.getContentType();

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("파일 이름은 필수입니다.");
        }

        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        try {
            BinaryContent binaryContent = new BinaryContent(
                    fileName,
                    contentType,
                    file.getSize()
            );

            BinaryContent savedContent =
                    binaryContentRepository.save(binaryContent);

            binaryContentStorage.put(savedContent.getId(), file.getBytes());

            return binaryContentMapper.toDto(savedContent);

        } catch (IOException e) {
            throw new IllegalArgumentException("파일을 읽을 수 없습니다.", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BinaryContentDto> findById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("첨부파일 ID는 필수입니다.");
        }

        return binaryContentRepository.findById(id)
                .map(binaryContentMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BinaryContent> findEntityById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("첨부파일 ID는 필수입니다.");
        }

        return binaryContentRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllByIdIn(List<UUID> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("첨부파일 ID 목록은 필수입니다.");
        }

        if (ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("첨부파일 ID는 null일 수 없습니다.");
        }

        return binaryContentRepository.findAllByIdIn(ids)
                .stream()
                .map(binaryContentMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<?> download(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("첨부파일 ID는 필수입니다.");
        }

        BinaryContentDto binaryContent = binaryContentRepository.findById(id)
                .map(binaryContentMapper::toDto)
                .orElseThrow(() ->
                        new BinaryContentNotFoundException(
                                "첨부파일 정보를 찾을 수 없습니다."
                        )
                );

        return binaryContentStorage.download(binaryContent);
    }

    @Override
    public void deleteById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("첨부파일 ID는 필수입니다.");
        }

        BinaryContent binaryContent = binaryContentRepository.findById(id)
                .orElseThrow(() ->
                        new BinaryContentNotFoundException(
                                "첨부파일 정보를 찾을 수 없습니다."
                        )
                );

        binaryContentStorage.delete(binaryContent.getId());
        binaryContentRepository.delete(binaryContent);
    }

    @Override
    public void deleteStorageById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("첨부파일 ID는 필수입니다.");
        }

        BinaryContent binaryContent = binaryContentRepository.findById(id)
                .orElseThrow(() ->
                        new BinaryContentNotFoundException(
                                "첨부파일 정보를 찾을 수 없습니다."
                        )
                );

        binaryContentStorage.delete(binaryContent.getId());
    }
}