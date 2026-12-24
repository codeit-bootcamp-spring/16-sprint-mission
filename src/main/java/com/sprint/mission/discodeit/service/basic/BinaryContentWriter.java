package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.binary.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.binarycontent.InvalidBinaryContentException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class BinaryContentWriter {

    private final Validator validator;
    private final BinaryContentRepository repository;
    private final BinaryContentStorage storage;

    // 파일 읽기 실패는 호출한 서비스에서 프로필과 메시지 첨부파일을 구분해 처리한다.
    public BinaryContent save(MultipartFile file) throws IOException {
        return save(new BinaryContentCreateRequest(
                file.getOriginalFilename(), file.getContentType(), file.getSize(), file.getBytes()));
    }

    // 서비스 내부에서 생성한 DTO는 MVC 검증을 거치지 않으므로 저장 전에 직접 검증한다.
    public BinaryContent save(BinaryContentCreateRequest request) {
        Set<ConstraintViolation<BinaryContentCreateRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            Map<String, Object> details = new LinkedHashMap<>();
            for (ConstraintViolation<BinaryContentCreateRequest> violation : violations) {
                details.merge(violation.getPropertyPath().toString(), violation.getMessage(),
                        (first, next) -> first + " " + next);
            }
            throw new InvalidBinaryContentException(details);
        }

        // 호출한 서비스의 트랜잭션 안에서 메타데이터와 실제 파일에 같은 ID를 사용한다.
        BinaryContent saved = repository.save(new BinaryContent(
                request.fileName(), request.contentType(), request.size()));
        storage.put(saved.getId(), request.bytes());
        return saved;
    }
}
