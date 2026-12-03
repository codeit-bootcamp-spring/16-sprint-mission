package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.BinaryContentRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicBinaryContentService implements BinaryContentService {

    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentMapper binaryContentMapper;
    private final BinaryContentStorage binaryContentStorage;

    @Override
    @Transactional
    public BinaryContent create(BinaryContentRequest request) {
        byte[] bytes = request.bytes();
        BinaryContent binaryContent = new BinaryContent(request.fileName(), request.contentType(), bytes.length);
        BinaryContent saved = binaryContentRepository.save(binaryContent);
        binaryContentStorage.put(saved.getId(), bytes);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContent findById(UUID id) {
        return binaryContentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("파일을 찾을 수 없음"));
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContentDto findDtoById(UUID id) {
        return binaryContentMapper.toDto(findById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllByIdIn(List<UUID> ids) {
        return binaryContentRepository.findAllById(ids).stream().map(binaryContentMapper::toDto).toList();
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        binaryContentRepository.delete(findById(id));
    }
}