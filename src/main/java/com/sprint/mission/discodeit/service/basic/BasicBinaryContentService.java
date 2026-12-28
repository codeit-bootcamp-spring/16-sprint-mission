package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentReadException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class BasicBinaryContentService implements BinaryContentService {
    private final BinaryContentRepository binaryContentRepository;
    private final UserRepository userRepository;
    private final BinaryContentStorage storage;
    private final BinaryContentMapper mapper;

    @Override
    public BinaryContentDto create(MultipartFile createRequest) {
        BinaryContent binaryContent = createAndSaveEntityFromMultipartFile(createRequest);
        return mapper.toDto(binaryContent);
    }

    @Override
    public BinaryContent createAndSaveEntityFromMultipartFile(MultipartFile multipartFile) {
        String fileName = multipartFile.getOriginalFilename();
        Long size = multipartFile.getSize();
        String contentType = multipartFile.getContentType();

        log.debug("[BinaryContent] 파일 저장 시작 - fileName={}, size={}bytes, contentType={}",
                fileName, size, contentType);

        BinaryContent binaryContent = new BinaryContent(fileName, size, contentType);
        BinaryContent savedBinaryContent = binaryContentRepository.save(binaryContent);

        try {
            storage.put(savedBinaryContent.getId(), multipartFile.getBytes());
        } catch (IOException e) {
            throw BinaryContentReadException.of(fileName, e);
        }

        log.info("[BinaryContent] 파일 저장 완료 - id={}, fileName={}, size={}bytes",
                savedBinaryContent.getId(), fileName, size);
        return savedBinaryContent;
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContentDto findById(UUID id) {
        log.debug("[BinaryContent] 단건 조회 요청 - id={}", id);

        BinaryContent binaryContent = binaryContentRepository.findById(id)
                .orElseThrow(() -> BinaryContentNotFoundException.withId(id));
        return mapper.toDto(binaryContent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAll() {
        log.debug("[BinaryContent] 전체 목록 조회 요청");

        List<BinaryContentDto> results =  binaryContentRepository.findAll()
                .stream()
                .map(mapper::toDto)
                .toList();

        log.debug("[BinaryContent] 전체 목록 조회 완료 - count={}", results.size());
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllByIdIn(List<UUID> binaryContentIds) {
        List<UUID> distinctIds = new ArrayList<>(new LinkedHashSet<>(binaryContentIds));

        log.debug("[BinaryContent] 다건 조회 요청 - requestedCount={}, distinctCount={}",
                binaryContentIds.size(), distinctIds.size());

        List<BinaryContent> binaryContents = binaryContentRepository.findAllById(distinctIds);
        if (binaryContents.size() != distinctIds.size()) {
            throw BinaryContentNotFoundException.withIds(distinctIds);
        }

        return binaryContents
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public void delete(UUID id) {
        log.debug("[BinaryContent] 파일 삭제 시작 - id={}", id);

        BinaryContent binaryContent = binaryContentRepository.findById(id)
                .orElseThrow(() -> BinaryContentNotFoundException.withId(id));

        userRepository.findByProfileId(id).ifPresent(user -> {
            user.setProfile(null);
            log.debug("[BinaryContent] 연관된 사용자 프로필 이미지 참조 해제 - userId={}, binaryContentId={}",
                    user.getId(), id);
        });

        binaryContentRepository.delete(binaryContent);

        log.info("[BinaryContent] 파일 삭제 완료 - id={}, fileName={}", id, binaryContent.getFileName());
    }
}
