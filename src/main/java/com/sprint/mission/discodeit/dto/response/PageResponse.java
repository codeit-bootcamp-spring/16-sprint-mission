package com.sprint.mission.discodeit.dto.response;

import java.util.List;

/*
Cursor Pagination은 페이지 번호를 기준으로 메시지를 조회하는 것이 아닌
마지막 메시지를 기준으로 다음 메시지를 조회합니다.
 */
public record PageResponse<T> (
        List<T> content,
        Object nextCursor, // int number,
        int size,
        boolean hasNext,
        Long totalElements
) {
}
