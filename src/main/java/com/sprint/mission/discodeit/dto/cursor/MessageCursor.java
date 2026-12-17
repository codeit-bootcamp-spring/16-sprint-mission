package com.sprint.mission.discodeit.dto.cursor;

import java.time.Instant;
import java.util.UUID;

// 메시지의 커서 페이지네이션에 필요한 조회 기준 정보를 관리하는 DTO
public record MessageCursor(

        // 마지막으로 반환된 메시지의 생성 시각
        Instant createdAt,

        // 생성 시각이 동일한 메시지를 구분하기 위한 고유 ID
        UUID id
) {
}
