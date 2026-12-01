package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicBinaryContentService implements BinaryContentService {
    private final BinaryContentRepository binaryContentRepository;

    @Override
    public BinaryContent create(BinaryContent binaryContent) {
        binaryContentRepository.save(binaryContent);
        return binaryContent;
    }

    @Override
    public BinaryContent find(UUID contentId) {
        return binaryContentRepository.findById(contentId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 content가 없습니다."));
    }

    @Override
    public List<BinaryContent> findAllByIdIn(List<UUID> contentIds) {
        return contentIds.stream()
                .map(this::find)
                .toList();
    }

    @Override
    public void delete(UUID contentId) {
        if (!binaryContentRepository.existsById(contentId)) {
            throw new NoSuchElementException("해당 id의 content가 없습니다.");
        }
        binaryContentRepository.deleteById(contentId);
    }
}
