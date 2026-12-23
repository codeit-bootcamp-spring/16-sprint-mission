package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.dto.response.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.io.IOException;
import org.springframework.validation.BindException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @Value("${spring.servlet.multipart.max-file-size:1MB}")
    private String maxFileSize = "1MB";

    @Value("${spring.servlet.multipart.max-request-size:10MB}")
    private String maxRequestSize = "10MB";

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException exception) {
        return error(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", exception.getMessage(), exception);
    }

    @ExceptionHandler(UserStatusAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleUserStatusAlreadyExists(UserStatusAlreadyExistsException exception) {
        return error(HttpStatus.CONFLICT, "USER_STATUS_ALREADY_EXISTS", exception.getMessage(), exception);
    }

    @ExceptionHandler(PrivateChannelMinimumParticipantsException.class)
    public ResponseEntity<ErrorResponse> handlePrivateChannelMinimumParticipants(
            PrivateChannelMinimumParticipantsException exception) {
        return error(HttpStatus.BAD_REQUEST, "PRIVATE_CHANNEL_MIN_PARTICIPANTS", exception.getMessage(), exception);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_INPUT", exception.getMessage(), exception);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_JSON",
                "요청 본문의 JSON 형식과 필드 값을 확인해주세요.", exception);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException exception) {
        return error(HttpStatus.BAD_REQUEST, "MISSING_PARAMETER",
                "필수 파라미터가 누락되었습니다: " + exception.getParameterName(), exception);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return error(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER_TYPE",
                "요청 값의 형식이 올바르지 않습니다: " + exception.getName(), exception);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestPart(MissingServletRequestPartException exception) {
        return error(HttpStatus.BAD_REQUEST, "MISSING_REQUEST_PART",
                "필수 요청 파트가 누락되었습니다: " + exception.getRequestPartName(), exception);
    }

    @ExceptionHandler(MessageAttachmentTooLargeException.class)
    public ResponseEntity<ErrorResponse> handleMessageAttachmentTooLarge(MessageAttachmentTooLargeException exception) {
        return error(HttpStatus.valueOf(413), "UPLOAD_SIZE_EXCEEDED", exception.getMessage(), exception);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleUploadSizeExceeded(MaxUploadSizeExceededException exception) {
        return error(HttpStatus.valueOf(413), "UPLOAD_SIZE_EXCEEDED",
                "첨부 파일 용량 제한을 초과했습니다. 파일 한 개는 최대 %s, 전체 요청은 최대 %s입니다."
                        .formatted(maxFileSize, maxRequestSize),
                exception);
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<ErrorResponse> handleIOException(IOException exception) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "FILE_READ_FAILED",
                "업로드된 파일을 읽지 못했습니다.", exception);
    }

    @ExceptionHandler({IllegalStateException.class, DataAccessException.class})
    public ResponseEntity<ErrorResponse> handleStorageFailure(RuntimeException exception) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_PROCESSING_FAILED",
                "저장소에서 데이터를 처리하지 못했습니다.", exception);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleValidation(BindException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ": " + field.getDefaultMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message, exception);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception) {
        if (exception instanceof org.springframework.web.ErrorResponse httpError) {
            HttpStatusCode status = httpError.getStatusCode();
            String message = status.is5xxServerError()
                    ? "서버 내부 오류가 발생했습니다. 잠시 후 다시 시도해주세요."
                    : "요청을 처리할 수 없습니다. HTTP 상태 코드 " + status.value() + "를 확인해주세요.";
            ResponseEntity<ErrorResponse> result = error(status, "HTTP_" + status.value(), message, exception);
            HttpHeaders headers = new HttpHeaders();
            headers.putAll(httpError.getHeaders());
            headers.putAll(result.getHeaders());
            return new ResponseEntity<>(result.getBody(), headers, status);
        }
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_SERVER_ERROR",
                "서버 내부 오류가 발생했습니다. 잠시 후 다시 시도해주세요.", exception);
    }

    private ResponseEntity<ErrorResponse> error(
            HttpStatusCode status,
            String code,
            String message,
            Exception exception
    ) {
        ErrorResponse body = ErrorResponse.of(code, message);
        if (status.is5xxServerError()) {
            log.error("code={}, traceId={}, message={}", code, body.traceId(), message, exception);
        } else {
            log.warn("code={}, traceId={}, message={}", code, body.traceId(), message);
        }
        return ResponseEntity.status(status)
                .header("X-Trace-Id", body.traceId())
                .body(body);
    }
}
