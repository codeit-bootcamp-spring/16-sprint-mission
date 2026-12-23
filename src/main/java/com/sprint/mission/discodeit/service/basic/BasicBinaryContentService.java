package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentsNotFoundException;
import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.dto.request.binary.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicBinaryContentService implements BinaryContentService {

    // 바이너리 콘텐츠 데이터를 관리하는 Repository
    private final BinaryContentRepository binaryContentRepository;

    // 바이너리 콘텐츠의 DTO 변환을 담당하는 Mapper
    private final BinaryContentMapper binaryContentMapper;

    // 실제 바이너리 데이터의 저장 및 로드를 담당하는 Storage
    private final BinaryContentStorage binaryContentStorage;

    // 바이너리 콘텐츠 생성 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public BinaryContentDto create(BinaryContentCreateRequest request) {

        // 1. 요청 정보를 기반으로 바이너리 콘텐츠 엔티티를 생성한다.
        BinaryContent binaryContent = new BinaryContent(
                request.fileName(),
                request.contentType(),
                request.size()
        );

        // 2. 생성한 바이너리 콘텐츠의 메타 정보를 데이터베이스에 저장한다.
        BinaryContent savedBinaryContent =
                binaryContentRepository.save(binaryContent);

        // 3. 메타데이터의 ID를 파일 저장 키로 사용한다.
        // 파일 시스템은 DB 롤백의 영향을 받지 않으므로 로컬 저장소가 롤백 시 새 파일을 정리한다.
        binaryContentStorage.put(
                savedBinaryContent.getId(),
                request.bytes()
        );

        // 4. Mapper를 통해 저장된 메타 정보를 DTO로 변환하여 반환한다.
        return binaryContentMapper.toDto(savedBinaryContent);
    }

    // 단건 조회와 다운로드에서 공통으로 사용하는 파일 메타데이터를 조회한다.
    @Transactional(readOnly = true)
    @Override
    public BinaryContentDto find(UUID id) {

        BinaryContentDto result = binaryContentMapper.toDto(findEntity(id));

        // 실제 파일 읽기는 다운로드 요청 시 Storage에서 처리한다.
        log.debug("파일 메타데이터 조회 완료: binaryContentId={}, size={}", id, result.size());
        return result;
    }

    // 바이너리 콘텐츠 목록 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public List<BinaryContentDto> findAllByIdIn(List<UUID> ids) {

        // 1. findAllById는 존재하는 항목만 반환하므로 누락된 ID는 조회 후 별도로 검사한다.
        List<BinaryContent> binaryContents =
                binaryContentRepository.findAllById(ids);

        // 2. 요청에 같은 ID가 여러 번 포함될 수 있어 목록 크기 대신 ID 집합으로 비교한다.
        Set<UUID> foundIds = binaryContents.stream()
                .map(BinaryContent::getId)
                .collect(Collectors.toSet());

        // 3. 요청한 ID가 하나라도 누락되면 부분 결과를 반환하지 않고 예외를 발생시킨다.
        if (!foundIds.containsAll(ids)) {
            throw new BinaryContentsNotFoundException();
        }

        // 4. 조회한 엔티티 목록을 DTO 목록으로 변환하여 반환한다.
        return binaryContents.stream()
                .map(binaryContentMapper::toDto)
                .toList();
    }

    // 바이너리 콘텐츠 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void delete(UUID id) {

        // 1. 삭제할 바이너리 콘텐츠 엔티티를 조회한다.
        BinaryContent binaryContent = findEntity(id);

        // 2. 조회한 영속 상태의 엔티티를 삭제한다.
        // EntityListener가 등록한 콜백은 커밋 후 실제 파일 삭제를 시도한다.
        // 파일 삭제에 실패하면 로그를 남기며 이미 커밋된 메타데이터 삭제는 되돌릴 수 없다.
        binaryContentRepository.delete(binaryContent);
    }

    // DB에 등록되지 않은 ID와 저장소에서 실제 파일이 누락된 경우를 구분한다.
    private BinaryContent findEntity(UUID id) {

        return binaryContentRepository.findById(id)
                .orElseThrow(() -> {
                    log.warn("등록된 파일 메타데이터 없음: binaryContentId={}", id);
                    return new BinaryContentNotFoundException(id);
                });
    }
}
