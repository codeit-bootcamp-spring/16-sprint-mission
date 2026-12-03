package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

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
        BinaryContent binaryContent = this.createEntity(createRequest);
        return mapper.toDto(binaryContent);
    }

    @Override
    public BinaryContent createEntity(MultipartFile multipartFile) {
        String fileName = multipartFile.getOriginalFilename();
        Long size = multipartFile.getSize();
        String contentType = multipartFile.getContentType();
        BinaryContent binaryContent = new BinaryContent(fileName, size, contentType);
        this.binaryContentRepository.save(binaryContent);

        try {
            this.storage.put(binaryContent.getId(), multipartFile.getBytes());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return binaryContent;
    }

    @Override
    @Transactional(readOnly = true)
    public BinaryContentDto findById(UUID id) {
        BinaryContent binaryContent = this.binaryContentRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("바이너리 데이터가 존재하지 않습니다."));
        return mapper.toDto(binaryContent);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAll() {
        return this.binaryContentRepository.findAll()
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllByIdIn(List<UUID> binaryContentIds) {
        List<UUID> distinctIds = new ArrayList<>(new LinkedHashSet<>(binaryContentIds));

        List<BinaryContent> binaryContents = binaryContentRepository.findAllById(distinctIds);
        if (binaryContents.size() != distinctIds.size())
            throw new IllegalStateException("조회 개채들 중 존재하지 않는 바이너리 데이터가 있습니다.");

        return binaryContents
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public void delete(UUID id) {
        BinaryContent binaryContent = this.binaryContentRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("존재하지 않는 바이너리 데이터입니다."));

        this.userRepository.findByProfileId(id).ifPresent(user -> {
            user.setProfile(null);
        });

        this.binaryContentRepository.delete(binaryContent);
    }
}
