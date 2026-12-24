package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import lombok.extern.slf4j.Slf4j;

// 컨트롤러에서 발생한 예외를 공통 ErrorResponse 형식으로 반환한다.
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 도메인 오류 코드에 따라 HTTP 상태 코드를 결정한다.
    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException exception) {
        HttpStatus status = switch (exception.getErrorCode()) {
            case AUTHENTICATION_FAILED, PRIVATE_CHANNEL_UPDATE, INVALID_REQUEST,
                 USERNAME_REQUIRED, CHANNEL_NAME_REQUIRED, CHANNEL_PARTICIPANTS_REQUIRED,
                 MESSAGE_AUTHOR_REQUIRED, MESSAGE_CHANNEL_REQUIRED, MESSAGE_CONTENT_REQUIRED,
                 EMPTY_MESSAGE, PAGEABLE_REQUIRED, CURSOR_TIMESTAMP_REQUIRED,
                 INVALID_CURSOR_PAGE, INVALID_MESSAGE_SORT -> HttpStatus.BAD_REQUEST;

            case PRIVATE_CHANNEL_JOIN, MESSAGE_ACCESS_DENIED, PRIVATE_CHANNEL_READ_STATUS ->
                    HttpStatus.FORBIDDEN;

            case USER_NOT_FOUND, REFERENCED_USER_NOT_FOUND, USER_STATUS_NOT_FOUND,
                 CHANNEL_NOT_FOUND,
                 MESSAGE_NOT_FOUND, DELETE_MESSAGE_NOT_FOUND, AUTHENTICATION_USER_NOT_FOUND,
                 READ_STATUS_NOT_FOUND, BINARY_CONTENT_NOT_FOUND, BINARY_CONTENTS_NOT_FOUND,
                 STORED_FILE_NOT_FOUND -> HttpStatus.NOT_FOUND;

            case DUPLICATE_USER, DUPLICATE_USERNAME, DUPLICATE_EMAIL, DUPLICATE_CHANNEL,
                 DUPLICATE_READ_STATUS -> HttpStatus.CONFLICT;

            case INTERNAL_SERVER_ERROR, STORAGE_TRANSACTION_REQUIRED,
                 STORAGE_SYNCHRONIZATION_REQUIRED,
                 STORAGE_INIT_FAILED, FILE_SAVE_FAILED, FILE_READ_FAILED, FILE_DELETE_FAILED,
                 PROFILE_READ_FAILED, ATTACHMENT_READ_FAILED -> HttpStatus.INTERNAL_SERVER_ERROR;
        };

        if (status.is5xxServerError()) {
            log.error("도메인 처리 실패: {}", exception.getMessage(), exception);
        }
        return ResponseEntity.status(status).body(ErrorResponse.from(exception, status.value()));
    }

    // page와 size의 타입 변환에 실패하면 올바른 입력 형식을 안내한다.
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handlePageParameterTypeMismatch(
            MethodArgumentTypeMismatchException exception) {
        String message = switch (exception.getName()) {
            case "page" -> "페이지 번호는 정수여야 합니다.";
            case "size" -> "메시지 조회 크기는 정수여야 합니다.";
            default -> ErrorCode.INVALID_REQUEST.getMessage();
        };
        return validationError(exception, Map.of(exception.getName(), Set.of(message)));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException exception) {
        // 컨트롤러의 반환값이 제약 조건을 위반하면 서버 오류로 처리한다.
        if (exception.isForReturnValue()) {
            return serverError(exception);
        }
        // page, size 등 요청 파라미터별로 제약 조건 위반 메시지를 모은다.
        Map<String, Set<String>> errors = new LinkedHashMap<>();
        for (var result : exception.getParameterValidationResults()) {
            String name = result.getMethodParameter().getParameterName();
            for (var error : result.getResolvableErrors()) {
                addError(errors, name, error);
            }
        }
        for (var error : exception.getCrossParameterValidationResults()) {
            addError(errors, "_global", error);
        }
        return validationError(exception, errors);
    }

    // @Valid로 검증한 요청 DTO의 오류를 필드별로 모은다.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, Set<String>> errors = new LinkedHashMap<>();
        for (var error : exception.getBindingResult().getAllErrors()) {
            addError(errors, "_global", error);
        }
        return validationError(exception, errors);
    }

    // 배열 인덱스를 포함한 필드 경로를 유지하고, 객체 전체에 대한 오류는 _global에 모은다.
    // 비밀번호 등 검증에 실패한 입력값은 응답에 포함하지 않는다.
    private void addError(Map<String, Set<String>> errors, String name, MessageSourceResolvable error) {
        String key = error instanceof FieldError field ? field.getField() : name;
        String message = error.getDefaultMessage();
        errors.computeIfAbsent(key == null ? "_global" : key, ignored -> new LinkedHashSet<>())
                .add(message == null || message.isBlank() ? ErrorCode.INVALID_REQUEST.getMessage() : message);
    }

    private ResponseEntity<ErrorResponse> validationError(Exception exception, Map<String, Set<String>> errors) {
        // 한 필드에서 여러 제약을 위반해도 중복 없는 메시지를 하나의 문자열로 전달한다.
        Map<String, Object> details = new LinkedHashMap<>();
        errors.forEach((field, messages) -> details.put(field, String.join(" ", messages)));
        return ResponseEntity.badRequest().body(ErrorResponse.validation(exception, details));
    }

    // 요청 본문을 읽을 수 없으면 파싱 오류의 세부 내용은 응답에서 제외한다.
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException exception) {
        return badRequest(exception, "요청 본문 형식이 올바르지 않습니다.");
    }

    private ResponseEntity<ErrorResponse> badRequest(Exception exception, String message) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(
                exception, ErrorCode.INVALID_REQUEST, message, HttpStatus.BAD_REQUEST.value()));
    }

    // Spring MVC가 정한 HTTP 상태와 Allow 등의 헤더를 유지한다.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception exception) {
        if (exception instanceof org.springframework.web.ErrorResponse error) {
            var status = error.getStatusCode();
            if (status.is5xxServerError()) {
                log.error("서버 요청 처리 실패", exception);
            }
            ErrorCode code = status.is5xxServerError()
                    ? ErrorCode.INTERNAL_SERVER_ERROR : ErrorCode.INVALID_REQUEST;
            return ResponseEntity.status(status).headers(error.getHeaders())
                    .body(ErrorResponse.of(exception, code, code.getMessage(), status.value()));
        }
        return serverError(exception);
    }

    // 예상하지 못한 오류는 로그에 상세히 기록하고 응답에는 공통 메시지만 담는다.
    private ResponseEntity<ErrorResponse> serverError(Exception exception) {
        log.error("서버 요청 처리 실패", exception);
        ErrorCode code = ErrorCode.INTERNAL_SERVER_ERROR;
        return ResponseEntity.internalServerError().body(ErrorResponse.of(
                exception, code, code.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value()));
    }
}
