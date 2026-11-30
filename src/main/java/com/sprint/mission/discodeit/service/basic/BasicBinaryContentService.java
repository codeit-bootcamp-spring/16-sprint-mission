package com.sprint.mission.discodeit.service.basic;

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
    public BinaryContent create(BinaryContentCreateRequest request) {

        BinaryContent binaryContent = new BinaryContent(
                request.fileName(),
                request.contentType(),
                request.size(),
                request.bytes()
        );

        // 생성한 엔티티를 저장하고 저장된 엔티티를 반환한다.
        return binaryContentRepository.save(binaryContent);
    }

    // 바이너리 콘텐츠 단건 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public BinaryContent find(UUID id) {

        // ID에 해당하는 바이너리 콘텐츠를 조회한다.
        return binaryContentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "바이너리 콘텐츠를 찾을 수 없습니다."));
    }

    // 바이너리 콘텐츠 목록 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public List<BinaryContent> findAllByIdIn(List<UUID> ids) {

        // JpaRepository에서 제공하는 기본 메서드를 사용하여
        // 전달받은 ID에 해당하는 바이너리 콘텐츠 목록을 조회한다.
        List<BinaryContent> binaryContents =
                binaryContentRepository.findAllById(ids);

        // 조회된 바이너리 콘텐츠의 ID를 Set으로 변환한다.
        Set<UUID> foundIds = binaryContents.stream()
                .map(BinaryContent::getId)
                .collect(Collectors.toSet());

        // 요청한 UUID 중 조회되지 않은 바이너리 콘텐츠가 있는지 확인한다.
        if (!foundIds.containsAll(ids)) {
            throw new ResourceNotFoundException(
                    "일부 바이너리 콘텐츠를 찾을 수 없습니다."
            );
        }

        return binaryContents;
    }

    // 바이너리 콘텐츠 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void delete(UUID id) {

        // 삭제할 바이너리 콘텐츠를 조회한다.
        BinaryContent binaryContent = find(id);

        // 조회한 영속 상태의 엔티티를 삭제한다.
        binaryContentRepository.delete(binaryContent);
    }
}