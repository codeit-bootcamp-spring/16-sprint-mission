package com.sprint.mission.discodeit.validation;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.ErrorCode;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentException;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

/**
 * 업로드 파일을 BinaryContentDto.Request로 변환하고 검증한다.
 * 이 DTO는 컨트롤러의 파라미터로 바인딩되지 않고 MultipartFile로 직접 생성되므로
 * {@code @Valid}로 검증할 수 없어 Validator를 직접 호출한다.
 */
@Component
@RequiredArgsConstructor
public class ContentValidator {

    private final Validator validator;

    public BinaryContentDto.Request validate(MultipartFile file) throws IOException {
        BinaryContentDto.Request request = new BinaryContentDto.Request(file.getOriginalFilename(), file.getContentType(),
                file.getBytes(), file.getSize());

        Set<ConstraintViolation<BinaryContentDto.Request>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            // 한 필드가 여러 검증에 걸리면 메시지를 이어 붙임
            Map<String, Object> details = violations.stream()
                    .collect(Collectors.toMap(violation -> violation.getPropertyPath().toString(),
                            ConstraintViolation::getMessage, (first, second) -> first + ", " + second));
            throw new BinaryContentException(ErrorCode.INVALID_REQUEST, details);
        }
        return request;
    }
}
