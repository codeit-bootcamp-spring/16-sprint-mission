package com.sprint.mission.discodeit.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 상수 이름을 오류 코드로 사용하고 사용자에게 전달할 기본 메시지를 한 곳에서 관리한다.
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 사용자
    USER_NOT_FOUND("유저를 찾을 수 없습니다."),
    REFERENCED_USER_NOT_FOUND("사용자를 찾을 수 없습니다."),
    DUPLICATE_USER("중복된 이름입니다."),
    DUPLICATE_USERNAME("중복된 사용자 이름입니다."),
    DUPLICATE_EMAIL("중복된 이메일입니다."),

    // 채널
    CHANNEL_NOT_FOUND("채널을 찾을 수 없습니다."),
    DUPLICATE_CHANNEL("중복된 채널 이름입니다."),
    PRIVATE_CHANNEL_UPDATE("PRIVATE 채널은 수정할 수 없습니다."),
    PRIVATE_CHANNEL_JOIN("PRIVATE 채널에 참여할 수 없습니다."),

    // 메시지
    MESSAGE_NOT_FOUND("메시지를 찾을 수 없습니다."),
    DELETE_MESSAGE_NOT_FOUND("삭제할 메시지를 찾을 수 없습니다."),
    MESSAGE_ACCESS_DENIED("비공개 채널 참여자만 메시지를 보낼 수 있습니다."),

    // 인증
    AUTHENTICATION_FAILED("아이디 또는 비밀번호가 일치하지 않습니다."),
    AUTHENTICATION_USER_NOT_FOUND("아이디 또는 비밀번호가 일치하지 않습니다."),

    // 사용자 상태
    USER_STATUS_NOT_FOUND("유저 상태를 찾을 수 없습니다."),

    // 읽음 상태
    READ_STATUS_NOT_FOUND("읽음 상태를 찾을 수 없습니다."),
    DUPLICATE_READ_STATUS("이미 존재하는 읽음 상태입니다."),
    PRIVATE_CHANNEL_READ_STATUS("비공개 채널의 읽음 상태를 생성할 수 없습니다."),

    // 바이너리 콘텐츠
    BINARY_CONTENT_NOT_FOUND("바이너리 콘텐츠를 찾을 수 없습니다."),
    BINARY_CONTENTS_NOT_FOUND("일부 바이너리 콘텐츠를 찾을 수 없습니다."),
    STORED_FILE_NOT_FOUND("저장된 바이너리 파일을 찾을 수 없습니다."),
    STORAGE_INIT_FAILED("파일 저장 디렉터리를 생성할 수 없습니다."),
    FILE_SAVE_FAILED("바이너리 데이터를 저장할 수 없습니다."),
    FILE_READ_FAILED("바이너리 데이터를 읽을 수 없습니다."),
    FILE_DELETE_FAILED("바이너리 데이터를 삭제할 수 없습니다."),
    PROFILE_READ_FAILED("프로필 파일을 읽을 수 없습니다."),
    ATTACHMENT_READ_FAILED("첨부파일을 읽을 수 없습니다.");

    private final String message;
}
