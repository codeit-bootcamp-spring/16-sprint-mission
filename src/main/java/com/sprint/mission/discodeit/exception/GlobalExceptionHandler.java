package com.sprint.mission.discodeit.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException e, HttpServletRequest request) {
        ErrorCode errorCode = e.getErrorCode();

        // 4xx는 WARN, 5xx는 ERROR로 로그 분리
        if (errorCode.getStatus().is5xxServerError()) {
            log.error("[DiscodeitException] code={}, uri={}, details={}",
                    errorCode.name(), request.getRequestURI(), e.getDetails(), e);
        } else {
            log.warn("[DiscodeitException] code={}, uri={}, details={}",
                    errorCode.name(), request.getRequestURI(), e.getDetails());
        }

        return ResponseEntity.status(errorCode.getStatus()).body(ErrorResponse.of(e));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException e,
            HttpServletRequest request
    ) {
        ErrorResponse response = ErrorResponse.of(ErrorCode.INVALID_INPUT_VALUE, e);

        log.warn("[Validation] 요청 본문(Body/Part) 검증 실패 - uri={}, details={}",
                request.getRequestURI(), response.getDetails());

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleBindException(BindException e, HttpServletRequest request) {
        ErrorResponse response = ErrorResponse.of(ErrorCode.INVALID_INPUT_VALUE, e);

        log.warn("[BindException] 요청 파라미터 바인딩/검증 실패 - uri={}, details={}",
                request.getRequestURI(), response.getDetails());

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolationException(ConstraintViolationException e, HttpServletRequest request) {
        Map<String, Object> details = new LinkedHashMap<>();

        e.getConstraintViolations().forEach(v -> {
            String path = v.getPropertyPath().toString();
            String field = path.substring(path.lastIndexOf('.') + 1);
            details.put(field, v.getMessage());
        });

        log.warn("[ConstraintViolation] 파라미터 제약조건 위반 - uri={}, details={}", request.getRequestURI(), details);
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_INPUT_VALUE, e, details));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFoundException(NoResourceFoundException e, HttpServletRequest request) {
        log.warn("[NotFound] 존재하지 않는 경로 요청 - uri={}", request.getRequestURI());

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErrorResponse.of(ErrorCode.RESOURCE_NOT_FOUND, e, Map.of("path", request.getRequestURI())));
    }

    @ExceptionHandler({
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class
    })
    public ResponseEntity<ErrorResponse> handleInvalidRequestParameter(Exception e, HttpServletRequest request) {
        Map<String, Object> details;

        if (e instanceof MethodArgumentTypeMismatchException ex) {
            details = Map.of(
                    ex.getName(),
                    String.format("'%s' 타입이어야 하지만 잘못된 값('%s')이 입력되었습니다.",
                            ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown",
                            ex.getValue())
            );
        } else if (e instanceof MissingServletRequestParameterException ex) {
            details = Map.of(
                    ex.getParameterName(),
                    String.format("필수 파라미터(%s)가 누락되었습니다.", ex.getParameterType())
            );
        } else if (e instanceof MissingServletRequestPartException ex) {
            details = Map.of(
                    ex.getRequestPartName(),
                    "필수 멀티파트(Part) 데이터가 누락되었습니다."
            );
        } else {
            details = Map.of("reason", e.getMessage() != null ? e.getMessage() : "잘못된 요청입니다.");
        }

        log.warn("[InvalidRequest] 잘못된 요청 파라미터 - uri={}, details={}", request.getRequestURI(), details);
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(ErrorCode.INVALID_INPUT_VALUE, e, details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadableException(HttpMessageNotReadableException e, HttpServletRequest request) {
        log.warn("[MessageNotReadable] 요청 본문 파싱 실패 - uri={}, reason={}", request.getRequestURI(), e.getMessage());

        return ResponseEntity.badRequest()
                .body(ErrorResponse.of(ErrorCode.INVALID_REQUEST_BODY, e, Map.of("reason", "요청 본문(JSON)을 읽을 수 없습니다.")));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleHttpMediaTypeNotSupportedException(
            HttpMediaTypeNotSupportedException e, HttpServletRequest request
    ) {
        Map<String, Object> details = Map.of(
                "contentType", String.valueOf(e.getContentType()),
                "supportedTypes", e.getSupportedMediaTypes().toString()
        );
        log.warn("[UnsupportedMediaType] 지원하지 않는 미디어 타입 - uri={}, details={}", request.getRequestURI(), details);

        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(ErrorResponse.of(ErrorCode.UNSUPPORTED_MEDIA_TYPE, e, details));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleHttpRequestMethodNotSupportedException(
            HttpRequestMethodNotSupportedException e,
            HttpServletRequest request
    ) {
        Map<String, Object> details = Map.of(
                "method", e.getMethod(),
                "supportedMethods", e.getSupportedHttpMethods() != null ? e.getSupportedHttpMethods().toString() : "none"
        );
        log.warn("[MethodNotSupported] 지원하지 않는 HTTP 메서드 - uri={}, details={}",
                request.getRequestURI(), details);
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ErrorResponse.of(ErrorCode.METHOD_NOT_ALLOWED, e, details));
    }

    @ExceptionHandler(NoClassDefFoundError.class)
    public ResponseEntity<ErrorResponse> handleNoClassDefFoundError(NoClassDefFoundError e, HttpServletRequest request) {
        log.error("[SystemError] 클래스 로드 실패 - uri={}", request.getRequestURI(), e);

        return ResponseEntity.internalServerError().body(ErrorResponse.of(ErrorCode.INTERNAL_SERVER_ERROR, e));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e, HttpServletRequest request) {
        log.error("[UnhandledException] 예기치 않은 서버 오류 - uri={}", request.getRequestURI(), e);

        return ResponseEntity.internalServerError().body(ErrorResponse.of(ErrorCode.INTERNAL_SERVER_ERROR, e));
    }
}
