package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.request.binary.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BasicBinaryContentService implements BinaryContentService {

    private final BinaryContentRepository binaryContentRepository;

    // 바이너리 콘텐츠 생성 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public BinaryContentDto create(BinaryContentCreateRequest request) {

        // 1. 요청 정보를 기반으로 바이너리 콘텐츠 엔티티를 생성한다.
        BinaryContent binaryContent = new BinaryContent(
                request.fileName(),
                request.contentType(),
                request.size(),
                request.bytes()
        );

        // 2. 생성한 엔티티를 저장한다.
        BinaryContent savedBinaryContent =
                binaryContentRepository.save(binaryContent);

        // 3. 저장된 엔티티를 DTO로 변환하여 반환한다.
        return toDto(savedBinaryContent);
    }

    // 바이너리 콘텐츠 단건 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public BinaryContentDto find(UUID id) {

        // 조회한 엔티티를 DTO로 변환하여 반환한다.
        return toDto(findEntity(id));
    }

    // 바이너리 콘텐츠 목록 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public List<BinaryContentDto> findAllByIdIn(List<UUID> ids) {

        // JpaRepository에서 제공하는 기본 메서드를 사용하여
        // 전달받은 ID에 해당하는 바이너리 콘텐츠 목록을 조회한다.
        List<BinaryContent> binaryContents =
                binaryContentRepository.findAllById(ids);

        // 2. 조회된 바이너리 콘텐츠의 ID를 Set으로 변환한다.
        Set<UUID> foundIds = binaryContents.stream()
                .map(BinaryContent::getId)
                .collect(Collectors.toSet());

        // 3. 요청한 UUID 중 조회되지 않은 콘텐츠가 있는지 확인한다.
        if (!foundIds.containsAll(ids)) {
            throw new ResourceNotFoundException(
                    "일부 바이너리 콘텐츠를 찾을 수 없습니다."
            );
        }

        // 4. 조회한 엔티티 목록을 DTO 목록으로 변환하여 반환한다.
        return binaryContents.stream()
                .map(this::toDto)
                .toList();
    }

    // 바이너리 콘텐츠 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void delete(UUID id) {

        // 1. 삭제할 바이너리 콘텐츠 엔티티를 조회한다.
        BinaryContent binaryContent = findEntity(id);

        // 2. 조회한 영속 상태의 엔티티를 삭제한다.
        binaryContentRepository.delete(binaryContent);
    }

    // 서비스 내부에서 사용할 바이너리 콘텐츠 엔티티를 조회한다.
    private BinaryContent findEntity(UUID id) {

        return binaryContentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "바이너리 콘텐츠를 찾을 수 없습니다."));
    }

    // BinaryContent 엔티티를 BinaryContentDto로 변환한다.
    private BinaryContentDto toDto(BinaryContent binaryContent) {

        return new BinaryContentDto(
                binaryContent.getId(),
                binaryContent.getFileName(),
                binaryContent.getSize(),
                binaryContent.getContentType(),
                binaryContent.getBytes()
        );
    }
}