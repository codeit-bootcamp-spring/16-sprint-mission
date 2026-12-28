
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.binary.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.exception.binary.BinaryContentStorageException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BinaryContentService {

    private final BinaryContentRepository repository;
    private final BinaryContentStorage storage;
    private final BinaryContentMapper mapper;

    @Transactional
    public BinaryContent save(MultipartFile upload) {
        log.debug("파일 업로드 시작");

        if (upload == null || upload.isEmpty()) {
            throw new InvalidRequestException(
                "upload",
                "empty file"
            );
        }

        String fileName = upload.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            fileName = "unnamed";
        }

        String contentType = upload.getContentType();

        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        byte[] bytes;

        try {
            bytes = upload.getBytes();
        } catch (IOException exception) {
            log.error("업로드 파일 읽기 실패", exception);
            throw new BinaryContentStorageException("read");
        }

        BinaryContent entity = repository.save(
            new BinaryContent(
                fileName,
                upload.getSize(),
                contentType
            )
        );

        UUID fileId = entity.getId();

        registerRollbackCleanup(fileId);

        try {
            storage.put(fileId, bytes);
        } catch (RuntimeException exception) {
            log.error("파일 저장 실패: fileId={}", fileId, exception);
            throw new BinaryContentStorageException("upload");
        }

        log.info(
            "파일 업로드 완료: fileId={}, size={}",
            fileId,
            upload.getSize()
        );

        return entity;
    }

    @Transactional(readOnly = true)
    public BinaryContentDto find(UUID id) {
        BinaryContent entity = requireBinaryContent(id);
        return mapper.toDto(entity);
    }

    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllByIdIn(List<UUID> ids) {
        if (ids == null || ids.contains(null)) {
            throw new InvalidRequestException(
                "binaryContentIds",
                "invalid ids"
            );
        }

        return repository.findAllById(ids)
            .stream()
            .map(mapper::toDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public ResponseEntity<? extends Resource> download(UUID id) {
        BinaryContentDto metadata = find(id);

        log.info("파일 다운로드 요청: fileId={}", id);

        try {
            return storage.download(metadata);
        } catch (RuntimeException exception) {
            log.error("파일 다운로드 실패: fileId={}", id, exception);
            throw new BinaryContentStorageException("download");
        }
    }

    public void deleteMetadata(BinaryContent entity) {
        if (entity == null) {
            return;
        }

        requireTransaction();

        repository.delete(entity);
        scheduleFileDeletion(entity.getId());

        log.debug(
            "파일 삭제 예약: fileId={}",
            entity.getId()
        );
    }

    public void scheduleFileDeletion(UUID fileId) {
        requireTransaction();

        TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {

                @Override
                public void afterCommit() {
                    deleteFileSafely(fileId);
                }
            }
        );
    }

    private void registerRollbackCleanup(UUID fileId) {
        requireTransaction();

        TransactionSynchronizationManager.registerSynchronization(
            new TransactionSynchronization() {

                @Override
                public void afterCompletion(int status) {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) {
                        deleteFileSafely(fileId);
                    }
                }
            }
        );
    }

    private BinaryContent requireBinaryContent(UUID id) {
        if (id == null) {
            throw new InvalidRequestException(
                "binaryContentId",
                null
            );
        }

        return repository.findById(id)
            .orElseThrow(() ->
                new BinaryContentNotFoundException(id)
            );
    }

    private void requireTransaction() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()
            || !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException(
                "활성화된 트랜잭션이 필요합니다."
            );
        }
    }

    private void deleteFileSafely(UUID fileId) {
        try {
            storage.delete(fileId);
            log.info("실제 파일 삭제 완료: fileId={}", fileId);
        } catch (RuntimeException exception) {
            log.error(
                "실제 파일 삭제 실패: fileId={}",
                fileId,
                exception
            );
        }
    }
}
