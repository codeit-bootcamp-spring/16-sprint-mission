package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // @Valid Dto 검증 시 예외처리
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException e
    ) {
        // 검증에 실패한 필드마다 "필드 이름 + 안내 문구" 맵 생성
        List<Map<String, String>> fieldErrors = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> Map.of(
                        "field", error.getField(),
                        "message", Objects.toString(
                                error.getDefaultMessage(), "입력값을 확인해 주세요.")
                ))
                .toList();

        // 비밀번호 같은 입력값은 남으면 안되서 필드 오류 개수만 기록
        log.debug("요청 DTO 검증 실패. fieldErrorCount={}", fieldErrors.size());

        // HTTP 400 반환, 필드별 오류 목록은 details.fieldErrors
        return buildResponse(ErrorCode.INVALID_REQUEST, e, Instant.now(), Map.of("fieldErrors", fieldErrors));
    }

    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException e) {
        ErrorCode errorCode = e.getErrorCode();
        boolean serverError = errorCode.getStatus().is5xxServerError();

        if (serverError) {
            log.error("서버에서 요청 처리 실패. code={}", errorCode.name(), e);
        } else {
            log.debug("요청 처리 실패. code={}, status={}",
                    errorCode.name(), errorCode.getStatus().value());
        }

        Map<String, Object> details = serverError ? Map.of() : e.getDetails();
        return buildResponse(errorCode, e, e.getTimestamp(), details);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        log.error("요청 처리 중 예상치 못한 오류 발생", e);
        return buildResponse(ErrorCode.INTERNAL_ERROR, e, Instant.now(), Map.of());
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            ErrorCode errorCode,
            Exception exception,
            Instant timestamp,
            Map<String, Object> details
    ) {
        HttpStatus status = errorCode.getStatus();

        ErrorResponse body = new ErrorResponse(
                timestamp,
                errorCode.name(),
                errorCode.getMessage(),
                details,
                exception.getClass().getSimpleName(),
                status.value()
        );

        return ResponseEntity.status(status).body(body);
    }
}
