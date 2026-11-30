package com.sprint.mission.discodeit.exception;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException e
    ) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse(
                        "Bad Request",
                        getMessage(e)
                ));
    }

    // 중복된 사용자 또는 리소스가 있는 경우
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(
            DuplicateResourceException e
    ) {
        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(
                        "Conflict",
                        getMessage(e)
                ));
    }

    // 도메인 객체를 찾을 수 없는 경우
    @ExceptionHandler({
            UserNotFoundException.class,
            ChannelNotFoundException.class,
            MessageNotFoundException.class,
            BinaryContentNotFoundException.class,
            ReadStatusNotFoundException.class,
            UserStatusNotFoundException.class
    })
    public ResponseEntity<ErrorResponse> handleDomainNotFound(
            RuntimeException e
    ) {
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse(
                        "Not Found",
                        getMessage(e)
                ));
    }

    // 잘못된 UUID 등 요청 파라미터 타입 오류
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException e
    ) {
        log.warn("요청 파라미터 타입 오류: ", e);

        String message = "잘못된 요청 파라미터: " + e.getName()
                + ", 전달된 값: " + String.valueOf(e.getValue())
                + ", 필요한 타입: "
                + (e.getRequiredType() != null
                ? e.getRequiredType().getSimpleName()
                : "알 수 없음");

        return badRequest(message);
    }

    // JSON 형식 오류
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException e
    ) {
        log.warn("요청 본문 형식 오류: ", e);

        return badRequest("요청 본문이 올바르지 않습니다.");
    }

    // 필수 Multipart 요청 파트 누락
    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestPart(
            MissingServletRequestPartException e
    ) {
        return badRequest("필수 요청 파일 또는 데이터가 누락되었습니다.");
    }

    // 필수 요청 파라미터 누락
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingRequestParameter(
            MissingServletRequestParameterException e
    ) {
        return badRequest("필수 요청 파라미터가 누락되었습니다.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(Exception e) {
        log.error("서버 내부 오류 발생: ", e);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse(
                        "Internal Server Error",
                        "서버 내부 오류가 발생했습니다."
                ));
    }

    private ResponseEntity<ErrorResponse> badRequest(String message) {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("Bad Request", message));
    }

    private String getMessage(Exception e) {
        return e.getMessage() == null
                ? "잘못된 요청입니다."
                : e.getMessage();
    }
}