package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.dto.BinaryContentDownload;
import org.springframework.core.io.ByteArrayResource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class BasicBinaryContentService implements BinaryContentService {

    private final BinaryContentRepository binaryContentRepository;

    @Override
    public BinaryContent create(BinaryContentCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("바이너리 콘텐츠 생성 요청은 null일 수 없습니다.");
        }
        if (request.fileName() == null || request.contentType() == null || request.data() == null) {
            throw new IllegalArgumentException("파일 이름, 콘텐츠 타입, 데이터는 필수입니다.");
        }

        BinaryContent binaryContent = new BinaryContent(
                request.fileName(), request.contentType(), request.data()
        );
        return binaryContentRepository.save(binaryContent);
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContent findById(UUID id) {
        return binaryContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "BinaryContent with id " + id + " not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContent> findAllByIdIn(List<UUID> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("ID 목록은 null일 수 없습니다.");
        }
        if (ids.isEmpty()) {
            return List.of();
        }

        Set<UUID> requestedIds = ids.stream()
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        return binaryContentRepository.findAllById(requestedIds);
    }

    @Override
    public void delete(UUID id) {
        findMetadataById(id);
        binaryContentRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContentMetadata findMetadataById(UUID id) {
        return binaryContentRepository.findMetadataById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "BinaryContent with id " + id + " not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentMetadata> findAllMetadataByIdIn(List<UUID> ids) {
        if (ids == null) {
            throw new IllegalArgumentException("ID 목록은 null일 수 없습니다.");
        }
        List<UUID> requested = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (requested.isEmpty()) {
            return List.of();
        }
        var metadataById = binaryContentRepository.findAllMetadataByIds(requested).stream()
                .collect(Collectors.toMap(BinaryContentMetadata::id, metadata -> metadata));
        return requested.stream().map(metadataById::get).filter(Objects::nonNull).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContentDownload download(UUID id) {
        BinaryContent content = findById(id);
        return new BinaryContentDownload(BinaryContentMetadata.from(content),
                new ByteArrayResource(content.getData()));
    }
}
