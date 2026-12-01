package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BinaryContentService {
    private final BinaryContentRepository repository;
    private final BinaryContentStorage storage;
    private final BinaryContentMapper mapper;

    @Transactional
    public BinaryContent save(MultipartFile upload) {
        if (upload == null || upload.isEmpty()) {
            throw new IllegalArgumentException("파일이 비어 있습니다.");
        }
        String fileName = upload.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) fileName = "unnamed";
        String type = upload.getContentType();
        if (type == null || type.isBlank()) type = "application/octet-stream";

        BinaryContent entity = repository.save(new BinaryContent(fileName, upload.getSize(), type));
        try {
            storage.put(entity.getId(), upload.getBytes());
        } catch (IOException e) {
            throw new IllegalStateException("파일을 읽을 수 없습니다.", e);
        }
        return entity;
    }

    @Transactional(readOnly = true)
    public BinaryContentDto find(UUID id) {
        return mapper.toDto(repository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("첨부파일을 찾을 수 없습니다.")));
    }

    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllByIdIn(List<UUID> ids) {
        if (ids == null) throw new IllegalArgumentException("첨부파일 ID가 필요합니다.");
        return repository.findAllById(ids).stream().map(mapper::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ResponseEntity<? extends Resource> download(UUID id) {
        return storage.download(find(id));
    }
}
