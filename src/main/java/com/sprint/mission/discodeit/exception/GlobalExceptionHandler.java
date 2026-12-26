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
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.io.IOException;
import org.springframework.validation.BindException;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Set<String> PUBLIC_DETAIL_KEYS = Set.of("channelId", "userId", "field", "maxBytes");

    @Value("${spring.servlet.multipart.max-file-size:1MB}")
    private String maxFileSize = "1MB";

    @Value("${spring.servlet.multipart.max-request-size:10MB}")
    private String maxRequestSize = "10MB";

    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException exception) {
        ErrorCode code = exception.getErrorCode();
        HttpStatusCode status = switch (code) {
            case RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case USER_STATUS_ALREADY_EXISTS, DUPLICATE_USER -> HttpStatus.CONFLICT;
            case PRIVATE_CHANNEL_MIN_PARTICIPANTS, PRIVATE_CHANNEL_UPDATE, INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case UPLOAD_SIZE_EXCEEDED -> HttpStatus.valueOf(413);
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        String message = code == ErrorCode.STORAGE_PROCESSING_FAILED ? code.getMessage() : exception.getMessage();
        return error(status, code, message, exception);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException exception) {
        return error(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_INPUT, exception.getMessage(), exception);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpMessageNotReadableException exception) {
        return error(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_JSON, exception);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParameter(MissingServletRequestParameterException exception) {
        return error(HttpStatus.BAD_REQUEST, ErrorCode.MISSING_PARAMETER,
                ErrorCode.MISSING_PARAMETER.getMessage() + ": " + exception.getParameterName(), exception);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        return error(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_PARAMETER_TYPE,
                ErrorCode.INVALID_PARAMETER_TYPE.getMessage() + ": " + exception.getName(), exception);
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestPart(MissingServletRequestPartException exception) {
        return error(HttpStatus.BAD_REQUEST, ErrorCode.MISSING_REQUEST_PART,
                ErrorCode.MISSING_REQUEST_PART.getMessage() + ": " + exception.getRequestPartName(), exception);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleUploadSizeExceeded(MaxUploadSizeExceededException exception) {
        return error(HttpStatus.valueOf(413), ErrorCode.UPLOAD_SIZE_EXCEEDED,
                ErrorCode.UPLOAD_SIZE_EXCEEDED.getMessage()
                        + " 파일 한 개는 최대 %s, 전체 요청은 최대 %s입니다.".formatted(maxFileSize, maxRequestSize),
                exception);
    }

    @ExceptionHandler(IOException.class)
    public ResponseEntity<ErrorResponse> handleIOException(IOException exception) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.FILE_READ_FAILED, exception);
    }

    @ExceptionHandler({IllegalStateException.class, DataAccessException.class})
    public ResponseEntity<ErrorResponse> handleStorageFailure(RuntimeException exception) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.STORAGE_PROCESSING_FAILED, exception);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(MethodArgumentNotValidException exception) {
        return handleValidation(exception);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleValidation(BindException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ": " + field.getDefaultMessage())
                .distinct()
                .sorted()
                .collect(Collectors.joining(", "));
        return error(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED, message, exception);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception) {
        if (exception instanceof org.springframework.web.ErrorResponse httpError) {
            HttpStatusCode status = httpError.getStatusCode();
            String message = status.is5xxServerError()
                    ? ErrorCode.INTERNAL_SERVER_ERROR.getMessage()
                    : "요청을 처리할 수 없습니다. HTTP 상태 코드 " + status.value() + "를 확인해주세요.";
            ResponseEntity<ErrorResponse> result = error(status, "HTTP_" + status.value(), message, exception);
            HttpHeaders headers = new HttpHeaders();
            headers.putAll(httpError.getHeaders());
            headers.putAll(result.getHeaders());
            return new ResponseEntity<>(result.getBody(), headers, status);
        }
        return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_SERVER_ERROR, exception);
    }

    private Map<String, Object> publicDetails(HttpStatusCode status, Exception exception) {
        if (!status.is4xxClientError() || !(exception instanceof DiscodeitException custom)) {
            return Map.of();
        }
        return custom.getDetails().entrySet().stream()
                .filter(entry -> PUBLIC_DETAIL_KEYS.contains(entry.getKey()))
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private ResponseEntity<ErrorResponse> error(HttpStatusCode status, ErrorCode code, Exception exception) {
        return error(status, code, code.getMessage(), exception);
    }

    private ResponseEntity<ErrorResponse> error(
            HttpStatusCode status, ErrorCode code, String message, Exception exception
    ) {
        return error(status, code.name(), message, exception);
    }

    private ResponseEntity<ErrorResponse> error(
            HttpStatusCode status,
            String code,
            String message,
            Exception exception
    ) {
        ErrorResponse body = ErrorResponse.of(code, message, publicDetails(status, exception),
                exception.getClass().getSimpleName(), status.value());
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
