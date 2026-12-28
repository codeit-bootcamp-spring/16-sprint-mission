package com.sprint.mission.discodeit.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    // 인증
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "아이디 또는 비밀번호가 일치하지 않습니다."),

    // 사용자
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    DUPLICATE_USERNAME(HttpStatus.CONFLICT, "이미 사용 중인 사용자 이름입니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT, "이미 사용 중인 이메일입니다."),

    // 채널
    CHANNEL_NOT_FOUND(HttpStatus.NOT_FOUND, "채널을 찾을 수 없습니다."),
    PRIVATE_CHANNEL_UPDATE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "비공개 채널은 수정할 수 없습니다."),
    PUBLIC_CHANNEL_METADATA_REQUIRED(HttpStatus.BAD_REQUEST, "비공개 채널만 이름과 설명을 생략할 수 있습니다."),

    // 메시지
    MESSAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "메시지를 찾을 수 없습니다."),

    // 읽음 상태
    READ_STATUS_NOT_FOUND(HttpStatus.NOT_FOUND, "메시지 읽음 상태를 찾을 수 없습니다."),
    DUPLICATE_READ_STATUS(HttpStatus.CONFLICT, "이미 메시지 읽음 상태가 존재합니다."),

    // 사용자 접속 상태
    USER_STATUS_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자 접속 상태를 찾을 수 없습니다."),
    DUPLICATE_USER_STATUS(HttpStatus.CONFLICT, "이미 사용자 접속 상태가 존재합니다."),

    // 바이너리 데이터
    BINARY_CONTENT_NOT_FOUND(HttpStatus.NOT_FOUND, "파일 메타데이터를 찾을 수 없습니다."),
    BINARY_CONTENT_READ_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "파일 데이터를 읽는 중 오류가 발생했습니다."),

    // 파일 저장소
    STORAGE_FILE_ALREADY_EXISTS(HttpStatus.CONFLICT, "저장소에 이미 동일한 파일이 존재합니다."),
    STORAGE_FILE_NOT_FOUND(HttpStatus.INTERNAL_SERVER_ERROR, "저장소에서 실제 파일을 찾을 수 없습니다."),
    STORAGE_IO_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "파일 입출력 처리 중 오류가 발생했습니다."),


    // 기본 예외
    INVALID_INPUT_VALUE(HttpStatus.BAD_REQUEST, "잘못된 요청 값입니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "존재하지 않는 경로입니다."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "요청 본문(JSON) 형식이 올바르지 않습니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 미디어 타입입니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }
}
