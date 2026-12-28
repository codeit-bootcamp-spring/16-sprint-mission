package com.sprint.mission.discodeit.exception;

import org.springframework.http.HttpStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCode {
    // 공통
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 데이터를 찾을 수 없습니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식입니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),

    // 사용자
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    DUPLICATE_USER(HttpStatus.BAD_REQUEST, "이미 존재하는 사용자입니다."),

    // 채널
   CHANNEL_NOT_FOUND(HttpStatus.NOT_FOUND, "채널을 찾을 수 없습니다."),
   PRIVATE_CHANNEL_UPDATE(HttpStatus.BAD_REQUEST, "이 채널은 수정할 수 없습니다."),

   // 메세지
   MESSAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "메시지를 찾을 수 없습니다."),

   // 읽음 상태
   READ_STATUS_NOT_FOUND(HttpStatus.NOT_FOUND, "읽음 상태를 찾을 수 없습니다."),

   // 사용자 상태
   USER_STATUS_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자 상태를 찾을 수 없습니다."),
   DUPLICATE_USER_STATUS(HttpStatus.BAD_REQUEST, "이미 등록된 사용자 상태입니다."),

   // 첨부 파일
   BINARY_CONTENT_NOT_FOUND(HttpStatus.NOT_FOUND, "첨부 파일을 찾을 수 없습니다."),
   STORED_FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "첨부 파일을 찾을 수 없습니다."),
   DUPLICATE_BINARY_CONTENT(HttpStatus.BAD_REQUEST, "이미 등록된 파일입니다."),
   BINARY_CONTENT_IO_FAILURE(HttpStatus.INTERNAL_SERVER_ERROR, "파일을 처리할 수 없습니다."),

   // 인증
   INVALID_CREDENTIALS(HttpStatus.BAD_REQUEST, "아이디 또는 비밀번호를 확인해 주세요.");

    private final HttpStatus status;
    private final String message;
}
