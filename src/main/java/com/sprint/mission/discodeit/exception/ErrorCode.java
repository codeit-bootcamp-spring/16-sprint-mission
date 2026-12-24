package com.sprint.mission.discodeit.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 상수 이름을 오류 코드로 사용하고 사용자에게 전달할 기본 메시지를 한 곳에서 관리한다.
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 사용자
    USERNAME_REQUIRED("사용자 이름은 필수입니다."),
    USER_NOT_FOUND("유저를 찾을 수 없습니다."),
    REFERENCED_USER_NOT_FOUND("사용자를 찾을 수 없습니다."),
    DUPLICATE_USER("중복된 이름입니다."),
    DUPLICATE_USERNAME("중복된 사용자 이름입니다."),
    DUPLICATE_EMAIL("중복된 이메일입니다."),

    // 채널
    CHANNEL_NAME_REQUIRED("채널 이름은 필수입니다."),
    CHANNEL_PARTICIPANTS_REQUIRED("참여자가 필요합니다."),
    CHANNEL_NOT_FOUND("채널을 찾을 수 없습니다."),
    DUPLICATE_CHANNEL("중복된 채널 이름입니다."),
    PRIVATE_CHANNEL_UPDATE("PRIVATE 채널은 수정할 수 없습니다."),
    PRIVATE_CHANNEL_JOIN("PRIVATE 채널에 참여할 수 없습니다."),

    // 메시지
    MESSAGE_AUTHOR_REQUIRED("작성자는 필수입니다."),
    MESSAGE_CHANNEL_REQUIRED("채널은 필수입니다."),
    MESSAGE_CONTENT_REQUIRED("메시지 내용을 적어주세요"),
    EMPTY_MESSAGE("메시지 내용 또는 첨부파일 중 하나는 필수입니다."),
    PAGEABLE_REQUIRED("페이징 정보는 필수입니다."),
    CURSOR_TIMESTAMP_REQUIRED("커서의 생성 시각은 필수입니다."),
    INVALID_CURSOR_PAGE("커서 사용 시 페이지 번호는 0이어야 합니다."),
    INVALID_MESSAGE_SORT("메시지는 생성 시각 기준 내림차순으로 조회해야 합니다."),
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
    STORAGE_TRANSACTION_REQUIRED("활성화된 트랜잭션이 존재하지 않습니다."),
    STORAGE_SYNCHRONIZATION_REQUIRED("트랜잭션 동기화가 활성화되어 있지 않습니다."),
    STORAGE_INIT_FAILED("파일 저장 디렉터리를 생성할 수 없습니다."),
    FILE_SAVE_FAILED("바이너리 데이터를 저장할 수 없습니다."),
    FILE_READ_FAILED("바이너리 데이터를 읽을 수 없습니다."),
    FILE_DELETE_FAILED("바이너리 데이터를 삭제할 수 없습니다."),
    PROFILE_READ_FAILED("프로필 파일을 읽을 수 없습니다."),
    ATTACHMENT_READ_FAILED("첨부파일을 읽을 수 없습니다."),

    // 요청 처리
    INVALID_REQUEST("요청 값이 올바르지 않습니다."),
    INTERNAL_SERVER_ERROR("서버 내부 오류가 발생했습니다.");

    private final String message;
}
