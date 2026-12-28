package com.sprint.mission.discodeit.exception;

public enum ErrorCode {
    RESOURCE_NOT_FOUND("요청한 리소스를 찾을 수 없습니다."),
    USER_STATUS_ALREADY_EXISTS("해당 사용자의 상태가 이미 존재합니다."),
    PRIVATE_CHANNEL_MIN_PARTICIPANTS("비공개 채널에는 서로 다른 사용자 2명 이상이 필요합니다."),
    DUPLICATE_USER("이미 사용 중인 사용자 이름 또는 이메일입니다."),
    PRIVATE_CHANNEL_UPDATE("비공개 채널은 수정할 수 없습니다."),
    INVALID_INPUT("요청 값이 올바르지 않습니다."),
    INVALID_JSON("요청 본문의 JSON 형식과 필드 값을 확인해주세요."),
    MISSING_PARAMETER("필수 파라미터가 누락되었습니다"),
    INVALID_PARAMETER_TYPE("요청 값의 형식이 올바르지 않습니다"),
    MISSING_REQUEST_PART("필수 요청 파트가 누락되었습니다"),
    UPLOAD_SIZE_EXCEEDED("첨부 파일 용량 제한을 초과했습니다."),
    FILE_READ_FAILED("업로드된 파일을 읽지 못했습니다."),
    STORAGE_PROCESSING_FAILED("저장소에서 데이터를 처리하지 못했습니다."),
    VALIDATION_FAILED("요청 값의 유효성 검사에 실패했습니다."),
    INTERNAL_SERVER_ERROR("서버 내부 오류가 발생했습니다. 잠시 후 다시 시도해주세요.");

    private final String message;

    ErrorCode(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
