package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicBinaryContentService implements BinaryContentService {
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;
    private final BinaryContentMapper binaryContentMapper;

    @Override
    @Transactional
    public BinaryContent create(BinaryContentDto.Request request) {
        log.debug("파일 생성 시작: size={}, contentType={}", request.getSize(), request.getContentType());
        BinaryContent binaryContent = binaryContentRepository.save(
                new BinaryContent(request.getFilename(), request.getSize(), request.getContentType()));
        binaryContentStorage.put(binaryContent.getId(), request.getBytes());
        return binaryContent;
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContentDto.Response find(UUID contentId) {
        BinaryContent binaryContent = binaryContentRepository.findById(contentId)
                .orElseThrow(() -> new BinaryContentNotFoundException(Map.of("contentId", contentId)));
        log.debug("파일 조회 완료: contentId={}", contentId);
        return binaryContentMapper.toDto(binaryContent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto.Response> findAllByIdIn(List<UUID> contentIds) {
        // id마다 조회하지 않고 IN 쿼리 한 번으로 가져온 뒤, 요청 순서대로 돌려주고 없는 id는 404
        Map<UUID, BinaryContent> found = binaryContentRepository.findAllById(contentIds).stream()
                .collect(Collectors.toMap(BinaryContent::getId, Function.identity()));
        List<BinaryContent> binaryContents = contentIds.stream()
                .map(id -> Optional.ofNullable(found.get(id))
                        .orElseThrow(() -> new BinaryContentNotFoundException(Map.of("contentId", id))))
                .toList();
        log.debug("파일 목록 조회 완료: contentCount={}", binaryContents.size());
        return binaryContentMapper.toDtoList(binaryContents);
    }

    @Override
    @Transactional
    public void delete(UUID contentId) {
        log.debug("파일 삭제 시작: contentId={}", contentId);
        if (!binaryContentRepository.existsById(contentId)) {
            throw new BinaryContentNotFoundException(Map.of("contentId", contentId));
        }
        binaryContentRepository.deleteById(contentId);
        log.info("파일 삭제 완료: contentId={}", contentId);
    }
}
