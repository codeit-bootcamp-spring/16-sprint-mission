package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Service
public class BasicBinaryContentService implements BinaryContentService {

    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentMapper binaryContentMapper;

    @Override
    @Transactional(readOnly = true)
    public BinaryContentDto find(UUID binaryContentId) {
        BinaryContent binaryContent = binaryContentRepository.findById(binaryContentId)
                .orElseThrow(() -> {
                    log.warn("파일 정보 조회 실패 - 존재하지 않는 파일, binaryContentId={}",
                            binaryContentId);
                    return new BusinessLogicException(
                            ExceptionCode.BINARY_CONTENT_NOT_FOUND, binaryContentId);
                });

        BinaryContentDto binaryContentDto =
                binaryContentMapper.binaryContentToBinaryContentDto(binaryContent);

        log.info("파일 정보 조회 성공 - binaryContentId={}", binaryContentDto.id());

        return binaryContentDto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BinaryContentDto> findAllById(List<UUID> binaryContentIds) {
        List<BinaryContent> binaryContents =
                binaryContentRepository.findAllById(binaryContentIds);

        List<BinaryContentDto> binaryContentDtos =
                binaryContentMapper.binaryContentsToBinaryContentDtos(binaryContents);

        log.info("파일 목록 조회 성공 - requestedCount={}, foundCount={}",
                binaryContentIds.size(), binaryContentDtos.size());

        return binaryContentDtos;
    }
}
