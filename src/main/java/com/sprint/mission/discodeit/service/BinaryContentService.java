package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

@Service
@RequiredArgsConstructor
public class BinaryContentService {

    private static final Logger log =
            LoggerFactory.getLogger(BinaryContentService.class);

    private final BinaryContentRepository repository;
    private final BinaryContentStorage storage;
    private final BinaryContentMapper mapper;

    @Transactional
    public BinaryContent save(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw new IllegalArgumentException(
                    "파일이 비어 있습니다."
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
            throw new IllegalStateException(
                    "파일을 읽을 수 없습니다.",
                    exception
            );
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

        storage.put(fileId, bytes);

        return entity;
    }

    @Transactional(readOnly = true)
    public BinaryContentDto find(UUID id) {
        BinaryContent entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "첨부파일을 찾을 수 없습니다."
                ));

        return mapper.toDto(entity);
    }

    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllByIdIn(
            List<UUID> ids
    ) {
        if (ids == null) {
            throw new IllegalArgumentException(
                    "첨부파일 ID가 필요합니다."
            );
        }

        return repository.findAllById(ids)
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResponseEntity<? extends Resource> download(
            UUID id
    ) {
        return storage.download(find(id));
    }

    public void deleteMetadata(BinaryContent entity) {
        if (entity == null) {
            return;
        }

        requireTransaction();

        repository.delete(entity);
        scheduleFileDeletion(entity.getId());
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
                        if (status
                                != TransactionSynchronization.STATUS_COMMITTED) {
                            deleteFileSafely(fileId);
                        }
                    }
                }
        );
    }

    private void requireTransaction() {
        if (!TransactionSynchronizationManager
                .isActualTransactionActive()
                || !TransactionSynchronizationManager
                .isSynchronizationActive()) {

            throw new IllegalStateException(
                    "활성화된 트랜잭션이 필요합니다."
            );
        }
    }

    private void deleteFileSafely(UUID fileId) {
        try {
            storage.delete(fileId);
        } catch (RuntimeException exception) {
            log.error(
                    "파일 삭제 실패. fileId={}",
                    fileId,
                    exception
            );
        }
    }
}