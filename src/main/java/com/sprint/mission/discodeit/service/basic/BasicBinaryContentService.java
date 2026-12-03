package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicBinaryContentService implements BinaryContentService {
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;

    @Override
    @Transactional
    public BinaryContent create(BinaryContentDto.Request request) {
        BinaryContent binaryContent = binaryContentRepository.save(
                new BinaryContent(request.getFilename(), request.getSize(), request.getContentType()));
        binaryContentStorage.put(binaryContent.getId(), request.getBytes());
        return binaryContent;
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContent find(UUID contentId) {
        return binaryContentRepository.findById(contentId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 content가 없습니다."));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContent> findAllByIdIn(List<UUID> contentIds) {
        // id마다 조회하지 않고 IN 쿼리 한 번으로 가져온 뒤, 요청 순서대로 돌려주고 없는 id는 404
        Map<UUID, BinaryContent> found = binaryContentRepository.findAllById(contentIds).stream()
                .collect(Collectors.toMap(BinaryContent::getId, Function.identity()));
        return contentIds.stream()
                .map(id -> Optional.ofNullable(found.get(id))
                        .orElseThrow(() -> new NoSuchElementException("해당 id의 content가 없습니다.")))
                .toList();
    }

    @Override
    @Transactional
    public void delete(UUID contentId) {
        if (!binaryContentRepository.existsById(contentId)) {
            throw new NoSuchElementException("해당 id의 content가 없습니다.");
        }
        binaryContentRepository.deleteById(contentId);
    }
}
