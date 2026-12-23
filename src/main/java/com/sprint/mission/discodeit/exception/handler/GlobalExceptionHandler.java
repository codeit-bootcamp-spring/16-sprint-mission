package com.sprint.mission.discodeit.exception.handler;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Objects;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 잘못된 요청 처리(상태코드 : 400)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(exception.getMessage()));
    }

    // 도메인 오류를 기존 HTTP 상태로 변환하고 내부 식별자와 원인 예외는 응답에서 제외한다.
    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException exception) {
        HttpStatus status = switch (exception.getErrorCode()) {
            case AUTHENTICATION_FAILED, PRIVATE_CHANNEL_UPDATE -> HttpStatus.BAD_REQUEST;
            case PRIVATE_CHANNEL_JOIN, MESSAGE_ACCESS_DENIED, PRIVATE_CHANNEL_READ_STATUS -> HttpStatus.FORBIDDEN;
            case USER_NOT_FOUND, REFERENCED_USER_NOT_FOUND, USER_STATUS_NOT_FOUND, CHANNEL_NOT_FOUND,
                    MESSAGE_NOT_FOUND, DELETE_MESSAGE_NOT_FOUND, AUTHENTICATION_USER_NOT_FOUND,
                    READ_STATUS_NOT_FOUND, BINARY_CONTENT_NOT_FOUND, BINARY_CONTENTS_NOT_FOUND,
                    STORED_FILE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case DUPLICATE_USER, DUPLICATE_USERNAME, DUPLICATE_EMAIL, DUPLICATE_CHANNEL,
                    DUPLICATE_READ_STATUS -> HttpStatus.CONFLICT;
            case STORAGE_INIT_FAILED, FILE_SAVE_FAILED, FILE_READ_FAILED, FILE_DELETE_FAILED,
                    PROFILE_READ_FAILED, ATTACHMENT_READ_FAILED -> HttpStatus.INTERNAL_SERVER_ERROR;
        };

        if (status.is5xxServerError()) {
            log.error("파일 처리 실패: {}", exception.getMessage(), exception);
        }
        return ResponseEntity.status(status).body(new ErrorResponse(exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handlePageParameterTypeMismatch(
            MethodArgumentTypeMismatchException exception) {
        String message = switch (exception.getName()) {
            case "page" -> "페이지 번호는 정수여야 합니다.";
            case "size" -> "메시지 조회 크기는 정수여야 합니다.";
            default -> throw exception;
        };
        return ResponseEntity.badRequest().body(new ErrorResponse(message));
    }

    // 요청 매개변수의 범위 검증에 실패하면 제약 조건에 지정한 안내 문구를 반환한다.
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException exception) {
        if (exception.isForReturnValue()) {
            throw exception;
        }
        String message = exception.getAllErrors().stream()
                .map(error -> error.getDefaultMessage())
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest().body(new ErrorResponse(
                message.isBlank() ? "요청 값이 올바르지 않습니다." : message));
    }

    // DTO 유효성 검증 실패 처리(상태코드 : 400)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException exception) {

        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage())
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.joining(", "));

        if (message.isBlank()) {
            message = "요청 값이 올바르지 않습니다.";
        }

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(message));
    }
}