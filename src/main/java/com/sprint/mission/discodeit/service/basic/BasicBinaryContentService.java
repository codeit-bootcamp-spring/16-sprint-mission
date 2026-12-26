package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import org.springframework.http.ResponseEntity;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
public class BasicBinaryContentService implements BinaryContentService {

    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;
    private final BinaryContentMapper binaryContentMapper;

    @Override
    public BinaryContent create(BinaryContentCreateRequest request) {
        if (request == null) {
            throw new InvalidInputException("바이너리 콘텐츠 생성 요청은 null일 수 없습니다.");
        }
        byte[] data = request.data();
        if (request.fileName() == null || request.contentType() == null || data == null) {
            throw new InvalidInputException("파일 이름, 콘텐츠 타입, 데이터는 필수입니다.");
        }

        BinaryContent binaryContent = new BinaryContent(request.fileName(), request.contentType(), data.length);
        log.debug("파일 업로드 저장 처리 binaryContentId={} sizeBytes={}", binaryContent.getId(), data.length);
        binaryContentStorage.put(binaryContent.getId(), data);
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
            throw new InvalidInputException("ID 목록은 null일 수 없습니다.");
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
        binaryContentStorage.deleteAfterCommit(List.of(id));
    }

    @Override
    public void deleteUnreferencedByIds(List<UUID> ids) {
        if (ids.isEmpty()) {
            return;
        }
        binaryContentRepository.deleteUnreferencedByIds(ids);
        Set<UUID> remaining = binaryContentRepository.findAllById(ids).stream()
                .map(BinaryContent::getId)
                .collect(Collectors.toSet());
        binaryContentStorage.deleteAfterCommit(ids.stream().distinct()
                .filter(id -> !remaining.contains(id))
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContentMetadata findMetadataById(UUID id) {
        log.debug("파일 메타데이터 조회 binaryContentId={}", id);
        return binaryContentRepository.findMetadataById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "BinaryContent with id " + id + " not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentMetadata> findAllMetadataByIdIn(List<UUID> ids) {
        if (ids == null) {
            throw new InvalidInputException("ID 목록은 null일 수 없습니다.");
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
    public ResponseEntity<?> download(UUID id) {
        BinaryContentMetadata metadata = findMetadataById(id);
        return binaryContentStorage.download(binaryContentMapper.toDto(metadata));
    }
}
