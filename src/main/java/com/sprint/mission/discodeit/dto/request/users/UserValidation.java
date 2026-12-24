package com.sprint.mission.discodeit.dto.request.users;

final class UserValidation {
    // 빈 문자열과 유니코드 공백을 포함한 입력을 생성·수정 요청에서 동일하게 거절한다.
    static final String NON_WHITESPACE = "(?U)\\S+";

    private UserValidation() {
    }
}
