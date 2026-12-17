package com.sprint.mission.discodeit.dto.response;

import java.util.List;

// 제네릭을 활용하여 다양한 데이터 타입의
// 페이지네이션 응답을 일관된 구조로 반환하는 DTO
public record PageResponse<T>(

        // 현재 페이지에서 조회된 실제 데이터 목록
        List<T> content,

        // 다음 페이지를 조회하기 위한 커서 정보
        // 다음 페이지가 존재하지 않는 경우 null
        Object nextCursor,

        // 요청한 페이지의 크기
        int size,

        // 다음 페이지의 존재 여부
        boolean hasNext,

        // 전체 데이터의 개수 (Slice 사용 시 null)
        Long totalElements
) {
}
