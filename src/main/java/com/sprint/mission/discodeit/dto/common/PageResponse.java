package com.sprint.mission.discodeit.dto.common;

import lombok.Builder;

import java.util.List;

@Builder
public record PageResponse<T>(
        List<T> content,
        Object nextCursor,
        int size,
        boolean hasNext,
        Long totalElements
) {
}
