package com.sprint.mission.discodeit.dto.common;

import lombok.Builder;

import java.util.List;

@Builder
public record PageResponse<T>(
        List<T> content,
        int number,
        int size,
        boolean hasNext,
        long totalElements
) {
}
