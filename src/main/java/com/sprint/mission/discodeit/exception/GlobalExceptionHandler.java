package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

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

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handlePageParameterTypeMismatch(
            MethodArgumentTypeMismatchException exception) {
        String message = switch (exception.getName()) {
            case "page" -> "페이지 번호는 정수여야 합니다.";
            case "size" -> "메시지 조회 크기는 정수여야 합니다.";
            default -> ErrorCode.INVALID_REQUEST.getMessage();
        };
        return badRequest(exception, message);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException exception) {
        if (exception.isForReturnValue()) {
            return serverError(exception);
        }
        return badRequest(exception, validationMessage(exception.getAllErrors()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        return badRequest(exception, validationMessage(exception.getBindingResult().getAllErrors()));
    }

    private String validationMessage(List<? extends MessageSourceResolvable> errors) {
        String message = errors.stream()
                .map(MessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.joining(", "));
        return message.isBlank() ? ErrorCode.INVALID_REQUEST.getMessage() : message;
    }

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

    private ResponseEntity<ErrorResponse> serverError(Exception exception) {
        log.error("서버 요청 처리 실패", exception);
        ErrorCode code = ErrorCode.INTERNAL_SERVER_ERROR;
        return ResponseEntity.internalServerError().body(ErrorResponse.of(
                exception, code, code.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value()));
    }
}
